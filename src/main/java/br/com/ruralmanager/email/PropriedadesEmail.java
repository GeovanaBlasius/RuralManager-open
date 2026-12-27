package br.com.ruralmanager.email;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuracao do envio de e-mail. Ha dois provedores: o Brevo (aceita um e-mail comum como
 * remetente, sem dominio proprio) e o Resend (precisa de dominio verificado para entregar a qualquer
 * pessoa). Passo a passo em docs/EMAIL.md.
 *
 * @param provedor          "brevo", "resend" ou vazio/"auto" (usa o Brevo se estiver configurado,
 *                          senao o Resend)
 * @param resendApiKey      chave da API do Resend (resend.com)
 * @param brevoApiKey       chave da API do Brevo (brevo.com > SMTP e API > Chaves de API)
 * @param remetente         remetente dos e-mails, no formato "Nome &lt;email&gt;". No Brevo o e-mail precisa
 *                          estar confirmado como remetente no painel
 * @param exigirVerificacao se true, cadastro novo so entra depois de confirmar o codigo enviado por e-mail
 */
@ConfigurationProperties(prefix = "rm.email")
public record PropriedadesEmail(String provedor,
                                String resendApiKey,
                                String brevoApiKey,
                                String remetente,
                                boolean exigirVerificacao) {
}
