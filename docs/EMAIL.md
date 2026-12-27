# Envio de e-mail

O RuralManager manda e-mail em dois momentos: o código de 6 dígitos que confirma um cadastro novo e o código para redefinir a senha. Sem um provedor configurado, essas duas funções respondem 503.

Há dois provedores. Você escolhe pelas variáveis de ambiente da API.

| Provedor | Precisa de domínio? | Limite grátis | Quando usar |
|---|---|---|---|
| **Gmail** (via Google Apps Script) | Não | 100 destinatários por dia (conta Gmail comum) | Enquanto não há domínio próprio |
| **Resend** | Sim, para entregar a qualquer pessoa | 3.000 por mês | Depois de verificar um domínio no Resend |

Com `RM_EMAIL_PROVEDOR` vazio, a API usa o Gmail se ele estiver configurado e, se não, o Resend. Para forçar um deles, use `RM_EMAIL_PROVEDOR=gmail` ou `RM_EMAIL_PROVEDOR=resend`. O log da API diz qual está em uso logo na subida (`E-mails transacionais saem por: ...`).

## Por que não SMTP do Gmail

O plano gratuito do Render bloqueia conexões de saída nas portas de SMTP (25, 465 e 587), então `smtp.gmail.com` não funciona lá. O script do Apps Script roda na conta Google e é chamado por HTTPS, que não é bloqueado. O e-mail sai do próprio Gmail, com o nome "RuralManager".

## Configurar o Gmail (uns 10 minutos)

1. Entre em [script.google.com](https://script.google.com) com a conta Gmail que vai enviar os e-mails e clique em **Novo projeto**. Dê o nome `RuralManager e-mail`.
2. Apague o conteúdo do arquivo `Código.gs` e cole o conteúdo de [`docs/email-gmail/Codigo.gs`](email-gmail/Codigo.gs). Salve (Ctrl+S).
3. Na barra de cima, escolha a função **criarSegredo** e clique em **Executar**.
   - O Google pede permissão. Clique em **Revisar permissões**, escolha a sua conta, depois em **Avançado** e **Acessar RuralManager e-mail (não seguro)**. O aviso aparece porque o script é seu e não passou pela verificação do Google. A permissão pedida é só para **enviar e-mail como você**; o script não lê a sua caixa de entrada.
   - No **Registro de execução**, embaixo, aparece `Copie para RM_GMAIL_SCRIPT_SEGREDO no Render: ...`. Copie esse valor.
4. Clique em **Implantar > Nova implantação**. Na engrenagem de "Selecionar tipo", escolha **App da Web**.
   - **Executar como:** Eu.
   - **Quem pode acessar:** Qualquer pessoa. (O script recusa qualquer pedido sem o segredo.)
   - Clique em **Implantar** e copie a **URL do app da Web**, que termina em `/exec`.
5. No painel do Render, serviço da API > **Environment**, adicione:
   - `RM_GMAIL_SCRIPT_URL` = a URL do passo 4
   - `RM_GMAIL_SCRIPT_SEGREDO` = o valor do passo 3
   - Opcional: `RM_EMAIL_PROVEDOR=gmail` (sem ela, o Gmail já tem preferência quando está configurado)
6. Salve. O Render reinicia a API. Faça um cadastro de teste com outro e-mail e confira se o código chega.

Se você mudar o script depois, publique de novo em **Implantar > Gerenciar implantações > editar (lápis) > Versão: Nova versão**. Sem isso, a URL continua rodando a versão antiga.

### Cuidados

- O segredo e a URL juntos permitem enviar e-mail pela sua conta. Guarde os dois só no Render. Se vazarem, rode `criarSegredo` de novo (gera outro) e troque `RM_GMAIL_SCRIPT_SEGREDO`.
- Para desligar de vez, em **Implantar > Gerenciar implantações**, arquive a implantação.
- O limite de 100 destinatários por dia é do Google para contas Gmail comuns. Passando disso, o envio falha até o dia seguinte e o log da API mostra o erro.

## Configurar o Resend (com domínio próprio)

1. Em [resend.com](https://resend.com), **Domains > Add Domain** e cadastre os registros DNS que ele mostrar no seu provedor de domínio.
2. Depois que o domínio ficar **Verified**, crie uma chave em **API Keys**.
3. No Render: `RM_RESEND_API_KEY` = a chave, `RM_EMAIL_REMETENTE` = `RuralManager <nao-responda@seudominio.com.br>` e `RM_EMAIL_PROVEDOR=resend`.

Sem domínio verificado, o remetente de teste `onboarding@resend.dev` só entrega para o e-mail dono da conta Resend.
