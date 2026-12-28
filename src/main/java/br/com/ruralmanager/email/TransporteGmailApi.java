package br.com.ruralmanager.email;

import br.com.ruralmanager.comum.Mascara;
import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * Envio pela API do Gmail (gmail.googleapis.com), autorizada por OAuth com o escopo gmail.send.
 * O e-mail sai da propria conta Gmail que autorizou (por exemplo ruralmanager123@gmail.com).
 *
 * Por que nao SMTP com senha de app: o plano gratuito do Render bloqueia conexoes de saida nas portas
 * de SMTP (25, 465 e 587). A API do Gmail fala HTTPS (porta 443), que nao e bloqueado.
 *
 * Com o refresh token guardado no ambiente, troca por um access token (vale cerca de 1 hora, fica
 * em memoria ate perto de vencer) e envia a mensagem MIME em base64url.
 */
final class TransporteGmailApi implements Transporte {

    private static final Logger log = LoggerFactory.getLogger(TransporteGmailApi.class);
    static final String URL_TOKEN = "https://oauth2.googleapis.com";
    static final String URL_GMAIL = "https://gmail.googleapis.com";

    private final String clientId;
    private final String clientSecret;
    private final String refreshToken;
    private final String nomeRemetente;
    private final String emailRemetente;
    private final RestClient token;
    private final RestClient gmail;
    private final Clock relogio;

    private String accessToken;
    private Instant venceEm = Instant.EPOCH;

    TransporteGmailApi(String clientId, String clientSecret, String refreshToken,
                       String nomeRemetente, String emailRemetente) {
        this(clientId, clientSecret, refreshToken, nomeRemetente, emailRemetente, URL_TOKEN, URL_GMAIL,
                Clock.systemUTC());
    }

    /** Enderecos e relogio separados so para os testes. */
    TransporteGmailApi(String clientId, String clientSecret, String refreshToken, String nomeRemetente,
                       String emailRemetente, String urlToken, String urlGmail, Clock relogio) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.refreshToken = refreshToken;
        this.nomeRemetente = nomeRemetente;
        this.emailRemetente = emailRemetente;
        this.token = RestClient.builder().baseUrl(urlToken).build();
        this.gmail = RestClient.builder().baseUrl(urlGmail).build();
        this.relogio = relogio;
    }

    @Override
    public String nome() {
        return "Gmail (API)";
    }

    @Override
    public boolean enviar(String destinatario, String assunto, String corpoHtml) {
        try {
            String raw = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mensagemMime(destinatario, assunto, corpoHtml).getBytes(StandardCharsets.UTF_8));
            gmail.post()
                    .uri("/gmail/v1/users/me/messages/send")
                    .header("Authorization", "Bearer " + accessToken())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("raw", raw))
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (Exception e) {
            // Sem detalhes da resposta no log: ela pode citar o token. A mensagem do erro basta.
            log.error("Falha ao enviar e-mail pela API do Gmail para {}: {}", Mascara.email(destinatario), e.getMessage());
            synchronized (this) {
                venceEm = Instant.EPOCH; // na proxima tentativa pede um token novo
            }
            return false;
        }
    }

    private synchronized String accessToken() {
        Instant agora = relogio.instant();
        if (accessToken != null && agora.isBefore(venceEm)) {
            return accessToken;
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        form.add("refresh_token", refreshToken);
        form.add("grant_type", "refresh_token");
        JsonNode resp = token.post()
                .uri("/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(JsonNode.class);
        if (resp == null || resp.path("access_token").asText("").isEmpty()) {
            throw new IllegalStateException("o Google não devolveu access_token");
        }
        accessToken = resp.path("access_token").asText();
        long segundos = resp.path("expires_in").asLong(3600);
        venceEm = agora.plusSeconds(Math.max(60, segundos - 120));
        return accessToken;
    }

    /** Mensagem RFC 5322 com corpo HTML em UTF-8. Remove quebras de linha dos campos de cabecalho. */
    String mensagemMime(String destinatario, String assunto, String corpoHtml) {
        String para = semQuebra(destinatario);
        String de = "=?UTF-8?B?" + b64(semQuebra(nomeRemetente)) + "?= <" + semQuebra(emailRemetente) + ">";
        return "From: " + de + "\r\n"
                + "To: " + para + "\r\n"
                + "Subject: =?UTF-8?B?" + b64(semQuebra(assunto)) + "?=\r\n"
                + "MIME-Version: 1.0\r\n"
                + "Content-Type: text/html; charset=UTF-8\r\n"
                + "Content-Transfer-Encoding: base64\r\n"
                + "\r\n"
                + Base64.getMimeEncoder().encodeToString(corpoHtml.getBytes(StandardCharsets.UTF_8)) + "\r\n";
    }

    private static String b64(String s) {
        return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    private static String semQuebra(String s) {
        return s == null ? "" : s.replace("\r", "").replace("\n", "").trim();
    }
}
