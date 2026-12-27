package br.com.ruralmanager.email;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Envio por um Gmail comum atraves de um script do Google Apps Script (docs/email-gmail/Codigo.gs)
 * publicado como app da Web na conta Google de quem administra o sistema. O e-mail sai dessa conta.
 *
 * Por que nao SMTP: o plano gratuito do Render bloqueia conexoes de saida nas portas de SMTP
 * (25, 465 e 587). O script fala HTTPS (porta 443), que nao e bloqueado.
 *
 * O Apps Script responde ao POST com um redirecionamento 302 para script.googleusercontent.com, onde
 * fica a resposta. O HttpClient do Java segue o 302 com GET, que e exatamente o que o Google espera.
 */
final class TransporteGmailScript implements Transporte {

    private static final Logger log = LoggerFactory.getLogger(TransporteGmailScript.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    private final URI url;
    private final String segredo;
    private final String nomeRemetente;
    private final HttpClient http;

    TransporteGmailScript(String url, String segredo, String nomeRemetente) {
        this.url = URI.create(url.trim());
        this.segredo = segredo;
        this.nomeRemetente = nomeRemetente;
        this.http = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    /** Aceita so o endereco do Apps Script (ou localhost, para testes). Evita mandar o segredo para outro lugar. */
    static boolean urlValida(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }
        try {
            URI u = URI.create(url.trim());
            String host = u.getHost() == null ? "" : u.getHost();
            boolean local = "http".equals(u.getScheme()) && ("localhost".equals(host) || "127.0.0.1".equals(host));
            boolean google = "https".equals(u.getScheme()) && "script.google.com".equals(host)
                    && u.getPath() != null && u.getPath().startsWith("/macros/s/");
            return local || google;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    @Override
    public String nome() {
        return "Gmail (Apps Script)";
    }

    @Override
    public boolean enviar(String destinatario, String assunto, String corpoHtml) {
        Map<String, String> corpo = new LinkedHashMap<>();
        corpo.put("segredo", segredo);
        corpo.put("para", destinatario);
        corpo.put("assunto", assunto);
        corpo.put("html", corpoHtml);
        corpo.put("nome", nomeRemetente);
        try {
            HttpRequest req = HttpRequest.newBuilder(url)
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(corpo)))
                    .build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() / 100 != 2) {
                log.error("Gmail (Apps Script) respondeu HTTP {} ao enviar para {}", resp.statusCode(), destinatario);
                return false;
            }
            JsonNode r = lerJson(resp.body());
            if (r != null && r.path("ok").asBoolean(false)) {
                return true;
            }
            String erro = r == null ? "resposta nao e JSON (o script esta publicado com acesso para 'Qualquer pessoa'?)"
                    : r.path("erro").asText("sem detalhe");
            log.error("Gmail (Apps Script) recusou o envio para {}: {}", destinatario, erro);
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Envio pelo Gmail (Apps Script) interrompido para {}", destinatario);
            return false;
        } catch (Exception e) {
            log.error("Falha ao enviar e-mail pelo Gmail (Apps Script) para {}", destinatario, e);
            return false;
        }
    }

    private static JsonNode lerJson(String texto) {
        try {
            JsonNode n = JSON.readTree(texto);
            return n != null && n.isObject() ? n : null;
        } catch (Exception e) {
            return null;
        }
    }
}
