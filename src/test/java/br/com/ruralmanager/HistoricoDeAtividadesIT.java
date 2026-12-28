package br.com.ruralmanager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.ruralmanager.auth.AuthDtos.LoginRequest;
import br.com.ruralmanager.auth.AuthDtos.TrocarSenhaRequest;
import br.com.ruralmanager.producao.ProducaoDtos.SafraRequest;
import br.com.ruralmanager.producao.ProducaoDtos.SafraResponse;
import br.com.ruralmanager.usuario.UsuarioDtos.NovoOperador;
import br.com.ruralmanager.usuario.UsuarioDtos.UsuarioResponse;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Historico de atividades: o que fica registrado, o que nunca fica (senha, e-mail, codigo), quem ve o que,
 * e a trava do banco que nao deixa alterar nem apagar um registro antes de 365 dias.
 */
class HistoricoDeAtividadesIT extends IntegrationTestBase {

    private static final String SENHA = "senhaSegura123";

    @Autowired
    private JdbcTemplate jdbc;

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> atividade(String token) {
        return get("/api/conta/atividade", token, List.class).getBody();
    }

    private List<String> tipos(String token) {
        return atividade(token).stream().map(e -> (String) e.get("tipo")).toList();
    }

    @Test
    void registraEntradasTentativasErradasSenhaEquipeEExclusoes() {
        String sufixo = String.valueOf(System.nanoTime());
        String email = "hist." + sufixo + "@teste.com";
        Sessao titular = cadastrar("Titular", null, email, SENHA);
        post("/api/auth/login", null, new LoginRequest(email, "senhaErrada000"), Object.class);
        titular = login(email, SENHA);
        String emailOp = "hist-op." + sufixo + "@teste.com";
        Long opId = post("/api/usuarios/operadores", titular.token(), new NovoOperador("Operador", emailOp, SENHA),
                UsuarioResponse.class).getBody().id();
        put("/api/usuarios/" + opId + "/desativar", titular.token(), null, Object.class);
        int ano = LocalDate.now().getYear() - 1;
        Long safra = post("/api/safras", titular.token(), new SafraRequest(ano, ano, null), SafraResponse.class).getBody().id();
        delete("/api/safras/" + safra, titular.token());
        var troca = post("/api/auth/senha", titular.token(), new TrocarSenhaRequest(SENHA, "outraSenha456"),
                br.com.ruralmanager.auth.AuthDtos.AuthResponse.class).getBody();

        List<String> tipos = tipos(troca.token());
        assertThat(tipos).contains("CADASTRO", "EMAIL_CONFIRMADO", "LOGIN", "LOGIN_FALHOU", "OPERADOR_CRIADO",
                "OPERADOR_DESATIVADO", "SAFRA_EXCLUIDA", "SENHA_ALTERADA");
        // Do mais novo para o mais antigo, com texto para a tela.
        assertThat(tipos.get(0)).isEqualTo("SENHA_ALTERADA");
        Map<String, Object> falha = atividade(troca.token()).stream()
                .filter(e -> "LOGIN_FALHOU".equals(e.get("tipo"))).findFirst().orElseThrow();
        assertThat(falha.get("sucesso")).isEqualTo(false);
        assertThat((String) falha.get("descricao")).contains("senha errada");
        assertThat(falha.get("quem")).isEqualTo("Titular");
    }

    @Test
    void nuncaGuardaSenhaEmailNemCodigo() {
        String email = "sigilo." + System.nanoTime() + "@teste.com";
        Sessao s = cadastrar("Titular", null, email, SENHA);
        post("/api/auth/login", null, new LoginRequest(email, "senhaErrada000"), Object.class);
        post("/api/auth/senha", s.token(), new TrocarSenhaRequest(SENHA, "outraSenha456"), Object.class);
        List<String> linhas = jdbc.queryForList(
                "SELECT concat_ws('|', tipo, sucesso, usuario_id, produtor_id, alvo) FROM registro_auditoria WHERE produtor_id = ?",
                String.class, s.produtorId());
        assertThat(linhas).isNotEmpty();
        assertThat(String.join("\n", linhas)).doesNotContain(email, SENHA, "outraSenha456", "senhaErrada000", "@");
    }

    @Test
    void titularVeAEquipeEOperadorVeSoODele() {
        String sufixo = String.valueOf(System.nanoTime());
        Sessao titular = cadastrar("Titular", null, "hist-t." + sufixo + "@teste.com", SENHA);
        String emailOp = "hist-o." + sufixo + "@teste.com";
        post("/api/usuarios/operadores", titular.token(), new NovoOperador("Ana Operadora", emailOp, SENHA), Object.class);
        Sessao operador = login(emailOp, SENHA);
        post("/api/auth/sair-de-todos", operador.token(), null, Void.class);

        List<Map<String, Object>> doTitular = atividade(titular.token());
        assertThat(doTitular).anyMatch(e -> "Ana Operadora".equals(e.get("quem")) && "SAIU_DE_TODOS".equals(e.get("tipo")));

        Sessao operadorDeNovo = login(emailOp, SENHA);
        List<Map<String, Object>> doOperador = atividade(operadorDeNovo.token());
        assertThat(doOperador).isNotEmpty().allMatch(e -> "Ana Operadora".equals(e.get("quem")));
        assertThat(doOperador).noneMatch(e -> "OPERADOR_CRIADO".equals(e.get("tipo")));

        // Outra conta nao ve nada desta.
        Sessao outra = cadastrar("Outra", null, "hist-x." + sufixo + "@teste.com", SENHA);
        assertThat(atividade(outra.token())).noneMatch(e -> "Ana Operadora".equals(e.get("quem")) || "Titular".equals(e.get("quem")));
    }

    @Test
    void oBancoNaoDeixaAlterarNemApagarAntesDeUmAno() {
        Sessao s = cadastrar("Titular", null, "trava." + System.nanoTime() + "@teste.com", SENHA);
        Long id = jdbc.queryForObject("SELECT max(id) FROM registro_auditoria WHERE produtor_id = ?", Long.class, s.produtorId());
        assertThatThrownBy(() -> jdbc.update("UPDATE registro_auditoria SET tipo = 'LOGIN' WHERE id = ?", id))
                .hasMessageContaining("nao pode ser alterado");
        assertThatThrownBy(() -> jdbc.update("DELETE FROM registro_auditoria WHERE id = ?", id))
                .hasMessageContaining("365 dias");
        assertThatThrownBy(() -> jdbc.execute("TRUNCATE registro_auditoria"))
                .hasMessageContaining("esvaziado");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM registro_auditoria WHERE id = ?", Integer.class, id)).isEqualTo(1);
    }

    @Test
    void historicoVaiNoBaixarMeusDados() {
        Sessao s = cadastrar("Titular", null, "export-hist." + System.nanoTime() + "@teste.com", SENHA);
        @SuppressWarnings("unchecked")
        Map<String, Object> dados = get("/api/conta/dados", s.token(), Map.class).getBody();
        assertThat((List<?>) dados.get("historicoDeAtividades")).isNotEmpty();
        assertThat(tipos(s.token())).contains("DADOS_EXPORTADOS");
    }

    @Test
    void semLoginNaoVeHistorico() {
        assertThat(get("/api/conta/atividade", null, Object.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
