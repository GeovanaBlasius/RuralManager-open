package br.com.ruralmanager;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.ruralmanager.auth.AuthDtos.AuthResponse;
import br.com.ruralmanager.auth.AuthDtos.EsqueciSenhaRequest;
import br.com.ruralmanager.auth.AuthDtos.LoginRequest;
import br.com.ruralmanager.auth.AuthDtos.RedefinirSenhaRequest;
import br.com.ruralmanager.auth.AuthDtos.TrocarSenhaRequest;
import br.com.ruralmanager.usuario.UsuarioDtos.NovoOperador;
import br.com.ruralmanager.usuario.UsuarioDtos.UsuarioResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/**
 * Sessoes que acabam de verdade: o token deixa de valer na hora quando a pessoa troca ou redefine a
 * senha, sai de todos os aparelhos ou e desativada pelo titular, em vez de valer ate expirar.
 */
class SessoesIT extends IntegrationTestBase {

    private static final String SENHA = "senhaSegura123";

    private int status(String token) {
        return get("/api/safras", token, Object.class).getStatusCode().value();
    }

    private Sessao novaConta(String prefixo) {
        return cadastrar("Titular", null, prefixo + "." + System.nanoTime() + "@teste.com", SENHA);
    }

    @Test
    void trocarSenhaDerrubaOsOutrosAparelhosEMantemQuemTrocou() {
        String email = "troca." + System.nanoTime() + "@teste.com";
        cadastrar("Titular", null, email, SENHA);
        Sessao celular = login(email, SENHA);
        Sessao notebook = login(email, SENHA);

        var resp = post("/api/auth/senha", notebook.token(), new TrocarSenhaRequest(SENHA, "outraSenha456"), AuthResponse.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        String tokenNovo = resp.getBody().token();

        assertThat(status(celular.token())).isEqualTo(401);
        assertThat(status(notebook.token())).isEqualTo(401);
        assertThat(status(tokenNovo)).isEqualTo(200);
        // A senha antiga nao entra mais; a nova entra.
        assertThat(post("/api/auth/login", null, new LoginRequest(email, SENHA), Object.class).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(login(email, "outraSenha456").token()).isNotBlank();
    }

    @Test
    void trocarSenhaExigeASenhaAtualCertaEUmaSenhaNova() {
        Sessao s = novaConta("troca-errada");
        assertThat(post("/api/auth/senha", s.token(), new TrocarSenhaRequest("senhaErrada999", "outraSenha456"), Object.class)
                .getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(post("/api/auth/senha", s.token(), new TrocarSenhaRequest(SENHA, SENHA), Object.class)
                .getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(post("/api/auth/senha", s.token(), new TrocarSenhaRequest(SENHA, "curta"), Object.class)
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        // Nada disso derrubou a sessao.
        assertThat(status(s.token())).isEqualTo(200);
        assertThat(post("/api/auth/senha", null, new TrocarSenhaRequest(SENHA, "outraSenha456"), Object.class)
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void operadorTrocaAPropriaSenha() {
        Sessao titular = novaConta("titular-op");
        String emailOp = "op-troca." + System.nanoTime() + "@teste.com";
        post("/api/usuarios/operadores", titular.token(), new NovoOperador("Operador", emailOp, SENHA), Object.class);
        Sessao operador = login(emailOp, SENHA);

        var resp = post("/api/auth/senha", operador.token(), new TrocarSenhaRequest(SENHA, "senhaDoOperador1"), AuthResponse.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(status(resp.getBody().token())).isEqualTo(200);
        assertThat(login(emailOp, "senhaDoOperador1").token()).isNotBlank();
        // O titular nao foi afetado.
        assertThat(status(titular.token())).isEqualTo(200);
    }

    @Test
    void sairDeTodosDerrubaTodosOsAparelhosInclusiveEste() {
        String email = "sair." + System.nanoTime() + "@teste.com";
        cadastrar("Titular", null, email, SENHA);
        Sessao a = login(email, SENHA);
        Sessao b = login(email, SENHA);

        assertThat(post("/api/auth/sair-de-todos", a.token(), null, Void.class).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(status(a.token())).isEqualTo(401);
        assertThat(status(b.token())).isEqualTo(401);
        // Entrar de novo funciona normalmente.
        assertThat(status(login(email, SENHA).token())).isEqualTo(200);
    }

    @Test
    void redefinirSenhaPeloCodigoDerrubaTodosOsAparelhos() {
        String email = "redefine." + System.nanoTime() + "@teste.com";
        cadastrar("Titular", null, email, SENHA);
        Sessao aberta = login(email, SENHA);

        post("/api/auth/esqueci-senha", null, new EsqueciSenhaRequest(email), Void.class);
        String codigo = codigoEnviadoPara(email);
        assertThat(post("/api/auth/redefinir-senha", null, new RedefinirSenhaRequest(email, codigo, "senhaRedefinida9"), Void.class)
                .getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        assertThat(status(aberta.token())).isEqualTo(401);
        assertThat(status(login(email, "senhaRedefinida9").token())).isEqualTo(200);
    }

    @Test
    void operadorDesativadoPerdeOAcessoNaHoraEReativadoPrecisaEntrarDeNovo() {
        Sessao titular = novaConta("titular-desativa");
        String emailOp = "op-desativa." + System.nanoTime() + "@teste.com";
        Long opId = post("/api/usuarios/operadores", titular.token(), new NovoOperador("Operador", emailOp, SENHA),
                UsuarioResponse.class).getBody().id();
        Sessao operador = login(emailOp, SENHA);
        assertThat(status(operador.token())).isEqualTo(200);

        assertThat(put("/api/usuarios/" + opId + "/desativar", titular.token(), null, Object.class).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(status(operador.token())).isEqualTo(401);

        // Reativar nao ressuscita o token antigo: o operador entra de novo.
        put("/api/usuarios/" + opId + "/ativar", titular.token(), null, Object.class);
        assertThat(status(operador.token())).isEqualTo(401);
        assertThat(status(login(emailOp, SENHA).token())).isEqualTo(200);
    }

    @Test
    void sessaoDeUmaContaNaoAfetaOutra() {
        Sessao a = novaConta("conta-a");
        Sessao b = novaConta("conta-b");
        post("/api/auth/sair-de-todos", a.token(), null, Void.class);
        assertThat(status(a.token())).isEqualTo(401);
        assertThat(status(b.token())).isEqualTo(200);
    }
}
