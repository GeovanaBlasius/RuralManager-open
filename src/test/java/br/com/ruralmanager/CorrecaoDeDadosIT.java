package br.com.ruralmanager;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.ruralmanager.conta.PerfilDtos.ConfirmarEmailRequest;
import br.com.ruralmanager.conta.PerfilDtos.CpfRequest;
import br.com.ruralmanager.conta.PerfilDtos.DadosRequest;
import br.com.ruralmanager.conta.PerfilDtos.EmailRequest;
import br.com.ruralmanager.conta.PerfilDtos.EmailResponse;
import br.com.ruralmanager.conta.PerfilDtos.PerfilResponse;
import br.com.ruralmanager.usuario.UsuarioDtos.NovoOperador;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/** Correcao de dados pessoais (LGPD, art. 18, III): o que cada perfil corrige e o que pede a senha. */
class CorrecaoDeDadosIT extends IntegrationTestBase {

    private static final String SENHA = "senhaSegura123";

    @Test
    void titularCorrigeNomeTelefoneEEndereco() {
        Sessao s = cadastrar("Nome Errado", null, "corrige." + System.nanoTime() + "@teste.com", SENHA);
        var resp = put("/api/conta/perfil", s.token(), new DadosRequest("Nome Certo", "47999990000", "Linha Fictícia, 100"),
                PerfilResponse.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        PerfilResponse p = get("/api/conta/perfil", s.token(), PerfilResponse.class).getBody();
        assertThat(p.nome()).isEqualTo("Nome Certo");
        assertThat(p.telefone()).isEqualTo("47999990000");
        assertThat(p.endereco()).isEqualTo("Linha Fictícia, 100");
        // O nome do produtor acompanha (aparece no cabeçalho e nos relatorios).
        @SuppressWarnings("unchecked")
        var eu = get("/api/auth/eu", s.token(), java.util.Map.class).getBody();
        assertThat(eu.get("nome")).isEqualTo("Nome Certo");
        assertThat(eu.get("produtorNome")).isEqualTo("Nome Certo");
    }

    @Test
    void cpfPedeSenhaEValidaDigitoEUnicidade() {
        Sessao a = cadastrar("Titular A", null, "cpf-a." + System.nanoTime() + "@teste.com", SENHA);
        Sessao b = cadastrar("Titular B", null, "cpf-b." + System.nanoTime() + "@teste.com", SENHA);
        String cpfDeB = get("/api/conta/perfil", b.token(), PerfilResponse.class).getBody().cpf();
        String novo = novoCpf();

        assertThat(put("/api/conta/perfil/cpf", a.token(), new CpfRequest(novo, "senhaErrada000"), Object.class)
                .getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(put("/api/conta/perfil/cpf", a.token(), new CpfRequest("11111111112", SENHA), Object.class)
                .getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(put("/api/conta/perfil/cpf", a.token(), new CpfRequest(cpfDeB, SENHA), Object.class)
                .getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        var ok = put("/api/conta/perfil/cpf", a.token(), new CpfRequest(novo, SENHA), PerfilResponse.class);
        assertThat(ok.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(ok.getBody().cpf()).isEqualTo(novo);
    }

    @Test
    void emailNovoSoValeDepoisDoCodigo() {
        String antigo = "antigo." + System.nanoTime() + "@teste.com";
        String novo = "novo." + System.nanoTime() + "@teste.com";
        Sessao s = cadastrar("Titular", null, antigo, SENHA);

        assertThat(put("/api/conta/perfil/email", s.token(), new EmailRequest(novo, "senhaErrada000"), Object.class)
                .getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        EmailResponse pedido = put("/api/conta/perfil/email", s.token(), new EmailRequest(novo, SENHA), EmailResponse.class).getBody();
        assertThat(pedido.pendente()).isTrue();
        assertThat(pedido.perfil().email()).isEqualTo(antigo);
        assertThat(pedido.perfil().emailPendente()).isEqualTo(novo);

        assertThat(post("/api/conta/perfil/email/confirmar", s.token(), new ConfirmarEmailRequest("000000"), Object.class)
                .getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        var confirmado = post("/api/conta/perfil/email/confirmar", s.token(),
                new ConfirmarEmailRequest(codigoEnviadoPara(novo)), PerfilResponse.class);
        assertThat(confirmado.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(confirmado.getBody().email()).isEqualTo(novo);
        assertThat(confirmado.getBody().emailPendente()).isNull();
        // Entra com o novo; o antigo nao e mais da conta.
        assertThat(login(novo, SENHA).token()).isNotBlank();
    }

    @Test
    void emailJaUsadoEmOutraContaERecusado() {
        String outro = "ocupado." + System.nanoTime() + "@teste.com";
        cadastrar("Outro", null, outro, SENHA);
        Sessao s = cadastrar("Titular", null, "livre." + System.nanoTime() + "@teste.com", SENHA);
        assertThat(put("/api/conta/perfil/email", s.token(), new EmailRequest(outro, SENHA), Object.class)
                .getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    @Test
    void operadorCorrigeSoONomeDeleENaoMexeNosDadosDoTitular() {
        String sufixo = String.valueOf(System.nanoTime());
        Sessao titular = cadastrar("Titular", null, "t-op." + sufixo + "@teste.com", SENHA);
        put("/api/conta/perfil", titular.token(), new DadosRequest("Titular", "47999990000", "Linha Fictícia, 1"), Object.class);
        String emailOp = "op-dados." + sufixo + "@teste.com";
        post("/api/usuarios/operadores", titular.token(), new NovoOperador("Operadr", emailOp, SENHA), Object.class);
        Sessao operador = login(emailOp, SENHA);

        PerfilResponse doOperador = get("/api/conta/perfil", operador.token(), PerfilResponse.class).getBody();
        assertThat(doOperador.cpf()).isNull();
        assertThat(doOperador.telefone()).isNull();

        put("/api/conta/perfil", operador.token(), new DadosRequest("Operador", "00000000000", "Outro lugar"), Object.class);
        assertThat(get("/api/conta/perfil", operador.token(), PerfilResponse.class).getBody().nome()).isEqualTo("Operador");
        PerfilResponse doTitular = get("/api/conta/perfil", titular.token(), PerfilResponse.class).getBody();
        assertThat(doTitular.nome()).isEqualTo("Titular");
        assertThat(doTitular.telefone()).isEqualTo("47999990000");
        assertThat(doTitular.endereco()).isEqualTo("Linha Fictícia, 1");

        assertThat(put("/api/conta/perfil/cpf", operador.token(), new CpfRequest(novoCpf(), SENHA), Object.class)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
