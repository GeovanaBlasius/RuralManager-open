# Envio de e-mail

O RuralManager manda e-mail em dois momentos: o código de 6 dígitos que confirma um cadastro novo e o código para redefinir a senha. Sem um provedor configurado, essas duas funções respondem 503.

Há dois provedores. Você escolhe pelas variáveis de ambiente da API.

| Provedor | Precisa de domínio? | Limite | Quando usar |
|---|---|---|---|
| **Gmail** (API oficial do Google) | Não: envia da própria conta Gmail | cerca de 500 destinatários por dia (conta Gmail comum) | Enquanto não há domínio próprio |
| **Resend** | Sim, para entregar a qualquer pessoa | 3.000 por mês no plano grátis | Depois de verificar um domínio no Resend |

Com `RM_EMAIL_PROVEDOR` vazio, a API usa o Gmail se ele estiver configurado e, se não, o Resend. Para forçar um deles, use `RM_EMAIL_PROVEDOR=gmail` ou `RM_EMAIL_PROVEDOR=resend`. O log da API diz qual está em uso logo na subida (`E-mails transacionais saem por: ...`).

## Por que a API do Gmail e não SMTP com senha de app

O plano gratuito do Render bloqueia conexões de saída nas portas de SMTP (25, 465 e 587), então `smtp.gmail.com` não funciona lá. A API do Gmail é chamada por HTTPS, que não é bloqueado. A autorização é feita uma vez, por OAuth, só com a permissão de **enviar** e-mail (escopo `gmail.send`): o RuralManager não lê a caixa de entrada.

## Configurar o Gmail (uns 15 minutos, uma vez só)

Faça tudo logado na conta Gmail que vai enviar os e-mails (por exemplo, uma conta só para o sistema).

### 1. Projeto e API

1. Abra o [Google Cloud Console](https://console.cloud.google.com) e crie um projeto chamado `RuralManager`.
2. Em **APIs e serviços > Biblioteca**, procure **Gmail API** e clique em **Ativar**.

### 2. Tela de consentimento

1. Abra **Google Auth Platform** (menu lateral, ou procure por "OAuth" na busca do console) e clique em **Primeiros passos**.
2. Nome do app: `RuralManager`. E-mail de suporte: a própria conta. Público: **Externo**. Contato: a própria conta. Conclua.
3. Em **Público**, clique em **Publicar app** e confirme. Assim o status fica **Em produção**. Não precisa pedir verificação ao Google.
   - Isso importa: com o app em "Teste", o Google invalida a autorização depois de 7 dias e os e-mails param.

### 3. Cliente OAuth

1. Em **Clientes**, clique em **Criar cliente**. Tipo: **Aplicativo da Web**. Nome: `RuralManager API`.
2. Em **URIs de redirecionamento autorizados**, adicione exatamente `https://developers.google.com/oauthplayground`.
3. Crie e copie o **ID do cliente** e a **Chave secreta do cliente**. A chave secreta pode aparecer só agora: guarde num lugar seguro até o passo 5.

### 4. Autorizar a conta e pegar o refresh token

1. Abra o [OAuth 2.0 Playground](https://developers.google.com/oauthplayground), a ferramenta oficial do Google.
2. Clique na engrenagem (canto de cima, à direita), marque **Use your own OAuth credentials** e cole o ID e a chave secreta do passo 3.
3. No campo do **Step 1**, digite `https://www.googleapis.com/auth/gmail.send` e clique em **Authorize APIs**.
4. Entre com a conta que vai enviar. Vai aparecer "O Google não verificou este app": clique em **Avançado** e **Acessar RuralManager (não seguro)**. O aviso aparece porque o app é seu e não passou pela verificação do Google. Permita **Enviar e-mail em seu nome**.
5. No **Step 2**, clique em **Exchange authorization code for tokens** e copie o **Refresh token** (começa com `1//`).

### 5. Render

No painel do Render, serviço da API > **Environment**, adicione:

| Variável | Valor |
|---|---|
| `RM_GMAIL_CLIENT_ID` | ID do cliente (passo 3) |
| `RM_GMAIL_CLIENT_SECRET` | Chave secreta do cliente (passo 3) |
| `RM_GMAIL_REFRESH_TOKEN` | Refresh token (passo 4) |
| `RM_EMAIL_REMETENTE` | `RuralManager <o-email-da-conta@gmail.com>` |
| `RM_EMAIL_PROVEDOR` | `gmail` (opcional: sem ela, o Gmail já tem preferência quando está configurado) |

Salve. O Render reinicia a API. Faça um cadastro de teste com outro e-mail e confira se o código chega.

### Cuidados

- Os três valores do Gmail juntos permitem enviar e-mail pela conta. Guarde só no Render, nunca no repositório.
- Trocar a senha da conta Google invalida o refresh token. Se isso acontecer, ou se os e-mails pararem, repita o passo 4 e troque `RM_GMAIL_REFRESH_TOKEN`.
- Para cortar o acesso de vez: [myaccount.google.com/permissions](https://myaccount.google.com/permissions), escolha RuralManager e remova o acesso.
- Os e-mails saem de um endereço `@gmail.com`, com o nome "RuralManager". Em geral chegam na caixa de entrada, mas vale avisar quem se cadastrar para olhar no spam se não chegar.

## Configurar o Resend (com domínio próprio)

1. Em [resend.com](https://resend.com), **Domains > Add Domain** e cadastre os registros DNS que ele mostrar no seu provedor de domínio.
2. Depois que o domínio ficar **Verified**, crie uma chave em **API Keys**.
3. No Render: `RM_RESEND_API_KEY` = a chave, `RM_EMAIL_REMETENTE` = `RuralManager <nao-responda@seudominio.com.br>` e `RM_EMAIL_PROVEDOR=resend`.

Sem domínio verificado, o remetente de teste `onboarding@resend.dev` só entrega para o e-mail dono da conta Resend.
