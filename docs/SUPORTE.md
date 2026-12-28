# Suporte e chamados

Qualquer usuário abre um chamado em **Suporte**. Quem atende são duas contas da equipe:

| Perfil | Vê | Não vê |
|---|---|---|
| **ADMIN** | Painel de suporte (todos os chamados), catálogos compartilhados | Dados das propriedades |
| **SUPORTE** | Só o painel de suporte: lê, resolve e reabre chamados | Usuários, catálogos, dados das propriedades |

As duas nascem na subida da API, só quando as variáveis estão definidas (senha com 12 caracteres ou mais). Não existe senha padrão.

- `RM_ADMIN_EMAIL` e `RM_ADMIN_SENHA`
- `RM_SUPORTE_EMAIL` e `RM_SUPORTE_SENHA`

## Chamados viram issues no GitHub

Com `RM_GITHUB_TOKEN` e `RM_GITHUB_REPOSITORIO` definidos, cada chamado novo vira uma issue com o rótulo `suporte`, logo depois de salvo. Se o GitHub falhar, a API tenta de novo a cada 15 minutos.

O que vai para a issue, que é pública:

- o título e a descrição, **depois** de tirar e-mails, links, CPF, CNPJ, CEP, telefones, números longos e o nome de quem abriu;
- o número do chamado.

O que **nunca** vai: o nome, o e-mail e os dados da conta de quem abriu. O contato fica só no banco, visível para a equipe no painel.

### Chamados de segurança ficam privados

Quando o título ou o texto falam de senha, invasão, vazamento, fraude, ataque, dados pessoais, LGPD, CPF e afins, o chamado é marcado como **sensível**:

- não vira issue;
- aparece no painel com o aviso "fica só aqui";
- manda um e-mail curto para `RM_SUPORTE_AVISO_EMAIL` (ou `RM_ADMIN_EMAIL`), só com o número do chamado.

Na dúvida, o sistema trata como sensível.

## Criar o token do GitHub (grátis)

1. No GitHub: **Settings > Developer settings > Personal access tokens > Fine-grained tokens > Generate new token**.
2. Nome: `RuralManager suporte`. Validade: até 1 ano (anote para trocar antes de vencer).
3. **Repository access:** *Only select repositories* e escolha só o repositório do projeto.
4. **Permissions > Repository permissions > Issues:** *Read and write*. Deixe todo o resto em *No access*.
5. Gere e copie o token (começa com `github_pat_`).
6. No Render, serviço da API > **Environment**:
   - `RM_GITHUB_TOKEN` = o token
   - `RM_GITHUB_REPOSITORIO` = `dono/nome` do repositório, por exemplo `GeovanaBlasius/RuralManager-open`

Com essa permissão, o token só lê e cria issues nesse repositório: não lê código privado, não faz push e não mexe em configurações. Se vazar, apague em **Fine-grained tokens** e gere outro.
