<p align="center">
  <img src="docs/banner.svg" alt="RuralManager: gestão da lavoura no celular e no computador" width="100%">
</p>

<p align="center">

![Java](https://img.shields.io/badge/Java-25-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F?logo=springboot)
![React](https://img.shields.io/badge/React-18-61DAFB?logo=react)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17%20(Supabase)-336791?logo=postgresql)
![PWA](https://img.shields.io/badge/PWA-instalável-5A0FC8?logo=pwa)
![CI](https://github.com/GeovanaBlasius/RuralManager-open/actions/workflows/ci.yml/badge.svg)
![Licença](https://img.shields.io/badge/Licen%C3%A7a-AGPL--3.0-blue)

</p>

---

# Sumário

- [Sobre o Projeto](#sobre-o-projeto)
- [Objetivos](#objetivos)
- [Funcionalidades](#funcionalidades)
- [Capturas de Tela](#capturas-de-tela)
- [Instalação](#instalação)
- [Executando pelo Código-Fonte](#executando-pelo-código-fonte)
- [Estrutura do Projeto](#estrutura-do-projeto)
- [Tecnologias](#tecnologias)
- [Fluxo de Uso](#fluxo-de-uso)
- [Modelo de Dados](#modelo-de-dados)
- [Testes](#testes)
- [Segurança e Backup](#segurança-e-backup)
- [Variáveis de Ambiente](#variáveis-de-ambiente)
- [Deploy](#deploy)
- [Limitações Conhecidas](#limitações-conhecidas)
- [Autoria](#autoria)
- [Licença](#licença)

---

# Sobre o Projeto

O **RuralManager** é um sistema de gestão agrícola para **pequenos e médios produtores rurais**: safras, culturas, colheitas, gastos, vendas, estoque e relatórios de lucro, custo por hectare e produtividade.

É um site responsivo que **se instala como aplicativo** (PWA) no celular e no computador. A ideia é lançar o gasto do diesel ou a colheita do dia **direto da lavoura, no celular**, e ver o resultado da safra no computador do escritório, tudo na mesma conta.

O projeto nasceu como uma modelagem completa de 13 entidades, passou por um protótipo em Java + MySQL e virou uma aplicação real, em uso por uma família produtora de Santa Catarina.

---

# Objetivos

- Tirar o controle da produção do caderno e da planilha solta;
- Mostrar **quanto cada safra e cada cultura deu de lucro**, por hectare;
- Permitir que **mais de uma pessoa da família lance dados** na mesma conta;
- Funcionar bem **no celular, no sol e com internet ruim**;
- Ser simples o bastante para quem não gosta de computador.

---

# Funcionalidades

- 🧭 **Início guiado**: o gasto está sempre à mão; colheita e venda ficam em cinza até existir a cultura e a colheita, e ao tocar dizem o que cadastrar antes;
- 🌱 **Safras e culturas**: safra de um ano (2026) ou de dois (2026/2027), com nome livre; a cultura é escolhida na lista e a variedade escrita;
- 💸 **Gastos** com o mínimo de toques: categoria e valor bastam (safra e data já vêm preenchidas); cultura e colheita são opcionais;
- 🌾 **Colheitas** em qualquer unidade (saca, kg, tonelada, caixa) e **outras saídas** (consumo, semente guardada, perda, doação);
- 🛒 **Vendas** com vários itens, mostrando a unidade, o estoque disponível e o subtotal de cada item;
- 📦 **Estoque por colheita**: colhido − vendido − outras saídas, nunca negativo (trava no banco contra venda duplicada);
- 📊 **Painel e relatório da safra**: receita, custo, resultado, margem, custo/ha, receita/ha, produtividade kg/ha e retorno por cultura, com gráficos;
- 📄 **Exportação**: planilha CSV (abre no Excel em português, protegida contra fórmulas injetadas) e PDF pelo botão "Salvar em PDF";
- 🗺️ **Várias propriedades** na mesma conta, cada uma com as próprias safras, gastos, colheitas, clientes e vendas; a propriedade em uso aparece no alto de todas as telas;
- 👨‍👩‍👧 **Equipe**: o titular adiciona operadores (pai, cônjuge, filho, contador) que lançam dados na mesma conta;
- 📶 **Sem internet, com segurança**: gasto e colheita lançados sem sinal ficam no aparelho **cifrados** (AES-GCM, chave que não sai do aparelho), saem assim que o servidor confirma e não duplicam no reenvio. Funciona no navegador e instalado (instalado é mais garantido, principalmente no iPhone). Veja [docs/DADOS-NO-APARELHO.md](docs/DADOS-NO-APARELHO.md);
- 🔒 **PIN do app** opcional, e sair da conta apaga deste aparelho tudo o que é da conta;
- ☀️ **Tema claro** para ler no sol, tema escuro (padrão) ou automático pelo aparelho;
- 🔎 Busca em colheitas e clientes, filtros por safra, avisos de "salvo"; a última safra e a última unidade usadas já vêm preenchidas, e com uma opção só ela já vem escolhida;
- 📖 **Guia de uso** em **Mais > Guia de uso**, com o que pôr em cada campo, que abre sem internet;
- 📅 **Ano oficial pela colheita**: o relatório da safra e o CSV mostram o ano em que cada colheita foi feita;
- 📲 **Instalável** no Android, iPhone, Windows, Mac e Linux, com atalhos no ícone (lançar gasto, colheita, venda);
- 🔐 Login com confirmação de e-mail (enviado pela API do Gmail ou pelo Resend) e recuperação de senha;
- 🆘 **Suporte**: o usuário abre chamados; a conta de suporte e o administrador atendem num painel. Chamados comuns viram issue no GitHub **sem dados pessoais**; os de segurança ficam só no painel;
- 🛡️ **LGPD**: política de privacidade e termos públicos (`/privacidade` e `/termos`), e o produtor baixa uma cópia de todos os dados ou exclui a conta em **Mais > Seus dados**;
- 💾 **Backup automático diário** do banco, criptografado.

---

# Capturas de Tela

| Início no celular | Tema claro (sol) | Nova venda | Relatório da safra |
| --- | --- | --- | --- |
| ![Início](docs/screenshots/inicio-celular.jpg) | ![Tema claro](docs/screenshots/inicio-celular-tema-claro.jpg) | ![Venda](docs/screenshots/venda-celular.jpg) | ![Relatório](docs/screenshots/relatorio-celular.jpg) |

| Painel no computador | Gastos no computador (tema claro) |
| --- | --- |
| ![Painel](docs/screenshots/painel-computador.jpg) | ![Gastos](docs/screenshots/gastos-computador-tema-claro.jpg) |

---

# Instalação

## Usuário final (celular ou computador)

Não precisa baixar nada de loja nem instalar Java. O RuralManager é um **PWA**: abre no navegador e vira aplicativo com ícone na tela inicial.

👉 Abra o endereço do front publicado (no Render, algo como `https://ruralmanager-web.onrender.com`; veja [Deploy](#deploy) para publicar o seu).

| Aparelho | Como instalar |
| --- | --- |
| **Android** | Abra o link no **Chrome** → menu **⋮** → **Instalar app** (ou **Adicionar à tela inicial**) |
| **iPhone / iPad** | Abra o link no **Safari** → **Compartilhar** → **Adicionar à Tela de Início** |
| **Windows / Mac / Linux** | Abra o link no **Chrome** ou **Edge** → ícone de instalar na barra de endereço (ou menu → **Instalar RuralManager**) |

Depois de instalado ele abre em tela cheia, se atualiza sozinho e aparece no menu Iniciar / na gaveta de apps como qualquer programa. Dentro do app, **Mais > Instalar o app** mostra o passo a passo do aparelho que estiver usando.

> Na hospedagem gratuita o servidor "dorme" depois de 15 minutos sem uso. O primeiro acesso pode levar até 1 minuto: o app avisa e tenta de novo sozinho.

### Outra pessoa lançando dados na sua conta

Para o pai, o irmão ou o contador mandarem as informações para a mesma conta:

1. Quem é titular entra em **Mais > Equipe > Convidar operador** e cadastra a pessoa com nome, e-mail e uma senha inicial combinada pessoalmente;
2. A pessoa instala o app no celular dela (tabela acima) e entra com esse e-mail e essa senha;
3. Tudo o que ela lançar cai direto na conta do titular. Operador lança e consulta, mas não mexe na equipe e não exclui safra, cultura, colheita, cliente nem venda;
4. No primeiro acesso, a pessoa troca a senha combinada por uma só dela em **Mais > Senha e aparelhos**.

Guia curto para mandar para a família: [`docs/INSTALAR.md`](docs/INSTALAR.md).

---

# Executando pelo Código-Fonte

## Pré-requisitos

- JDK 25 e Maven 3.9+
- Node 22.12+ (o Docker e o CI usam o Node 26)
- Um Postgres (local ou Supabase); as tabelas são criadas pelo Flyway na subida
- Docker, só para os testes de integração e para o `docker compose`

## Passo a passo

```bash
git clone https://github.com/GeovanaBlasius/RuralManager-open.git
cd RuralManager-open

cp .env.example .env          # preencha RM_DB_URL, RM_DB_PASSWORD e RM_JWT_SECRET
set -a; source .env; set +a
mvn spring-boot:run            # API em http://localhost:8080 (confira /actuator/health/readiness)

cd frontend
npm install
npm run dev                    # app em http://localhost:5173, com proxy /api -> :8080
```

Sem chave do Resend, use `RM_EXIGIR_VERIFICACAO_EMAIL=false` **só em desenvolvimento** para conseguir criar conta. Com `RM_DEMO_HABILITADO=true`, **Mais > Dados de demonstração** carrega os dados de exemplo da modelagem original.

## Com Docker

```bash
docker compose up --build      # API + front (nginx) em http://localhost:8081
```

---

# Estrutura do Projeto

```text
RuralManager
│
├── .github/
│   ├── workflows/ci.yml       # testes do front e do back em todo push e PR
│   ├── workflows/codeql.yml   # análise de segurança do código
│   ├── workflows/backup-banco.yml  # backup diário criptografado do banco
│   ├── ISSUE_TEMPLATE/        # modelos de problema e de ideia
│   └── dependabot.yml         # avisos de dependência nova ou com falha
│
├── src/main/java/br/com/ruralmanager/
│   ├── auth/                  # cadastro, login, verificação de e-mail, recuperação de senha
│   ├── seguranca/             # JWT, Spring Security, limitador de tentativas
│   ├── produtor/              # produtor (dono dos dados)
│   ├── producao/              # safra, cultura, colheita, gasto, saída
│   ├── comercial/             # cliente, venda (fatura) e itens
│   ├── catalogo/              # produtos, unidades, categorias de gasto, destinos
│   ├── relatorio/             # painel e relatório da safra (SQL agregado)
│   ├── suporte/               # chamados, perfil Suporte, issues sem dados pessoais
│   ├── conta/                 # LGPD: baixar os dados, excluir a conta, limpar cadastros pendentes
│   ├── email/                 # envio de e-mail (API do Gmail ou Resend)
│   ├── demo/                  # carga dos dados de exemplo
│   ├── comum/                 # paginação, erros padronizados, CPF/CNPJ, datas
│   └── config/                # auditoria JPA, relógio, tarefas agendadas
│
├── src/main/resources/db/migration/   # V1__produtor.sql … V14__perfil_suporte_e_issues.sql
├── src/test/                  # testes unitários (*Test) e de integração (*IT)
│
├── frontend/                  # React + Vite + PWA
│   ├── src/pages/             # Painel, Vendas, Estoque, Relatório, Equipe, Mais, Privacidade e Termos…
│   ├── src/resources/         # CRUD genérico guiado por definicoes.ts
│   ├── src/ui/                # layout, componentes, gráficos, avisos
│   ├── src/lib/               # tema, fila offline, exportação, formatação
│   ├── nginx.conf             # servidor do front em produção
│   └── seguranca.inc          # cabeçalhos de segurança (CSP, HSTS…)
│
├── docs/                      # contexto, regras, operação, instalação, e-mail, suporte (índice em docs/README.md)
├── scripts/                   # backup e restauração do banco
├── Dockerfile                 # imagem da API
├── docker-compose.yml         # API + front locais
└── render.yaml                # blueprint de deploy no Render
```

---

# Tecnologias

| Tecnologia | Finalidade |
| --- | --- |
| Java 25 + Spring Boot 4.2 | API REST |
| Spring Security (JWT HS256, BCrypt 12) | Autenticação stateless |
| Spring Data JPA + Flyway | Acesso ao banco e migrations versionadas |
| PostgreSQL 17 (Supabase) | Banco de dados |
| React 19 + TypeScript 7 + Vite 8 | Interface |
| TanStack Query + React Router 7 | Dados no front e navegação |
| vite-plugin-pwa (Workbox) | Instalação e funcionamento offline |
| JUnit 5 + Testcontainers + Vitest 5 | Testes (com Postgres real) |
| Docker + nginx + Render | Empacotamento e hospedagem |
| GitHub Actions | CI e backup automático |

---

# Fluxo de Uso

```text
Cadastrar a safra (ex.: 2026 ou 2026/2027)
      │
      ▼
Cadastrar as culturas (cultura da lista + variedade, área, data)
      │
      ├── Lançar gastos ao longo da safra (no celular, na hora)
      │
      ▼
Registrar as colheitas
      │
      ├── Vendas (baixam o estoque)
      └── Outras saídas (consumo, semente, perda)
      │
      ▼
Relatório da safra: lucro, margem, custo/ha, produtividade
      │
      └── Exportar planilha ou PDF
```

---

# Modelo de Dados

Treze entidades e treze relacionamentos, com duas entidades associativas (Cultura liga Safra e Produto; Item da Fatura liga Fatura e Colheita):

```mermaid
erDiagram
    PRODUTOR ||--o{ SAFRA : possui
    SAFRA ||--o{ CULTURA : contem
    PRODUTO ||--o{ CULTURA : "e o produto de"
    SAFRA ||--o{ GASTO : acumula
    CULTURA ||--o{ GASTO : "classifica (opcional)"
    CULTURA ||--o{ COLHEITA : produz
    UNIDADE_MEDIDA ||--o{ COLHEITA : mede
    CATEGORIA ||--o{ GASTO : classifica
    COLHEITA ||--o{ GASTO : "classifica (opcional)"
    COLHEITA ||--o{ ITEM_FATURA : vende
    COLHEITA ||--o{ SAIDA : destina
    DESTINO ||--o{ SAIDA : classifica
    CLIENTE ||--o{ FATURA : realiza
    FATURA ||--o{ ITEM_FATURA : contem

    PRODUTOR {
        string cpf
        string nome
    }
    SAFRA {
        int ano_inicio
        int ano_fim
    }
    CULTURA {
        string variedade
        decimal area_ha
        date data_plantio
    }
    COLHEITA {
        decimal quantidade
        date data_colheita
    }
    GASTO {
        string descricao
        decimal valor
        date data_gasto
    }
    SAIDA {
        decimal quantidade
        date data_saida
    }
    CLIENTE {
        string nome
        string cpf_cnpj
    }
    FATURA {
        date data_compra
    }
    ITEM_FATURA {
        decimal quantidade
        decimal preco_unitario
    }
```

## Diferenças em relação à modelagem original

- **Postgres no lugar de MySQL** (Supabase), com `IDENTITY`/`NUMERIC` e `CHECK` com regex para CPF/CNPJ;
- **Tabelas `usuario` e `chamado_suporte`**: a aplicação real precisa de login, equipe e suporte;
- **`produtor_id` em toda tabela de dono**: multi-tenant, cada produtor isolado dos demais;
- **CPF/CNPJ do cliente único por produtor**, não globalmente (nota na RN26 de [`docs/REGRAS.md`](docs/REGRAS.md));
- **Regras que o MySQL faria por gatilho foram para a camada de serviço Java**; o que dá para expressar como `CHECK`/`UNIQUE`/chave estrangeira está no banco.

Regra a regra, da especificação original até a classe Java e o teste que garante cada uma: [`docs/REGRAS.md`](docs/REGRAS.md).

---

# Testes

| Comando | O que roda |
| --- | --- |
| `mvn test` | Unitários (`*Test`) e integração (`*IT`) com Postgres real via Testcontainers (**Docker ligado**) |
| `cd frontend && npm test` | Lógica do front com Vitest (cliente HTTP, formatação, exportação, fila offline, tema, última escolha) |
| `cd frontend && npm run build` | Checagem de tipos e build de produção |

Os testes de integração cobrem isolamento entre produtores e entre propriedades da mesma conta, a migração para várias propriedades, estoque e concorrência, regras de data, login, recuperação e verificação de e-mail, perfis (Operador/Produtor/Admin/Suporte), contrato do relatório, busca, superfície exposta da API, carga de demonstração, exportação e exclusão da conta, e chamados virando issue sem dados pessoais (com um GitHub falso local). O perfil `test` usa um segredo JWT fixo que existe só para os testes. O **CI** ([`.github/workflows/ci.yml`](.github/workflows/ci.yml)) roda tudo isso em cada push e pull request.

---

# Segurança e Backup

- JWT (8 h) conferido no banco a cada requisição: trocar ou redefinir a senha, **sair de todos os aparelhos** ou ter a conta desativada derruba os logins antigos na hora; BCrypt(12), CPF/CNPJ validados por dígito verificador;
- Troca de senha para todos os perfis (pede a senha atual);
- **Histórico de atividades** que ninguém altera (o banco recusa mudança e só apaga depois de 1 ano), na tela Atividade da conta;
- Correção de dados pessoais pela própria pessoa (LGPD, art. 18, III); procedimento de incidente em [`docs/INCIDENTES.md`](docs/INCIDENTES.md);
- Exclusão de safra, cultura, colheita, cliente e venda só pelo titular; o operador lança, corrige e apaga só um gasto ou uma saída avulsa;
- **Equipe por propriedade**: o titular escolhe em quais propriedades cada operador entra e se pode lançar, corrigir e ver valores em cada uma, e o servidor confere em toda requisição;
- **Isolamento total entre produtores**: o produtor vem só do token, toda consulta filtra pelo dono, registro de outro produtor responde 404;
- **Isolamento entre propriedades** da mesma conta: o servidor confere em toda requisição se a pessoa tem acesso à propriedade (`X-Propriedade-Id`), toda consulta filtra por ela, e o banco não deixa um registro apontar para outro de outra propriedade;
- Trava de linha no estoque contra venda duplicada em corrida;
- Limitador de tentativas de login e de código de recuperação;
- Confirmação de e-mail no cadastro (código de 6 dígitos guardado só como hash);
- Front servido com **CSP restritiva, HSTS e Permissions-Policy**, sem scripts de terceiros; API com `default-src 'none'`;
- RLS ligado no Supabase sem policies, e os papéis `anon` e `authenticated` sem nenhum privilégio nas tabelas (a API REST pública do Supabase não lê nem escreve nada);
- **LGPD**: política de privacidade e termos públicos, exportação e exclusão da conta pelo titular, cadastros não confirmados apagados depois de 7 dias, chamados públicos só sem dados pessoais;
- Dependências de produção do front sem vulnerabilidades conhecidas (`npm audit` no CI), Dependabot e CodeQL no GitHub;
- **Backup diário criptografado (AES-256)** do banco pelo GitHub Actions, com 14 dias de histórico e script de restauração testado. Configuração em [`docs/OPERACAO.md`](docs/OPERACAO.md).

O token fica em `localStorage` para o PWA continuar logado; o risco de XSS é mitigado pela CSP, pela validade curta e por não haver HTML injetado no código. Se um dia API e front ficarem no mesmo domínio, o caminho é migrar para cookie `HttpOnly`.

Achou uma falha? Veja [`SECURITY.md`](SECURITY.md).

---

# Variáveis de Ambiente

Modelo completo em [`.env.example`](.env.example). **Nenhuma senha fica no código.**

| Variável | Descrição |
| --- | --- |
| `RM_DB_URL` | JDBC do Postgres/Supabase (`sslmode=require`) |
| `RM_DB_USER` / `RM_DB_PASSWORD` | Credenciais do banco |
| `RM_JWT_SECRET` | Segredo do token, 32+ caracteres (`openssl rand -base64 48`) |
| `RM_JWT_MINUTOS` | Validade do token (padrão 480) |
| `RM_CORS_ORIGENS` | Endereço(s) do front, separados por vírgula |
| `RM_EMAIL_PROVEDOR` | `gmail`, `resend` ou vazio (usa o Gmail se configurado, senão o Resend). Veja [docs/EMAIL.md](docs/EMAIL.md) |
| `RM_GMAIL_CLIENT_ID`, `RM_GMAIL_CLIENT_SECRET`, `RM_GMAIL_REFRESH_TOKEN` | Autorização OAuth da conta Gmail que envia os e-mails pela API do Gmail (sem domínio próprio) |
| `RM_RESEND_API_KEY` | Chave do [Resend](https://resend.com). Sem nenhum provedor, cadastro com verificação e recuperação de senha respondem 503 |
| `RM_EMAIL_REMETENTE` | Remetente. No Resend, o padrão `onboarding@resend.dev` só entrega para o dono da conta. No Gmail, precisa ser o e-mail da conta que autorizou |
| `RM_EXIGIR_VERIFICACAO_EMAIL` | `true` (padrão) exige o código de 6 dígitos no cadastro |
| `RM_DEMO_HABILITADO` | `true` libera os dados de demonstração (nunca em produção) |
| `RM_ADMIN_EMAIL` / `RM_ADMIN_SENHA` | Cria o administrador inicial na subida (senha 12+) |
| `RM_SUPORTE_EMAIL` / `RM_SUPORTE_SENHA` | Cria a conta de suporte, que só atende chamados (senha 12+). Veja [docs/SUPORTE.md](docs/SUPORTE.md) |
| `RM_GITHUB_TOKEN` / `RM_GITHUB_REPOSITORIO` | Chamados viram issues nesse repositório, sem dados pessoais. Em branco, nada vai ao GitHub |
| `RM_SUPORTE_AVISO_EMAIL` | Recebe o aviso privado de chamado de segurança (padrão: `RM_ADMIN_EMAIL`) |
| `RM_OPENAPI` | `true` liga o Swagger (só em desenvolvimento) |
| `VITE_API_URL` | (front) endereço da API quando front e API estão em domínios diferentes |

Secrets do GitHub, só para o backup: `SUPABASE_DB_URL` e `BACKUP_PASSPHRASE`.

---

# Deploy

**Render.com + Supabase (gratuito):** o repositório tem um [`render.yaml`](render.yaml) pronto.

1. **Supabase**: crie o projeto e copie a URL **JDBC** do *Session pooler* (porta 5432) e a senha. O Flyway cria as tabelas;
2. **E-mail**: configure a API do Gmail (sem domínio) ou o Resend (com domínio), como em [`docs/EMAIL.md`](docs/EMAIL.md);
3. **Render**: **New > Blueprint** com este repositório. Ele propõe `ruralmanager-api` e `ruralmanager-web`;
4. Preencha os segredos: `RM_DB_URL`, `RM_DB_PASSWORD`, `RM_JWT_SECRET`, o e-mail (`RM_GMAIL_CLIENT_ID`, `RM_GMAIL_CLIENT_SECRET` e `RM_GMAIL_REFRESH_TOKEN`, ou `RM_RESEND_API_KEY`, mais `RM_EMAIL_REMETENTE`; veja [docs/EMAIL.md](docs/EMAIL.md)), `RM_ADMIN_EMAIL`, `RM_ADMIN_SENHA` e, se quiser, a conta de suporte e as issues ([`docs/SUPORTE.md`](docs/SUPORTE.md)). Deixe `RM_OPENAPI=false` e não defina `RM_DEMO_HABILITADO`;
5. Se o Render acrescentar sufixo aos nomes (ex. `ruralmanager-web-abcd`), ajuste `RM_CORS_ORIGENS` na API e `VITE_API_URL` no front;
6. Teste `https://SUA-API.onrender.com/actuator/health/readiness` (deve mostrar `UP`) e crie uma conta;
7. **Configure o backup** ([`docs/OPERACAO.md`](docs/OPERACAO.md)) no mesmo dia.

O deploy acontece sozinho a cada push na `main`; as migrations novas rodam na subida da API. Se o repositório ficar **privado**, o Render continua puxando o código pela conexão do GitHub já autorizada: confira em *Render > Account Settings > Git Providers* (ou no GitHub, *Settings > Applications > Render*) que o Render tem acesso a este repositório.

---

# Limitações Conhecidas

- **Plano gratuito do Render**: a API dorme após 15 min; o primeiro acesso leva até ~1 min;
- **Offline**: só gasto, colheita e saída; relatórios e listas precisam de internet. Refazer à mão um lançamento que está na fila duplica;
- **Token em `localStorage`**: fica no aparelho; dá para derrubá-lo antes de vencer trocando a senha ou com **Sair de todos os aparelhos**;
- **Limitador de tentativas por instância**: para várias instâncias, use rate limit no gateway;
- **Exportação**: CSV e PDF do navegador; ainda sem XLSX;
- **Janela do plantio**: usa o ano da safra, não datas exatas;
- **Testes de tela**: ainda não há testes automáticos de interface (só de lógica);
- **Anonimização dos chamados**: tira e-mail, telefone, documentos, links e o nome de quem abriu, mas não reconhece qualquer nome próprio escrito no texto. Por isso o formulário pede para não escrever dados de outras pessoas, e assuntos sensíveis nunca saem do sistema.

---

# Como contribuir

Contribuições são bem-vindas. O [CONTRIBUTING.md](CONTRIBUTING.md) explica o passo a passo (fork, branch, commits, testes e pull request), os padrões de código, como relatar problemas e falhas de segurança, o cuidado com dados pessoais (LGPD) e quem revisa e aprova. Toda mudança de código vem com a documentação atualizada e uma linha no [CHANGELOG.md](CHANGELOG.md).

---

# Autoria

Desenvolvido por **Geovana Blasius** ([GitHub](https://github.com/GeovanaBlasius)).

Documentação complementar: [`docs/CONTEXTO.md`](docs/CONTEXTO.md) (origem e decisões), [`docs/REGRAS.md`](docs/REGRAS.md) (regras de negócio), [`docs/OPERACAO.md`](docs/OPERACAO.md) (backup e produção), [`docs/EMAIL.md`](docs/EMAIL.md) (envio de e-mail), [`docs/SUPORTE.md`](docs/SUPORTE.md) (suporte e issues), [`CONTRIBUTING.md`](CONTRIBUTING.md), [`CHANGELOG.md`](CHANGELOG.md), [`SECURITY.md`](SECURITY.md) e [`CODE_OF_CONDUCT.md`](CODE_OF_CONDUCT.md).

---

# Licença

Este projeto é software livre, sob a [GNU Affero General Public License v3.0](LICENSE) (AGPL-3.0).

Em palavras simples: qualquer pessoa pode usar, estudar, mudar e distribuir o RuralManager, inclusive para fins comerciais. Em troca, quem distribuir uma versão modificada, ou colocar uma versão modificada no ar para outras pessoas usarem pela internet, precisa liberar o código-fonte dessa versão sob a mesma licença. Assim ninguém pega o projeto, fecha o código e lucra escondido com ele. O texto que vale juridicamente é o do arquivo [LICENSE](LICENSE).

Copyright (C) 2026 Geovana Blasius.

