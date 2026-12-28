package br.com.ruralmanager.email;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuracao do envio de e-mail. Ha dois provedores: a API do Gmail (envia da propria conta Gmail,
 * sem dominio proprio) e o Resend (precisa de dominio verificado para entregar a qualquer pessoa).
 * Passo a passo em docs/EMAIL.md.
 *
 * @param provedor           "gmail", "resend" ou vazio/"auto" (usa o Gmail se estiver configurado,
 *                           senao o Resend)
 * @param resendApiKey       chave da API do Resend (resend.com)
 * @param gmailClientId      ID do cliente OAuth criado no Google Cloud
 * @param gmailClientSecret  chave secreta desse cliente OAuth
 * @param gmailRefreshToken  refresh token da conta Gmail que envia, com o escopo gmail.send
 * @param remetente          remetente dos e-mails, no formato "Nome &lt;email&gt;". No Gmail o e-mail precisa
 *                           ser o da conta que autorizou
 * @param exigirVerificacao  se true, cadastro novo so entra depois de confirmar o codigo enviado por e-mail
 */
@ConfigurationProperties(prefix = "rm.email")
public record PropriedadesEmail(String provedor,
                                String resendApiKey,
                                String gmailClientId,
                                String gmailClientSecret,
                                String gmailRefreshToken,
                                String remetente,
                                boolean exigirVerificacao) {
}
