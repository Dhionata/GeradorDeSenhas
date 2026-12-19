import json
import os
import subprocess
import sys
import time
from typing import Any, Sequence

REQUIRED_CHECK_NAME = 'Run Automated Tests'
ALLOWED_AUTHORS = {'dependabot', 'dependabot[bot]', 'app/dependabot'}
PASSING_CONCLUSIONS = {'SUCCESS', 'NEUTRAL', 'SKIPPED'}
IGNORED_CHECK_NAMES = {'Auto-Merge Verified Dependabot PRs'}


def run_cmd(cmd: Sequence[str]) -> tuple[str, str, int]:
    result = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True, shell=False)
    return result.stdout.strip(), result.stderr.strip(), result.returncode


def is_dependabot_author(pr: dict[str, Any]) -> bool:
    author = pr.get('author') or {}
    login = str(author.get('login') or '').strip().lower()
    if login not in ALLOWED_AUTHORS:
        return False
    # Quando a API GraphQL informa is_bot explicitamente, exige que seja bot (evita usuário comum)
    if 'is_bot' in author and not author.get('is_bot'):
        return False
    return True


def checks_passed(pr: dict[str, Any]) -> bool:
    checks = pr.get('statusCheckRollup') or []
    if not checks:
        return False

    required_passed = False
    for check in checks:
        name = str(check.get('name') or check.get('context') or '').strip()
        if name in IGNORED_CHECK_NAMES:
            continue

        if 'status' in check:
            status = str(check.get('status') or '').upper()
            conclusion = str(check.get('conclusion') or '').upper()
            if status != 'COMPLETED' or conclusion not in PASSING_CONCLUSIONS:
                return False
            if name == REQUIRED_CHECK_NAME and conclusion == 'SUCCESS':
                required_passed = True
        else:
            state = str(check.get('state') or '').upper()
            if state != 'SUCCESS':
                return False
            if name == REQUIRED_CHECK_NAME:
                required_passed = True

    return required_passed


def evaluate_pr(pr: dict[str, Any]) -> str:
    if pr.get('isDraft'):
        return 'SKIP_DRAFT'
    if not is_dependabot_author(pr):
        return 'SKIP_AUTHOR'
    if not checks_passed(pr):
        return 'SKIP_CHECKS'

    mergeable = str(pr.get('mergeable') or 'UNKNOWN').upper()
    if mergeable == 'CONFLICTING':
        return 'REBASE'
    if mergeable != 'MERGEABLE':
        return 'SKIP_NOT_MERGEABLE'
    return 'MERGE'


def fetch_open_dependabot_prs(repo: str) -> list[dict[str, Any]]:
    stdout, stderr, code = run_cmd([
        'gh', 'pr', 'list',
        '--repo', repo,
        '--author', 'app/dependabot',
        '--state', 'open',
        '--json', 'number,title,author,isDraft,mergeable,headRefOid,statusCheckRollup',
    ])
    if code != 0:
        raise RuntimeError(f'Falha ao listar PRs do Dependabot: {stderr}')
    return json.loads(stdout) if stdout else []


def refresh_mergeable(repo: str, pr_number: int) -> str:
    for _ in range(3):
        stdout, _, code = run_cmd([
            'gh', 'pr', 'view', str(pr_number),
            '--repo', repo,
            '--json', 'mergeable',
        ])
        if code == 0 and stdout:
            state = str(json.loads(stdout).get('mergeable') or 'UNKNOWN').upper()
            if state != 'UNKNOWN':
                return state
        time.sleep(2)
    return 'UNKNOWN'


def merge_pr(repo: str, pr_number: int) -> bool:
    _, approve_err, approve_code = run_cmd([
        'gh', 'pr', 'review', str(pr_number),
        '--repo', repo,
        '--approve',
    ])
    if approve_code != 0:
        print(f'PR #{pr_number}: aprovação automática ignorada ({approve_err}). Tentando merge direto...')

    stdout, stderr, code = run_cmd([
        'gh', 'pr', 'merge', str(pr_number),
        '--repo', repo,
        '--squash',
        '--delete-branch',
    ])
    if code != 0:
        print(f'PR #{pr_number}: falha ao fazer merge ({stderr}).')
        return False

    print(f'PR #{pr_number}: merge concluído com sucesso. {stdout}')
    return True


def request_dependabot_rebase(repo: str, pr_number: int) -> None:
    stdout, _, code = run_cmd([
        'gh', 'pr', 'view', str(pr_number),
        '--repo', repo,
        '--json', 'comments',
    ])
    if code == 0 and stdout:
        comments = json.loads(stdout).get('comments') or []
        if comments and '@dependabot rebase' in str(comments[-1].get('body') or ''):
            print(f'PR #{pr_number}: rebase já solicitado anteriormente.')
            return

    _, stderr, comment_code = run_cmd([
        'gh', 'pr', 'comment', str(pr_number),
        '--repo', repo,
        '--body', '@dependabot rebase',
    ])
    if comment_code == 0:
        print(f'PR #{pr_number}: conflito detectado — @dependabot rebase solicitado.')
    else:
        print(f'PR #{pr_number}: não foi possível solicitar rebase ({stderr}).')


def main() -> None:
    repo = os.environ.get('REPO', '').strip()
    if not repo:
        print('Erro: variável de ambiente REPO não definida.')
        sys.exit(1)

    prs = fetch_open_dependabot_prs(repo)
    print(f'PRs abertos do Dependabot encontrados: {len(prs)}')

    merged_any = False
    for pr in prs:
        number = int(pr['number'])
        title = pr.get('title', '')

        if merged_any or str(pr.get('mergeable') or 'UNKNOWN').upper() == 'UNKNOWN':
            pr['mergeable'] = refresh_mergeable(repo, number)

        decision = evaluate_pr(pr)
        print(f'PR #{number} ("{title}") -> decisão: {decision}')

        if decision == 'MERGE':
            if merge_pr(repo, number):
                merged_any = True
            elif refresh_mergeable(repo, number) == 'CONFLICTING':
                request_dependabot_rebase(repo, number)
        elif decision == 'REBASE':
            request_dependabot_rebase(repo, number)

    if merged_any:
        print('Pelo menos um PR do Dependabot foi aceito automaticamente.')
    else:
        print('Nenhum PR elegível para auto-merge neste momento.')


if __name__ == '__main__':
    main()

