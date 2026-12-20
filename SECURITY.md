# Política de Segurança

## Versões Suportadas

As correções de segurança e atualizações de dependências são aplicadas continuamente na **release mais recente** da branch principal (`master`).

| Versão | Suportada |
| :--- | :---: |
| Última release (`latest`) | :white_check_mark: |
| Versões anteriores | :x: |

## Verificação de Artefatos Oficiais

Todos os artefatos oficiais (`.msi`, `.zip` portátil e `.jar`) são compilados exclusivamente via **GitHub Actions** e contam com:

1. **GitHub Artifact Attestations (SLSA / Sigstore):**
   ```bash
   gh attestation verify <arquivo-baixado> --owner Dhionata
   ```
2. **Hash BLAKE3:** listado na tabela de integridade das notas de cada Release.
3. **Hash SHA-256:** exibido nativamente pelo GitHub na lista de *Assets* da Release.

## Como Reportar uma Vulnerabilidade

Por favor, **não** abra issues públicas com detalhes de exploração ou vulnerabilidades de segurança.

- Utilize o canal privado **Security → Advisories → Report a vulnerability** diretamente neste repositório do GitHub.
- Descreva o impacto, os passos mínimos para reprodução e a versão afetada.
- O reporte será avaliado o quanto antes e divulgado somente após a disponibilização da correção ou mitigação.
