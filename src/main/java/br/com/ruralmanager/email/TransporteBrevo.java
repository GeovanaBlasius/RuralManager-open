package br.com.ruralmanager.email;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClient;

/**
 * Envio pela API de e-mail transacional do Brevo (brevo.com). O plano gratuito manda ate 300 e-mails
 * por dia e aceita como remetente um e-mail comum (um Gmail, por exemplo) confirmado no painel, sem
 * dominio proprio. Fala HTTPS, entao funciona no plano gratuito do Render, que bloqueia SMTP.
 */
final class TransporteBrevo implements Transporte {

    private static final Logger log = LoggerFactory.getLogger(TransporteBrevo.class);
    static final String URL_PADRAO = "https://api.brevo.com";

    private final RestClient restClient;
    private final String nomeRemetente;
    private final String emailRemetente;

    TransporteBrevo(String apiKey, String nomeRemetente, String emailRemetente) {
        this(apiKey, nomeRemetente, emailRemetente, URL_PADRAO);
    }

    /** baseUrl separado so para os testes apontarem para um servidor local. */
    TransporteBrevo(String apiKey, String nomeRemetente, String emailRemetente, String baseUrl) {
        this.nomeRemetente = nomeRemetente;
        this.emailRemetente = emailRemetente;
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("api-key", apiKey)
                .defaultHeader("accept", "application/json")
                .build();
    }

    @Override
    public String nome() {
        return "Brevo";
    }

    @Override
    public boolean enviar(String destinatario, String assunto, String corpoHtml) {
        try {
            restClient.post()
                    .uri("/v3/smtp/email")
                    .body(Map.of(
                            "sender", Map.of("name", nomeRemetente, "email", emailRemetente),
                            "to", List.of(Map.of("email", destinatario)),
                            "subject", assunto,
                            "htmlContent", corpoHtml))
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (Exception e) {
            // A resposta de erro do Brevo explica o motivo (remetente nao confirmado, chave invalida...).
            log.error("Falha ao enviar e-mail via Brevo para {}: {}", destinatario, e.getMessage());
            return false;
        }
    }
}
