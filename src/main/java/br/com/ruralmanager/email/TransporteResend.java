package br.com.ruralmanager.email;

import br.com.ruralmanager.comum.Mascara;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClient;

/**
 * Envio pela API do Resend (resend.com). Com o remetente de teste (onboarding@resend.dev) o Resend so
 * entrega para o e-mail dono da conta: para mandar a qualquer pessoa e preciso verificar um dominio.
 */
final class TransporteResend implements Transporte {

    private static final Logger log = LoggerFactory.getLogger(TransporteResend.class);

    private final RestClient restClient;
    private final String remetente;

    TransporteResend(String apiKey, String remetente) {
        this.remetente = remetente;
        this.restClient = RestClient.builder()
                .baseUrl("https://api.resend.com")
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .build();
        if (remetente.contains("onboarding@resend.dev")) {
            log.warn("Remetente de teste do Resend em uso: so e entregue ao e-mail dono da conta Resend. "
                    + "Verifique um dominio e ajuste RM_EMAIL_REMETENTE, ou use o Gmail (docs/EMAIL.md).");
        }
    }

    @Override
    public String nome() {
        return "Resend";
    }

    @Override
    public boolean enviar(String destinatario, String assunto, String corpoHtml) {
        try {
            restClient.post()
                    .uri("/emails")
                    .body(Map.of("from", remetente, "to", destinatario, "subject", assunto, "html", corpoHtml))
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (Exception e) {
            log.error("Falha ao enviar e-mail via Resend para {}", Mascara.email(destinatario), e);
            return false;
        }
    }
}
