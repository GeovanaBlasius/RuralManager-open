# Segurança

## Como relatar uma falha

Achou uma falha de segurança (acesso a dados de outro produtor, login burlado, vazamento de senha ou token)?
**Não abra uma issue pública.** Use o botão **Report a vulnerability** na aba **Security** deste repositório
(relato privado do GitHub). Descreva o passo a passo para reproduzir e o que dá para acessar.

A resposta vem em até 7 dias. Depois de corrigida, a falha é descrita nas notas da versão.

## O que já é garantido

- Cada produtor só enxerga os próprios dados: o produtor vem do token, nunca do pedido, e registro alheio responde 404;
- Senhas com BCrypt, token JWT com validade curta, limitador de tentativas de login;
- Nenhuma senha, chave ou URL de banco no código: tudo por variável de ambiente (`.env.example`) ou Secrets do GitHub;
- Cabeçalhos de segurança no site (CSP, HSTS, Permissions-Policy) e na API;
- Backup diário criptografado do banco.

## Se você for publicar o seu

- Gere um `RM_JWT_SECRET` novo (`openssl rand -base64 48`); nunca reutilize o dos testes;
- Nunca commite `.env`, `config.properties` ou arquivos `.dump`;
- Deixe `RM_DEMO_HABILITADO` e `RM_OPENAPI` desligados em produção.
