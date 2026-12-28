package br.com.ruralmanager;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.ruralmanager.suporte.ChamadoDtos.ChamadoRequest;
import br.com.ruralmanager.suporte.ChamadoDtos.ChamadoResponse;
import br.com.ruralmanager.usuario.PerfilUsuario;
import br.com.ruralmanager.usuario.Usuario;
import br.com.ruralmanager.usuario.UsuarioRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Perfil SUPORTE (so os chamados) e chamados virando issue sem dados pessoais. O GitHub e um
 * servidor HTTP local que guarda o que recebeu.
 */
class SuporteIT extends IntegrationTestBase {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final List<JsonNode> ISSUES = new CopyOnWriteArrayList<>();
    private static final List<String> TOKENS = new CopyOnWriteArrayList<>();
    private static final HttpServer GITHUB = iniciarGithubFalso();

    private static HttpServer iniciarGithubFalso() {
        try {
            HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            s.createContext("/repos/dona/projeto/issues", troca -> {
                TOKENS.add(troca.getRequestHeaders().getFirst("Authorization"));
                ISSUES.add(JSON.readTree(troca.getRequestBody()));
                int numero = 100 + ISSUES.size();
                byte[] corpo = ("{\"number\":" + numero + ",\"html_url\":\"https://github.com/dona/projeto/issues/"
                        + numero + "\"}").getBytes(StandardCharsets.UTF_8);
                troca.getResponseHeaders().add("Content-Type", "application/json");
                troca.sendResponseHeaders(201, corpo.length);
                troca.getResponseBody().write(corpo);
                troca.close();
            });
            s.start();
            return s;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void github(DynamicPropertyRegistry registro) {
        registro.add("rm.github.token", () -> "token-de-teste");
        registro.add("rm.github.repositorio", () -> "dona/projeto");
        registro.add("rm.github.api-url", () -> "http://127.0.0.1:" + GITHUB.getAddress().getPort());
    }

    @AfterAll
    static void derrubar() {
        GITHUB.stop(0);
    }

    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private PasswordEncoder encoder;

    private Sessao suporte;
    private Sessao admin;
    private Sessao produtor;
    private String emailProdutor;

    @BeforeEach
    void montar() {
        ISSUES.clear();
        TOKENS.clear();
        String sufixo = String.valueOf(System.nanoTime());
        String emailSuporte = "suporte." + sufixo + "@teste.com";
        usuarios.save(new Usuario("Suporte", emailSuporte, encoder.encode("suporteSenhaForte1"), PerfilUsuario.SUPORTE, null));
        suporte = login(emailSuporte, "suporteSenhaForte1");
        String emailAdmin = "admin.sup." + sufixo + "@teste.com";
        usuarios.save(new Usuario("Admin", emailAdmin, encoder.encode("adminSenhaForte1"), PerfilUsuario.ADMIN, null));
        admin = login(emailAdmin, "adminSenhaForte1");
        emailProdutor = "maria.souza." + sufixo + "@teste.com";
        produtor = cadastrar("Maria Souza", null, emailProdutor, "senhaSegura123");
    }

    @Test
    void chamadoComumViraIssueSemDadosPessoais() {
        var criado = post("/api/suporte", produtor.token(), new ChamadoRequest("Venda não salva",
                "Oi, sou a Maria Souza. Ao salvar a venda dá erro. Meu zap é (47) 99123-4567 e o e-mail "
                        + emailProdutor + "."), ChamadoResponse.class);
        assertThat(criado.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        assertThat(ISSUES).hasSize(1);
        assertThat(TOKENS).containsExactly("Bearer token-de-teste");
        JsonNode issue = ISSUES.get(0);
        String tudo = issue.toString();
        assertThat(issue.path("title").asText()).isEqualTo("[Suporte] Venda não salva");
        assertThat(tudo).contains("Ao salvar a venda dá erro.");
        assertThat(tudo).doesNotContain("Maria", "Souza", "99123", emailProdutor);
        assertThat(issue.path("labels").get(0).asText()).isEqualTo("suporte");

        ChamadoResponse doUsuario = meus(produtor).get(0);
        assertThat(doUsuario.sensivel()).isFalse();
        assertThat(doUsuario.issueUrl()).startsWith("https://github.com/dona/projeto/issues/");
    }

    @Test
    void chamadoDeSegurancaNuncaVaiParaOGithub() {
        post("/api/suporte", produtor.token(), new ChamadoRequest("Conta invadida",
                "Acho que alguém descobriu minha senha."), ChamadoResponse.class);

        assertThat(ISSUES).isEmpty();
        ChamadoResponse c = meus(produtor).get(0);
        assertThat(c.sensivel()).isTrue();
        assertThat(c.issueUrl()).isNull();
    }

    @Test
    void suporteAtendeChamadosESoIsso() {
        var criado = post("/api/suporte", produtor.token(), new ChamadoRequest("Dúvida", "Como lanço uma saída?"),
                ChamadoResponse.class).getBody();

        assertThat(get("/api/suporte/todos", suporte.token(), Object.class).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(put("/api/suporte/" + criado.id() + "/resolver", suporte.token(), null, ChamadoResponse.class)
                .getBody().status().name()).isEqualTo("RESOLVIDO");

        assertThat(get("/api/safras", suporte.token(), Object.class).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(get("/api/usuarios", suporte.token(), Object.class).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(get("/api/conta/dados", suporte.token(), Object.class).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // O admin continua vendo o suporte; o produtor, nao.
        assertThat(get("/api/suporte/todos", admin.token(), Object.class).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(get("/api/suporte/todos", produtor.token(), Object.class).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    private List<ChamadoResponse> meus(Sessao s) {
        return rest.exchange("/api/suporte", HttpMethod.GET, new HttpEntity<>(authHeaders(s.token())),
                new ParameterizedTypeReference<List<ChamadoResponse>>() { }).getBody();
    }
}
