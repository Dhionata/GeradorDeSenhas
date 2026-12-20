# GeradorDeSenhas

Aplicação desktop em **Kotlin (JVM)** com interface moderna (**Swing + FlatLaf**) para **geração criptograficamente segura** e **análise em tempo real** de senhas — permitindo avaliar tanto senhas geradas quanto qualquer senha digitada manualmente.

---

## ✨ Funcionalidades

- **Geração segura (CSPRNG):** utiliza `java.security.SecureRandom` com garantia de cobertura das categorias selecionadas (letras maiúsculas, minúsculas, números e símbolos) e embaralhamento Fisher-Yates sem viés.
- **Analisador de senhas em tempo real:** digite ou cole qualquer senha diretamente no campo principal para visualizar instantaneamente entropia estimada, nível de força, tempo aproximado de quebra e alertas de padrões inseguros.
- **Detector de padrões:** identifica sequências de teclado, repetições, padrões numéricos/alfabéticos e senhas fracas conhecidas.
- **Área de transferência rápida:** cópia em um clique com feedback visual imediato e alternância de visibilidade da senha.
- **Arquitetura SOLID & DRY:** código modularizado com separação estrita entre domínio (`domain`), composição (`app`) e interface (`ui`), coberto por testes automatizados (unitários + UI Swing).

---

## 📦 Download e Instalação (Windows)

Acesse a página de [**Releases**](https://github.com/Dhionata/GeradorDeSenhas/releases/latest) e escolha o formato preferido:

| Formato | Arquivo | Requisitos |
| :--- | :--- | :--- |
| **Instalador Windows (Recomendado)** | `GeradorDeSenhas-*-windows-x64-installer.msi` | Nenhum (inclui mini-JRE 25 LTS embutida, instala por usuário sem UAC e cria atalhos) |
| **Portátil Windows** | `GeradorDeSenhas-*-windows-x64-portable.zip` | Nenhum (extraia e execute `GeradorDeSenhas.exe`) |
| **Multiplataforma (Leve)** | `GeradorDeSenhas-*.jar` | Java 25+ instalado (`java -jar GeradorDeSenhas-*.jar`) |

### 🔐 Verificação de Integridade e Proveniência

Todas as releases publicam:
- **SHA-256** nativo por arquivo na seção **Assets** do GitHub.
- Tabela **BLAKE3** nas notas da release.
- **Proveniência verificável (SLSA / Sigstore)** via GitHub Artifact Attestations:

```bash
gh attestation verify GeradorDeSenhas-*-windows-x64-installer.msi --owner Dhionata
```

> Free code signing provided by [SignPath.io](https://signpath.io/), certificate by [SignPath Foundation](https://signpath.org/). Consulte nossa [Política de Assinatura de Código](CODE_SIGNING_POLICY.md).

---

## 🛠️ Desenvolvimento e Build Local

### Pré-requisitos
- **JDK 25** (ou deixe o Gradle baixar automaticamente via *toolchain*).

### Comandos
```bash
# Executar a aplicação
./gradlew run            # Linux/macOS
.\gradlew.bat run        # Windows

# Executar todos os testes automatizados (unitários + UI)
./gradlew test           # Linux/macOS
.\gradlew.bat test       # Windows

# Gerar o JAR executável reproduzível (em build/libs/)
./gradlew jar            # Linux/macOS
.\gradlew.bat jar        # Windows
```

---

## 🔒 Segurança

Consulte [SECURITY.md](SECURITY.md) para reportar vulnerabilidades ou verificar a autenticidade dos binários distribuídos.

---

## 📄 Licença

Distribuído sob a licença **GNU General Public License v3.0 (GPL-3.0)**. Consulte [LICENSE](LICENSE) para detalhes.
Você pode usar, baixar e modificar livremente, mantendo os créditos originais, o registro de alterações e a mesma licença aberta em redistribuições.
