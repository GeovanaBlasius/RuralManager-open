# Como contribuir com o RuralManager

Obrigado por querer ajudar. O RuralManager é um sistema aberto de gestão agrícola para pequenos e
médios produtores, e toda ajuda conta: código, texto, teste no celular ou uma ideia que vem do dia a
dia na lavoura.

Este guia diz como participar, o que esperamos de cada contribuição e como cuidamos dos dados de quem
usa o sistema.

## Sumário

1. [Combinados gerais](#1-combinados-gerais)
2. [Formas de contribuir](#2-formas-de-contribuir)
3. [Relatar um problema ou sugerir uma ideia](#3-relatar-um-problema-ou-sugerir-uma-ideia)
4. [Relatar uma falha de segurança](#4-relatar-uma-falha-de-segurança)
5. [Preparar o ambiente](#5-preparar-o-ambiente)
6. [Passo a passo de uma contribuição](#6-passo-a-passo-de-uma-contribuição)
7. [Padrão de branches e commits](#7-padrão-de-branches-e-commits)
8. [Padrões de código](#8-padrões-de-código)
9. [Testes](#9-testes)
10. [Documentar tudo o que mudou](#10-documentar-tudo-o-que-mudou)
11. [Dados pessoais e LGPD](#11-dados-pessoais-e-lgpd)
12. [Revisão, aprovação e governança](#12-revisão-aprovação-e-governança)
13. [Licença](#13-licença)

## 1. Combinados gerais

- Siga o [código de conduta](CODE_OF_CONDUCT.md): respeito, paciência e linguagem simples.
- Escreva em **português**: issues, PRs, commits, comentários e documentação.
- Pense em quem usa: produtor no celular, às vezes no campo, com internet fraca e pouco tempo.
- Nada de dado real de produtor, senha, chave ou token em lugar nenhum do repositório (veja a
  [seção 11](#11-dados-pessoais-e-lgpd)).
- Mudança grande começa com uma issue para conversar antes do código. Isso evita trabalho perdido.

## 2. Formas de contribuir

| Você quer… | Como |
|---|---|
| Avisar de um erro | Issue com o modelo **Problema** |
| Sugerir uma melhoria | Issue com o modelo **Ideia** |
| Corrigir ou melhorar o código | Pull request (seção 6) |
| Melhorar a documentação | Pull request só com os arquivos `.md` |
| Testar no celular | Use o app e conte numa issue o que foi difícil |
| Avisar de uma falha de segurança | Relato **privado** (seção 4), nunca issue pública |

As issues com o rótulo `suporte` vêm dos chamados abertos dentro do sistema e já chegam sem dados
pessoais. Pode comentar e propor correção nelas como em qualquer outra.

## 3. Relatar um problema ou sugerir uma ideia

1. Procure nas issues se alguém já relatou. Se sim, comente lá em vez de abrir outra.
2. Abra uma issue nova escolhendo **Problema** ou **Ideia**. A issue em branco é desligada de propósito.
3. Num problema, diga o que você fez, o que esperava, o que aconteceu, em qual tela e em qual aparelho
   ou navegador.
4. Prints ajudam, mas **apague ou cubra** nome, CPF, CNPJ, telefone, e-mail, endereço e valores reais
   antes de enviar.

## 4. Relatar uma falha de segurança

Nunca em issue, PR, comentário ou discussão pública. Use o relato privado da aba **Security** do
repositório, como explica o [SECURITY.md](SECURITY.md). Não teste a falha em contas de outras pessoas
nem no sistema publicado: use o seu ambiente local.

## 5. Preparar o ambiente

Pré-requisitos: **Java 25**, **Maven 3.9+**, **Node 22.12+** (o Docker e o CI usam o Node 26), um **Postgres** (local ou um projeto
gratuito seu no Supabase) e o **Docker** ligado para os testes de integração.

```bash
git clone https://github.com/<seu-usuario>/RuralManager-open.git
cd RuralManager-open

cp .env.example .env           # preencha com valores do SEU ambiente local
set -a; source .env; set +a
mvn spring-boot:run            # API em http://localhost:8080

cd frontend
npm ci
npm run dev                    # site em http://localhost:5173
```

O passo a passo completo, com cada variável, está no [README](README.md#passo-a-passo). Para criar
conta sem configurar e-mail, use `RM_EXIGIR_VERIFICACAO_EMAIL=false` **só no seu ambiente local**.

O `.env` fica fora do Git (está no `.gitignore`). Nunca o envie e nunca copie valores de produção
para ele.

## 6. Passo a passo de uma contribuição

1. **Converse antes**, se a mudança for grande: abra ou comente uma issue.
2. **Faça um fork** do repositório no GitHub e clone o seu fork.
3. **Crie uma branch** a partir da `main` atualizada (padrão na seção 7).
4. **Faça a mudança** em passos pequenos, seguindo os padrões da seção 8.
5. **Escreva ou ajuste os testes** (seção 9) e rode tudo no seu computador.
6. **Atualize a documentação** do que mudou (seção 10). PR sem documentação atualizada não é aprovado.
7. **Abra o pull request** para a `main` do repositório original e preencha o modelo inteiro.
8. **Acompanhe o CI e a revisão.** Responda os comentários com novos commits na mesma branch.
9. Depois de aprovado, a mantenedora faz o merge (seção 12).

Um PR resolve uma coisa só. Se apareceu outra melhoria no caminho, abra outro PR.

## 7. Padrão de branches e commits

**Branches:** tipo e assunto curto, em minúsculas, com hífen.

- `correcao/data-da-colheita`
- `melhoria/filtro-por-safra`
- `docs/guia-de-instalacao`
- `seguranca/limite-de-tentativas`

**Commits:** uma linha de resumo em português, com até uns 72 caracteres, dizendo o que a mudança
faz. Se precisar, deixe uma linha em branco e explique o porquê no corpo.

```
Aceita safra de um ano só, além de ano e ano seguinte

A cebola atravessa o ano, mas quem planta milho de verão fecha a
safra no mesmo ano. O formulário passa a aceitar os dois formatos.
```

- Commits pequenos e com sentido próprio. Evite "ajustes" ou "wip" no histórico final.
- Não inclua linhas de atribuição automática de ferramentas (como `Co-Authored-By`).
- Nunca reescreva o histórico da `main`.

## 8. Padrões de código

**Gerais**

- Nomes de domínio em português: `Safra`, `Colheita`, `GastoServico`, `dataPlantio`.
- Textos que a pessoa usuária vê em português correto, com acento e crase.
- Código simples primeiro. Comentário explica o **porquê**, não repete o que o código já diz.
- Sem `System.out`, `console.log` ou código comentado esquecido no PR.

**Back-end (Java 25, Spring Boot)**

- Pacotes por assunto em `src/main/java/br/com/ruralmanager/` (`producao`, `comercial`, `conta`…).
- O produtor vem **só do token JWT**. Toda consulta filtra pelo dono, e recurso de outro produtor
  responde 404.
- Regra de negócio que o banco não garante fica na camada de serviço, com teste de integração.
- Relatórios são SQL agregado, sem laços que geram N+1.
- Erro de regra usa `RegraDeNegocioException`, com uma mensagem que a pessoa entenda.
- **Migrations:** arquivo novo com o próximo número (`V16__descricao.sql`). Nunca edite uma migration
  já publicada: o Flyway confere o checksum e a subida quebra.

**Front-end (React, TypeScript, Vite)**

- Telas pensadas primeiro para o celular: botões grandes e poucos campos por tela.
- Use os componentes de `frontend/src/ui/` antes de criar novos.
- Tipos explícitos nas chamadas da API (`frontend/src/api/types.ts`).
- Acessibilidade: todo campo com rótulo e todo botão com texto ou `aria-label`.

## 9. Testes

```bash
mvn test                                    # back: unidade e integração (Docker ligado)
cd frontend && npm run build && npm test    # front: build e testes
```

- Correção de bug vem com um teste que falhava antes e passa depois.
- Regra de negócio nova vem com teste de integração (`src/test/java/.../*IT.java`).
- Nos testes, use só dados inventados (`pessoa@exemplo.com`, CPFs de teste gerados).
- O CI roda os mesmos testes e o CodeQL em cada PR. PR com o CI vermelho não é aprovado.
- Atualização grande de dependência (versão major) vem num PR só dela, com o teste de ponta a ponta
  descrito no PR. O Dependabot abre sozinho só as atualizações pequenas.

## 10. Documentar tudo o que mudou

Toda mudança de código vem com a documentação atualizada **no mesmo PR**. A regra é simples: quem ler
a documentação depois do merge tem que encontrar o sistema descrito como ele ficou.

| Se você mudou… | Atualize |
|---|---|
| Qualquer coisa que a pessoa usuária percebe | `CHANGELOG.md`, na seção **Ainda não publicado** |
| Uma regra de negócio | `docs/REGRAS.md` (a regra, onde está no código e qual teste garante) |
| Uma variável de ambiente nova | `.env.example`, `render.yaml` e a seção do README |
| O banco (migration nova) | `CHANGELOG.md` e, se mudar a operação, `docs/OPERACAO.md` |
| Instalação, publicação ou backup | `README.md` ou `docs/OPERACAO.md` |
| E-mail ou suporte | `docs/EMAIL.md` ou `docs/SUPORTE.md` |
| Uma decisão técnica importante | `docs/CONTEXTO.md` (o que se decidiu e por quê) |
| Código difícil de entender | Um comentário curto explicando o porquê |

O índice de toda a documentação está em [`docs/README.md`](docs/README.md).

## 11. Dados pessoais e LGPD

O RuralManager guarda dados de produtores e dos clientes deles. Por isso:

- **Nunca** coloque dado real de produtor ou de cliente (nome, CPF, CNPJ, telefone, e-mail, endereço,
  valores) em código, teste, issue, PR, print ou commit.
- **Nunca** envie senha, chave de API, token, `.env`, cópia do banco ou endereço de serviço interno.
  Se enviou sem querer, avise em privado pela aba **Security**: apagar o commit não basta, a chave
  precisa ser trocada.
- Dado novo que o sistema passa a guardar precisa de um motivo claro e entra na política de privacidade
  (`frontend/src/pages/Legal.tsx`) e no "Baixar meus dados" (`ContaServico`).
- Nada sai do sistema com dado pessoal: os e-mails escapam o nome, e os chamados só viram issue depois
  do `Anonimizador`. Chamados sobre segurança ou dados pessoais nunca viram issue.
- Os logs não registram senha, código de verificação, token nem CPF.

## 12. Revisão, aprovação e governança

- A mantenedora do projeto é a autora do repositório. Ela revisa, aprova e faz o merge de todo PR
  (veja o arquivo `.github/CODEOWNERS`).
- Todo PR precisa de: CI verde, modelo preenchido, documentação atualizada e aprovação da mantenedora.
- A revisão olha, nesta ordem: segurança e dados pessoais, se a regra de negócio está certa, os testes,
  a documentação e, por último, o estilo.
- Um PR pode ser fechado sem merge se fugir do objetivo do projeto, ficar parado muito tempo sem
  resposta ou trouxer risco aos dados. Sempre com uma explicação.
- O que entra no sistema publicado é decisão da mantenedora. Ideias são bem-vindas, mas nem toda ideia
  entra, e tudo bem.
- Mudanças nestas regras são feitas por PR, como qualquer outra.

## 13. Licença

O RuralManager é distribuído sob a [AGPL-3.0](LICENSE). Ao contribuir, você concorda que o seu
código seja distribuído sob essa mesma licença. Isso quer dizer que qualquer versão modificada, inclusive
uma publicada só como site, precisa manter o código aberto sob a AGPL-3.0.
