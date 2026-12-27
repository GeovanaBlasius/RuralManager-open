package br.com.ruralmanager.email;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Sem rede: o "Brevo" e um servidor HTTP local com a mesma rota e o mesmo cabecalho de chave. */
class EmailServicoTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    private HttpServer servidor;
    private final AtomicReference<JsonNode> recebido = new AtomicReference<>();
    private final AtomicReference<String> chaveRecebida = new AtomicReference<>();
    private final AtomicInteger statusResposta = new AtomicInteger(201);

    @BeforeEach
    void subirBrevoFalso() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/v3/smtp/email", troca -> {
            chaveRecebida.set(troca.getRequestHeaders().getFirst("api-key"));
            recebido.set(JSON.readTree(troca.getRequestBody()));
            byte[] corpo = (statusResposta.get() == 201 ? "{\"messageId\":\"<1@relay>\"}"
                    : "{\"code\":\"unauthorized\",\"message\":\"sender not valid\"}").getBytes(StandardCharsets.UTF_8);
            troca.getResponseHeaders().add("Content-Type", "application/json");
            troca.sendResponseHeaders(statusResposta.get(), corpo.length);
            troca.getResponseBody().write(corpo);
            troca.close();
        });
        servidor.start();
    }

    @AfterEach
    void derrubar() {
        servidor.stop(0);
    }

    private TransporteBrevo brevoLocal() {
        return new TransporteBrevo("xkeysib-teste", "RuralManager", "voce@gmail.com",
                "http://127.0.0.1:" + servidor.getAddress().getPort());
    }

    private static PropriedadesEmail props(String provedor, String resend, String brevo, String remetente) {
        return new PropriedadesEmail(provedor, resend, brevo, remetente, true);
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
        assertThat(s.provedor()).isEqualTo("Resend");
    }

    @Test
    void comOsDoisOAutoPrefereOBrevo() {
        EmailServico s = new EmailServico(props("", "re_123", "xkeysib-1", "RuralManager <voce@gmail.com>"));
        assertThat(s.provedor()).isEqualTo("Brevo");
    }

    @Test
    void provedorExplicitoGanhaDoAuto() {
        EmailServico s = new EmailServico(props("RESEND", "re_123", "xkeysib-1", "RuralManager <voce@gmail.com>"));
        assertThat(s.provedor()).isEqualTo("Resend");
    }

    @Test
    void provedorPedidoSemConfiguracaoFicaIndisponivel() {
        assertThat(new EmailServico(props("brevo", "re_123", "", "voce@gmail.com")).disponivel()).isFalse();
        assertThat(new EmailServico(props("outro", "re_123", "", "")).disponivel()).isFalse();
    }

    @Test
    void brevoSemRemetenteProprioNaoEUsado() {
        // O remetente de teste do Resend nao serve no Brevo: o auto cai para o Resend.
        EmailServico s = new EmailServico(props("", "re_123", "xkeysib-1", "RuralManager <onboarding@resend.dev>"));
        assertThat(s.provedor()).isEqualTo("Resend");
        assertThat(new EmailServico(props("", "", "xkeysib-1", "")).disponivel()).isFalse();
        assertThat(new EmailServico(props("", "", "xkeysib-1", "RuralManager")).disponivel()).isFalse();
    }

    @Test
    void enviaPeloBrevoComChaveRemetenteEDestinatario() {
        boolean ok = brevoLocal().enviar("pessoa@exemplo.com", "Confirme seu e-mail", "<p>123456</p>");

        assertThat(ok).isTrue();
        assertThat(chaveRecebida.get()).isEqualTo("xkeysib-teste");
        JsonNode corpo = recebido.get();
        assertThat(corpo.path("sender").path("name").asText()).isEqualTo("RuralManager");
        assertThat(corpo.path("sender").path("email").asText()).isEqualTo("voce@gmail.com");
        assertThat(corpo.path("to").get(0).path("email").asText()).isEqualTo("pessoa@exemplo.com");
        assertThat(corpo.path("subject").asText()).isEqualTo("Confirme seu e-mail");
        assertThat(corpo.path("htmlContent").asText()).isEqualTo("<p>123456</p>");
    }

    @Test
    void recusaDoBrevoViraFalse() {
        statusResposta.set(401);
        assertThat(brevoLocal().enviar("pessoa@exemplo.com", "x", "<p>x</p>")).isFalse();
    }

    @Test
    void brevoForaDoArViraFalse() {
        TransporteBrevo t = brevoLocal();
        servidor.stop(0);
        assertThat(t.enviar("pessoa@exemplo.com", "x", "<p>x</p>")).isFalse();
    }

    @Test
    void lerNomeEEmailDoRemetente() {
        assertThat(EmailServico.nomeDoRemetente("RuralManager <x@y.com>")).isEqualTo("RuralManager");
        assertThat(EmailServico.nomeDoRemetente("\"Fazenda Boa\" <x@y.com>")).isEqualTo("Fazenda Boa");
        assertThat(EmailServico.nomeDoRemetente("x@y.com")).isEqualTo("RuralManager");
        assertThat(EmailServico.emailDoRemetente("RuralManager <Voce@Gmail.com>")).isEqualTo("voce@gmail.com");
        assertThat(EmailServico.emailDoRemetente("voce@gmail.com")).isEqualTo("voce@gmail.com");
        assertThat(EmailServico.emailDoRemetente("RuralManager")).isNull();
    }
}
