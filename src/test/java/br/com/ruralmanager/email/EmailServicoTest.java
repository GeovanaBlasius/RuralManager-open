package br.com.ruralmanager.email;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Sem rede: o Google (token OAuth e API do Gmail) e um servidor HTTP local com as mesmas rotas. */
class EmailServicoTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    private HttpServer servidor;
    private final AtomicReference<String> formToken = new AtomicReference<>();
    private final AtomicReference<String> autorizacao = new AtomicReference<>();
    private final AtomicReference<JsonNode> enviado = new AtomicReference<>();
    private final AtomicInteger pedidosDeToken = new AtomicInteger();
    private final AtomicInteger statusEnvio = new AtomicInteger(200);
    private final AtomicInteger statusToken = new AtomicInteger(200);

    @BeforeEach
    void subirGoogleFalso() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/token", troca -> {
            pedidosDeToken.incrementAndGet();
            formToken.set(new String(troca.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            responder(troca, statusToken.get(), statusToken.get() == 200
                    ? "{\"access_token\":\"ya29.token" + pedidosDeToken.get() + "\",\"expires_in\":3599}"
                    : "{\"error\":\"invalid_grant\"}");
        });
        servidor.createContext("/gmail/v1/users/me/messages/send", troca -> {
            autorizacao.set(troca.getRequestHeaders().getFirst("Authorization"));
            enviado.set(JSON.readTree(troca.getRequestBody()));
            responder(troca, statusEnvio.get(), statusEnvio.get() == 200 ? "{\"id\":\"1\"}" : "{\"error\":{}}");
        });
        servidor.start();
    }

    private static void responder(com.sun.net.httpserver.HttpExchange troca, int status, String json)
            throws IOException {
        byte[] corpo = json.getBytes(StandardCharsets.UTF_8);
        troca.getResponseHeaders().add("Content-Type", "application/json");
        troca.sendResponseHeaders(status, corpo.length);
        troca.getResponseBody().write(corpo);
        troca.close();
    }

    @AfterEach
    void derrubar() {
        servidor.stop(0);
    }

    private TransporteGmailApi gmailLocal(Clock relogio) {
        String base = "http://127.0.0.1:" + servidor.getAddress().getPort();
        return new TransporteGmailApi("id-cliente", "segredo-cliente", "1//refresh", "RuralManager",
                "ruralmanager123@gmail.com", base, base, relogio);
    }

    private static PropriedadesEmail props(String provedor, String resend, String gmail, String remetente) {
        return new PropriedadesEmail(provedor, resend, gmail, gmail, gmail, remetente, true);
    }

    @Test
    void semNadaConfiguradoNaoHaEnvio() {
        EmailServico s = new EmailServico(props("", "", "", ""));
        assertThat(s.disponivel()).isFalse();
        assertThat(s.enviar("a@b.com", "x", "<p>x</p>")).isFalse();
    }

    @Test
    void soResendUsaResend() {
        assertThat(new EmailServico(props(null, "re_123", null, null)).provedor()).isEqualTo("Resend");
    }

    @Test
    void comOsDoisOAutoPrefereOGmail() {
        EmailServico s = new EmailServico(props("", "re_123", "x", "RuralManager <ruralmanager123@gmail.com>"));
        assertThat(s.provedor()).isEqualTo("Gmail (API)");
    }

    @Test
    void provedorExplicitoGanhaDoAuto() {
        EmailServico s = new EmailServico(props("RESEND", "re_123", "x", "RuralManager <ruralmanager123@gmail.com>"));
        assertThat(s.provedor()).isEqualTo("Resend");
    }

    @Test
    void gmailIncompletoOuSemRemetenteNaoEUsado() {
        assertThat(new EmailServico(new PropriedadesEmail("", "", "id", "", "token", "a@gmail.com", true))
                .disponivel()).isFalse();
        // O remetente de teste do Resend nao serve no Gmail: o auto cai para o Resend.
        assertThat(new EmailServico(props("", "re_123", "x", "RuralManager <onboarding@resend.dev>")).provedor())
                .isEqualTo("Resend");
        assertThat(new EmailServico(props("gmail", "re_123", "", "a@gmail.com")).disponivel()).isFalse();
        assertThat(new EmailServico(props("outro", "re_123", "", "")).disponivel()).isFalse();
    }

    @Test
    void enviaPelaApiComTokenRenovadoEMensagemMime() {
        boolean ok = gmailLocal(Clock.systemUTC()).enviar("pessoa@exemplo.com", "Confirme seu e-mail", "<p>123456</p>");

        assertThat(ok).isTrue();
        String form = URLDecoder.decode(formToken.get(), StandardCharsets.UTF_8);
        assertThat(form).contains("grant_type=refresh_token", "refresh_token=1//refresh",
                "client_id=id-cliente", "client_secret=segredo-cliente");
        assertThat(autorizacao.get()).isEqualTo("Bearer ya29.token1");

        String mime = new String(Base64.getUrlDecoder().decode(enviado.get().path("raw").asText()),
                StandardCharsets.UTF_8);
        assertThat(mime).contains("To: pessoa@exemplo.com\r\n", "<ruralmanager123@gmail.com>",
                "Content-Type: text/html; charset=UTF-8");
        String corpo = mime.substring(mime.indexOf("\r\n\r\n") + 4).replaceAll("\\s", "");
        assertThat(new String(Base64.getDecoder().decode(corpo), StandardCharsets.UTF_8)).isEqualTo("<p>123456</p>");
    }

    @Test
    void reaproveitaOTokenAtePertoDeVencer() {
        AtomicReference<Instant> agora = new AtomicReference<>(Instant.parse("2026-12-28T12:00:00Z"));
        Clock relogio = new Clock() {
            @Override public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
            @Override public Clock withZone(java.time.ZoneId z) { return this; }
            @Override public Instant instant() { return agora.get(); }
        };
        TransporteGmailApi t = gmailLocal(relogio);
        t.enviar("a@exemplo.com", "x", "<p>x</p>");
        t.enviar("b@exemplo.com", "x", "<p>x</p>");
        assertThat(pedidosDeToken.get()).isEqualTo(1);

        agora.set(agora.get().plusSeconds(3500));
        t.enviar("c@exemplo.com", "x", "<p>x</p>");
        assertThat(pedidosDeToken.get()).isEqualTo(2);
        assertThat(autorizacao.get()).isEqualTo("Bearer ya29.token2");
    }

    @Test
    void cabecalhoNaoAceitaQuebraDeLinha() {
        String mime = gmailLocal(Clock.systemUTC())
                .mensagemMime("a@b.com\r\nBcc: intruso@x.com", "Oi\nBcc: outro@x.com", "<p>x</p>");
        assertThat(mime).doesNotContain("\r\nBcc:").doesNotContain("\nBcc:");
    }

    @Test
    void recusaDoGoogleViraFalse() {
        statusEnvio.set(403);
        assertThat(gmailLocal(Clock.systemUTC()).enviar("pessoa@exemplo.com", "x", "<p>x</p>")).isFalse();
        statusEnvio.set(200);
        statusToken.set(400); // refresh token revogado ou vencido
        assertThat(gmailLocal(Clock.systemUTC()).enviar("pessoa@exemplo.com", "x", "<p>x</p>")).isFalse();
    }

    @Test
    void googleForaDoArViraFalse() {
        TransporteGmailApi t = gmailLocal(Clock.systemUTC());
        servidor.stop(0);
        assertThat(t.enviar("pessoa@exemplo.com", "x", "<p>x</p>")).isFalse();
    }

    @Test
    void lerNomeEEmailDoRemetente() {
        assertThat(EmailServico.nomeDoRemetente("RuralManager <x@y.com>")).isEqualTo("RuralManager");
        assertThat(EmailServico.nomeDoRemetente("x@y.com")).isEqualTo("RuralManager");
        assertThat(EmailServico.emailDoRemetente("RuralManager <Conta@Gmail.com>")).isEqualTo("conta@gmail.com");
        assertThat(EmailServico.emailDoRemetente("RuralManager")).isNull();
    }
}
