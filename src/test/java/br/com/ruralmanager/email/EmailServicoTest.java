package br.com.ruralmanager.email;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Sem rede: o "Apps Script" e um servidor HTTP local que imita o 302 do Google. */
class EmailServicoTest {

    private static final String SEGREDO = "segredo-de-teste-com-mais-de-24-caracteres";
    private static final ObjectMapper JSON = new ObjectMapper();

    private HttpServer servidor;
    private final AtomicReference<JsonNode> recebido = new AtomicReference<>();
    private final AtomicReference<String> respostaDoScript = new AtomicReference<>("{\"ok\":true}");

    @BeforeEach
    void subirScriptFalso() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        // Como o Apps Script: o POST em /exec responde 302, e a resposta fica num GET em outro endereco.
        servidor.createContext("/macros/s/abc/exec", troca -> {
            recebido.set(JSON.readTree(troca.getRequestBody()));
            troca.getResponseHeaders().add("Location", "/resposta");
            troca.sendResponseHeaders(302, -1);
            troca.close();
        });
        servidor.createContext("/resposta", troca -> {
            byte[] corpo = ("GET".equals(troca.getRequestMethod()) ? respostaDoScript.get() : "metodo errado")
                    .getBytes(StandardCharsets.UTF_8);
            troca.getResponseHeaders().add("Content-Type", "application/json");
            troca.sendResponseHeaders(200, corpo.length);
            troca.getResponseBody().write(corpo);
            troca.close();
        });
        servidor.start();
    }

    @AfterEach
    void derrubar() {
        servidor.stop(0);
    }

    private String urlFalsa() {
        return "http://127.0.0.1:" + servidor.getAddress().getPort() + "/macros/s/abc/exec";
    }

    private static PropriedadesEmail props(String provedor, String resend, String url, String segredo) {
        return new PropriedadesEmail(provedor, resend, "RuralManager <onboarding@resend.dev>", url, segredo, true);
    }

    @Test
    void semNadaConfiguradoNaoHaEnvio() {
        EmailServico s = new EmailServico(props("", "", "", ""));
        assertThat(s.disponivel()).isFalse();
        assertThat(s.enviar("a@b.com", "x", "<p>x</p>")).isFalse();
    }

    @Test
    void soResendUsaResend() {
        EmailServico s = new EmailServico(props(null, "re_123", null, null));
        assertThat(s.disponivel()).isTrue();
        assertThat(s.provedor()).isEqualTo("Resend");
    }

    @Test
    void comOsDoisOAutoPrefereOGmail() {
        EmailServico s = new EmailServico(props("", "re_123", urlFalsa(), SEGREDO));
        assertThat(s.provedor()).isEqualTo("Gmail (Apps Script)");
    }

    @Test
    void provedorExplicitoGanhaDoAuto() {
        EmailServico s = new EmailServico(props("RESEND", "re_123", urlFalsa(), SEGREDO));
        assertThat(s.provedor()).isEqualTo("Resend");
    }

    @Test
    void provedorPedidoSemConfiguracaoFicaIndisponivel() {
        assertThat(new EmailServico(props("gmail", "re_123", "", "")).disponivel()).isFalse();
        assertThat(new EmailServico(props("outro", "re_123", "", "")).disponivel()).isFalse();
    }

    @Test
    void urlForaDoAppsScriptOuSegredoCurtoNaoUsamOGmail() {
        assertThat(new EmailServico(props("", "", "https://exemplo.com/macros/s/abc/exec", SEGREDO)).disponivel())
                .isFalse();
        assertThat(new EmailServico(props("", "", "http://script.google.com/macros/s/abc/exec", SEGREDO))
                .disponivel()).isFalse();
        assertThat(new EmailServico(props("", "", urlFalsa(), "curto")).disponivel()).isFalse();
        assertThat(TransporteGmailScript.urlValida("https://script.google.com/macros/s/AKfy/exec")).isTrue();
    }

    @Test
    void enviaPeloScriptSeguindoO302() {
        EmailServico s = new EmailServico(props("", "", urlFalsa(), SEGREDO));
        boolean ok = s.enviar("pessoa@exemplo.com", "Confirme seu e-mail", "<p>123456</p>");

        assertThat(ok).isTrue();
        JsonNode corpo = recebido.get();
        assertThat(corpo.path("segredo").asText()).isEqualTo(SEGREDO);
        assertThat(corpo.path("para").asText()).isEqualTo("pessoa@exemplo.com");
        assertThat(corpo.path("assunto").asText()).isEqualTo("Confirme seu e-mail");
        assertThat(corpo.path("html").asText()).isEqualTo("<p>123456</p>");
        assertThat(corpo.path("nome").asText()).isEqualTo("RuralManager");
    }

    @Test
    void recusaDoScriptOuRespostaEstranhaViramFalse() {
        EmailServico s = new EmailServico(props("", "", urlFalsa(), SEGREDO));
        respostaDoScript.set("{\"ok\":false,\"erro\":\"nao autorizado\"}");
        assertThat(s.enviar("pessoa@exemplo.com", "x", "<p>x</p>")).isFalse();
        respostaDoScript.set("<html>Fazer login</html>");
        assertThat(s.enviar("pessoa@exemplo.com", "x", "<p>x</p>")).isFalse();
    }

    @Test
    void scriptForaDoArViraFalse() {
        EmailServico s = new EmailServico(props("", "", urlFalsa(), SEGREDO));
        servidor.stop(0);
        assertThat(s.enviar("pessoa@exemplo.com", "x", "<p>x</p>")).isFalse();
    }

    @Test
    void nomeDoRemetente() {
        assertThat(EmailServico.nomeDoRemetente("RuralManager <x@y.com>")).isEqualTo("RuralManager");
        assertThat(EmailServico.nomeDoRemetente("\"Fazenda Boa\" <x@y.com>")).isEqualTo("Fazenda Boa");
        assertThat(EmailServico.nomeDoRemetente("x@y.com")).isEqualTo("RuralManager");
    }
}
