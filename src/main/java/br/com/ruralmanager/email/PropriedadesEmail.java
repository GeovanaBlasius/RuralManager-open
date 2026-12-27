package br.com.ruralmanager.email;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuracao do envio de e-mail. Ha dois jeitos de mandar: pelo Resend (precisa de dominio proprio
 * verificado para entregar a qualquer pessoa) ou por um Gmail comum, atraves de um pequeno script do
 * Google Apps Script publicado na conta Google de quem administra o sistema (ver docs/EMAIL.md).
 *
 * @param provedor           "resend", "gmail" ou vazio/"auto" (usa o Gmail se estiver configurado,
 *                           senao o Resend)
 * @param resendApiKey       chave da API do Resend (resend.com)
 * @param remetente          endereco "De" dos e-mails. No Gmail so o nome antes do &lt;...&gt; e usado:
 *                           o endereco e sempre o da conta Google do script
 * @param gmailScriptUrl     URL de implantacao do script (https://script.google.com/macros/s/.../exec)
 * @param gmailScriptSegredo segredo compartilhado com o script; o mesmo valor fica nas propriedades do script
 * @param exigirVerificacao  se true, cadastro novo so entra depois de confirmar o codigo enviado por e-mail
 */
@ConfigurationProperties(prefix = "rm.email")
public record PropriedadesEmail(String provedor,
                                String resendApiKey,
                                String remetente,
                                String gmailScriptUrl,
                                String gmailScriptSegredo,
                                boolean exigirVerificacao) {
}
