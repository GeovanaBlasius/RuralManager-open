# Segurança

## Como relatar uma falha

Achou uma falha de segurança (acesso a dados de outro produtor, login burlado, vazamento de senha, token ou dado pessoal)?
**Não abra uma issue pública** e não abra chamado no app com os detalhes.

Use o relato privado do GitHub: aba **Security** deste repositório > **Report a vulnerability**
([link direto](https://github.com/GeovanaBlasius/RuralManager-open/security/advisories/new)).
Só a mantenedora vê. Descreva o passo a passo para reproduzir e o que dá para acessar. Não teste com dados de pessoas reais.

A resposta vem em até 7 dias. Depois de corrigida, a falha é descrita no aviso de segurança do repositório.

## O que já é garantido

- Cada produtor só enxerga os próprios dados: o produtor vem do token, nunca do pedido, e registro alheio responde 404;
- Senhas com BCrypt, token JWT com validade curta, limite de tentativas no login, nos códigos por e-mail e na exclusão da conta;
- Perfis separados: o Suporte só atende chamados; o administrador não vê os dados das propriedades;
- Nenhuma senha, chave ou URL de banco no código: tudo por variável de ambiente (`.env.example`) ou Secrets do GitHub;
- Cabeçalhos de segurança no site (CSP, HSTS, Permissions-Policy) e na API;
- Banco no Supabase com RLS e sem privilégio para os papéis da API pública;
- Chamados comuns viram issue só depois de tirar os dados pessoais; os de segurança nunca saem do sistema;
- Backup diário criptografado do banco; CodeQL e Dependabot no repositório;
- Logins que caem na hora ao trocar a senha, ao sair de todos os aparelhos ou ao ter o acesso desligado;
- Histórico de atividades que não pode ser alterado, guardado por 1 ano.

Se acontecer um incidente, o passo a passo está em [`docs/INCIDENTES.md`](docs/INCIDENTES.md).

## Se você for publicar o seu

- Gere um `RM_JWT_SECRET` novo (`openssl rand -base64 48`); nunca reutilize o dos testes;
- Nunca commite `.env`, `config.properties` ou arquivos `.dump`;
- Deixe `RM_DEMO_HABILITADO` e `RM_OPENAPI` desligados em produção;
- Use um token do GitHub *fine-grained*, só com Issues no seu repositório, para `RM_GITHUB_TOKEN`;
- Troque o e-mail de contato das páginas de privacidade e termos com `VITE_CONTATO_EMAIL` no build do front.
