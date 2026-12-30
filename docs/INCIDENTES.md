# Resposta a incidentes de segurança

O que fazer quando alguém pode ter acessado, alterado, apagado ou vazado dados do RuralManager sem
autorização. Vale para a instância publicada pela mantenedora e serve de modelo para quem publicar a sua.

Base legal: LGPD (art. 48) e o Regulamento de Comunicação de Incidente de Segurança da ANPD
(Resolução CD/ANPD nº 15, de 24 de abril de 2024). Conferido no texto oficial em 28/12/2026; confira de novo
se o regulamento mudar.

## 1. Perceber

Sinais de que algo está errado:

- **Atividade da conta** (Mais) com entrada, troca de senha ou exclusão que a pessoa não fez, ou muitas
  "tentativas de entrar com senha errada";
- relato pelo GitHub (aba **Security > Report a vulnerability**, veja o [SECURITY.md](../SECURITY.md)) ou
  por chamado de segurança, que nunca sai do sistema;
- erros estranhos nos logs do Render, alerta do Dependabot ou do CodeQL, aviso do Supabase (Advisors);
- segredo (senha do banco, `RM_JWT_SECRET`, chave de e-mail, token do GitHub) commitado, colado em chat ou
  mostrado em print.

Anote **na hora** a data e a hora em que soube, porque o prazo conta a partir daí.

## 2. Conter (primeiras horas)

Do mais simples para o mais forte. Pare quando o problema estiver contido.

| Situação | O que fazer |
| --- | --- |
| Uma conta invadida ou celular perdido | A pessoa troca a senha ou toca em **Sair de todos os aparelhos** (Mais > Senha e aparelhos). Os logins antigos caem na hora. |
| Operador que não deve mais entrar | O titular desliga o acesso em **Mais > Equipe**. O login dele cai na hora. |
| Suspeita sobre muitas contas, ou o segredo do token vazou | Trocar `RM_JWT_SECRET` no Render (gere com `openssl rand -base64 48`). Todo mundo precisa entrar de novo. |
| Senha do banco vazou | Trocar a senha no Supabase (Database > Settings), atualizar `RM_DB_PASSWORD` no Render e `SUPABASE_DB_URL` nos Secrets do GitHub (backup). |
| Chave de e-mail ou token do GitHub vazou | Revogar no painel do serviço (Resend, Google Cloud ou GitHub) e criar uma nova. |
| Ataque em andamento | Suspender a API no Render (Settings > Suspend). O site fica fora do ar, mas os dados param de sair. |

Não apague logs, registros do histórico nem o banco: eles são a prova do que aconteceu. O histórico de
atividades não pode ser alterado e guarda 1 ano.

## 3. Avaliar

Responder, com o que os logs, o histórico de atividades e o banco mostram:

1. O que aconteceu, quando começou e quando foi contido?
2. Quais dados foram afetados: conta (nome, CPF, e-mail, telefone), dados de produção, dados de clientes dos
   produtores?
3. Quantas pessoas, e de quais contas?
4. Os dados estavam protegidos? (senhas com BCrypt não são legíveis; backups são cifrados)
5. **Pode causar risco ou dano relevante** às pessoas? Exemplos: CPF, telefone ou endereço expostos;
   alguém conseguiu entrar numa conta; dados apagados sem cópia. Na dúvida, trate como relevante.

## 4. Comunicar

Se o incidente está confirmado, envolve dado pessoal e pode causar risco ou dano relevante:

- **ANPD:** pelo formulário de Comunicação de Incidente de Segurança no site da ANPD
  ([gov.br/anpd](https://www.gov.br/anpd/pt-br/canais_atendimento/agente-de-tratamento/comunicado-de-incidente-de-seguranca-cis)),
  em até **3 dias úteis** a partir de quando se soube que o incidente afetou dados pessoais. Para agente de
  tratamento de pequeno porte o prazo conta em dobro, e é preciso declarar isso na comunicação. Se faltar
  informação, faça uma comunicação preliminar e complete em até 20 dias úteis.
- **Pessoas afetadas:** no mesmo prazo, por e-mail e por aviso dentro do sistema, em linguagem simples,
  dizendo: o que aconteceu e quando se soube, quais dados foram afetados, os riscos, o que já foi feito, o que
  a pessoa pode fazer (trocar a senha, sair de todos os aparelhos, ficar atenta a contato falso) e o contato
  para dúvidas. Se não der para avisar cada pessoa, publique o aviso no site por pelo menos 3 meses.

Se o incidente não for relevante, não precisa comunicar, mas o registro do passo 5 é obrigatório do mesmo jeito.

## 5. Registrar

Para todo incidente, comunicado ou não, guardar por **pelo menos 5 anos** (fora do repositório público): data
em que se soube, o que aconteceu, quais dados e quantas pessoas, a avaliação de risco, o que foi feito para
corrigir, se e como foi comunicado, e, se não foi, por quê.

## 6. Corrigir e aprender

- Corrigir a causa (PR com teste que mostra a falha corrigida) e publicar.
- Descrever a falha no aviso de segurança do repositório depois de corrigida, sem dados de ninguém.
- Revisar este documento se algum passo não funcionou.

## Contatos

- Mantenedora e controladora dos dados: pelo e-mail das páginas de privacidade e termos.
- Relato de falha: [SECURITY.md](../SECURITY.md).
- Backups e restauração: [OPERACAO.md](OPERACAO.md).
