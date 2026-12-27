# Envio de e-mail

O RuralManager manda e-mail em dois momentos: o código de 6 dígitos que confirma um cadastro novo e o código para redefinir a senha. Sem um provedor configurado, essas duas funções respondem 503.

Há dois provedores. Você escolhe pelas variáveis de ambiente da API.

| Provedor | Precisa de domínio? | Limite grátis | Quando usar |
|---|---|---|---|
| **Brevo** | Não: aceita um e-mail comum confirmado como remetente | 300 e-mails por dia | Enquanto não há domínio próprio |
| **Resend** | Sim, para entregar a qualquer pessoa | 3.000 por mês | Depois de verificar um domínio no Resend |

Com `RM_EMAIL_PROVEDOR` vazio, a API usa o Brevo se ele estiver configurado e, se não, o Resend. Para forçar um deles, use `RM_EMAIL_PROVEDOR=brevo` ou `RM_EMAIL_PROVEDOR=resend`. O log da API diz qual está em uso logo na subida (`E-mails transacionais saem por: ...`).

## Por que não SMTP

O plano gratuito do Render bloqueia conexões de saída nas portas de SMTP (25, 465 e 587), então `smtp.gmail.com` e o SMTP de qualquer provedor não funcionam lá. Brevo e Resend são chamados pela API HTTPS, que não é bloqueada.

## Configurar o Brevo

1. Crie uma conta grátis em [brevo.com](https://www.brevo.com).
2. Confirme o remetente: menu **Remetentes, domínios e IPs dedicados** (Senders, Domains & Dedicated IPs) > **Remetentes** > **Adicionar remetente**. Use o nome `RuralManager` e o e-mail que vai enviar (um Gmail serve). O Brevo manda um código para esse e-mail; digite o código para confirmar.
3. Gere a chave: menu **SMTP e API** > aba **Chaves de API** > **Gerar nova chave de API**. Copie a chave (começa com `xkeysib-`); ela só aparece uma vez.
4. No painel do Render, serviço da API > **Environment**:
   - `RM_BREVO_API_KEY` = a chave do passo 3
   - `RM_EMAIL_REMETENTE` = `RuralManager <o-email-do-passo-2>`
   - Opcional: `RM_EMAIL_PROVEDOR=brevo` (sem ela, o Brevo já tem preferência quando está configurado)
5. Salve. O Render reinicia a API. Faça um cadastro de teste com outro e-mail e confira se o código chega (olhe também no spam).

### Cuidados

- **Spam:** sem domínio próprio, o e-mail sai com um endereço gratuito (como `@gmail.com`) enviado pelos servidores do Brevo. Alguns provedores desconfiam disso e podem mandar o código para o spam. Avise quem for se cadastrar para olhar lá. Com domínio próprio autenticado no Brevo (ou no Resend), isso some.
- Guarde a chave só no Render. Se vazar, apague em **SMTP e API > Chaves de API** e gere outra.
- Contas novas do Brevo às vezes passam por uma revisão antes de liberar o envio. Se a API do RuralManager registrar recusa do Brevo no log, confira os avisos no painel do Brevo.

## Configurar o Resend (com domínio próprio)

1. Em [resend.com](https://resend.com), **Domains > Add Domain** e cadastre os registros DNS que ele mostrar no seu provedor de domínio.
2. Depois que o domínio ficar **Verified**, crie uma chave em **API Keys**.
3. No Render: `RM_RESEND_API_KEY` = a chave, `RM_EMAIL_REMETENTE` = `RuralManager <nao-responda@seudominio.com.br>` e `RM_EMAIL_PROVEDOR=resend`.

Sem domínio verificado, o remetente de teste `onboarding@resend.dev` só entrega para o e-mail dono da conta Resend.
