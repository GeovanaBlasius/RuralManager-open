# RuralManager — guia para o Claude Code

Sistema de gestão agrícola para pequenos e médios produtores (safras, culturas, colheitas, gastos, vendas, estoque, relatórios).
Projeto da Geovana Blasius (única autora). Nasceu como trabalho de Banco de Dados I (IFC Rio do Sul) e virou aplicação real.
Contexto completo: `docs/CONTEXTO.md`.

## Stack
- Backend: Spring Boot 4.2 (Spring Framework 7, Jackson 3 em `tools.jackson`), Java 25 (LTS), JPA (`ddl-auto: validate`), Flyway, Spring Security stateless JWT (HS256), BCrypt.
- Banco: Postgres (Supabase ou qualquer Postgres 15+). Flyway com `baseline-version: 8` (o banco original recebeu V1..V8 direto); num banco vazio todas as migrations rodam.
- Frontend: `frontend/` — React 19 + Vite 8 + TypeScript 7 (vitest 5, vite-plugin-pwa 2; config de teste vem de `vitest/config`) + TanStack Query + React Router 7, PWA instalável. CRUD genérico guiado por `src/resources/definicoes.ts`. Tema escuro (padrão) / claro / auto em `src/lib/tema.ts` via `data-tema` no `<html>`; cores sempre por variável CSS (nada de cor fixa nova em `styles.css`).
- CI: `.github/workflows/ci.yml` (front + `mvn test`). Backup diário criptografado: `.github/workflows/backup-banco.yml` (Secrets `SUPABASE_DB_URL` e `BACKUP_PASSPHRASE`; ver `docs/OPERACAO.md`).
- nginx do front: cabeçalhos de segurança em `frontend/seguranca.inc`, incluído no server e em cada `location` que usa `add_header`.
- Pacote Java: `br.com.ruralmanager` (nomes de domínio em português; manter).

## ESTADO REAL (leia primeiro)
- O Java compila e roda. `mvn test` (precisa do Docker ligado) executa testes unitários e de integração com Testcontainers/Postgres real: isolamento entre produtores, estoque e concorrência, regras de data, login/recuperação/verificação de e-mail, perfis, contrato do relatório e carga de demonstração.
- Migrations `V1..V14` existem; o Flyway aplica as novas na subida da API. V13 tira os privilégios de `anon`/`authenticated` (não mexe na `flyway_schema_history`, que o Flyway mantém travada durante a migration). V14 cria o perfil SUPORTE e as colunas de issue do chamado.
- Frontend: `tsc`, `vite build` e vitest passam. Regras de negócio documentadas em `docs/REGRAS.md`.
- Cadastro novo exige confirmar código de 6 dígitos por e-mail (`RM_EXIGIR_VERIFICACAO_EMAIL`, padrão true); o envio sai pela API do Gmail (OAuth, `RM_GMAIL_CLIENT_ID`/`RM_GMAIL_CLIENT_SECRET`/`RM_GMAIL_REFRESH_TOKEN`, remetente em `RM_EMAIL_REMETENTE`) ou pelo Resend (`RM_RESEND_API_KEY`), escolhido em `EmailServico.escolher` (docs/EMAIL.md); sem nenhum, o cadastro e a recuperação respondem 503. SMTP não serve no Render gratuito (portas bloqueadas). Nos testes, `EmailServico` é substituído por um falso que expõe o código enviado (`codigoEnviadoPara`).

## Como trabalhar
1. `mvn test` e `cd frontend && npm run build && npm test` antes de cada commit.
2. `.env` a partir de `.env.example` (nunca commitar). Rodar `mvn spring-boot:run`; testar `/actuator/health/readiness`.
3. Front: `cd frontend && npm i && npm run dev` (proxy `/api` → :8080).

## Regras que não podem quebrar
- Produtor vem **somente do JWT**; todo repositório filtra por dono; recurso de outro produtor responde **404**, nunca 403.
- Estoque: `ColheitaRepository.bloquear` (PESSIMISTIC_WRITE); `FaturaServico.gravarItens` ordena por colheitaId antes de travar (evita deadlock).
- Regras de data/negócio que o banco não cobre ficam na camada de serviço (plantio dentro da safra e não futuro; colheita ≥ plantio; saída/venda ≥ colheita; gasto coerente).
- Relatórios são SQL agregado (JdbcClient) — não trocar por laços com N+1. Listagens paginadas (máx. 100); `sort` do cliente é ignorado de propósito.
- Banco: RLS ligado sem policies e papéis `anon`/`authenticated` sem privilégio (V13): a API REST pública do Supabase fica fechada; o JDBC com role dono ignora. Não criar policies nem dar GRANT sem pensar.
- Perfis: ADMIN e SUPORTE não têm produtor; SUPORTE só atende chamados (`PerfilUsuario.atendeChamados`). Contas iniciais por `RM_ADMIN_*` e `RM_SUPORTE_*` em `AdminInicial`.
- Dado pessoal não sai do sistema: chamados viram issue só pelo `Anonimizador` e nunca quando o `ClassificadorDeChamado` marca como sensível. Exportar/excluir conta em `conta/ContaServico` (só PRODUTOR, pede a senha).

## Commits
Nunca adicionar linha de atribuição ao Claude (`Co-Authored-By: Claude ...` ou similar) em commits ou PRs deste repositório. A Geovana pediu para tirar isso; o histórico já foi reescrito uma vez por causa disso.

## Limitações conhecidas (decisões a revisar)
- Token JWT em localStorage (mitigado por expiração de 8 h e CSP no nginx).
- Limitador de tentativas de login é por instância; para escala horizontal use rate limit no gateway.
- Listas de opções de colheita limitadas a 100; regra de janela do plantio é por ano da safra.

## Segurança
Nunca commite `.env`, `config.properties` nem `.dump`. Segredos só por variável de ambiente ou Secrets do GitHub.
- Testes no Spring Boot 4: mock de bean com `@MockitoBean`; `TestRestTemplate` vem de `spring-boot-resttestclient` e precisa de `@AutoConfigureTestRestTemplate`; Flyway entra pelo `spring-boot-starter-flyway`.
