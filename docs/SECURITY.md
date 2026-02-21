# Segurança — credenciais

Credenciais **nunca** no repositório. O projeto usa **`application-local.yml`** para token Slack em desenvolvimento.

---

## Desenvolvimento local

1. Copie `application-local.yml.example` para **`application-local.yml`** e preencha o token.
2. O Spring Boot carrega esse arquivo automaticamente (profile `local` está em `spring.profiles.include` no `application.yml`).

---

## Garantias (nunca commitar)

- **`.gitignore`** — `application-local.yml`, `.env`, `.env.local` estão ignorados.
- **Pre-commit hook** — bloqueia commit desses arquivos mesmo com `git add -f`.  
  Instalar uma vez por clone:  
  `cp scripts/pre-commit .git/hooks/pre-commit && chmod +x .git/hooks/pre-commit`

---

## Regras

- **Não** colocar token em `application.yml` (versionado).
- **Não** commitar `application-local.yml` nem `.env`.
- **Produção/CI:** usar variável de ambiente `SLACK_BOT_TOKEN` ou gerenciador de segredos; o `application.yml` já usa `bot-token: ${SLACK_BOT_TOKEN:}`.
