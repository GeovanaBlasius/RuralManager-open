package br.com.ruralmanager;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.ruralmanager.producao.ProducaoDtos.GastoRequest;
import br.com.ruralmanager.producao.ProducaoDtos.GastoResponse;
import br.com.ruralmanager.producao.ProducaoDtos.SafraRequest;
import br.com.ruralmanager.producao.ProducaoDtos.SafraResponse;
import br.com.ruralmanager.propriedade.PropriedadeDtos.AcessoDaEquipe;
import br.com.ruralmanager.propriedade.PropriedadeDtos.AlterarAcesso;
import br.com.ruralmanager.propriedade.PropriedadeDtos.PropriedadeRequest;
import br.com.ruralmanager.propriedade.PropriedadeDtos.PropriedadeResponse;
import br.com.ruralmanager.usuario.UsuarioDtos.NovoOperador;
import br.com.ruralmanager.usuario.UsuarioDtos.UsuarioResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Operadores por propriedade: o titular escolhe em quais propriedades cada pessoa da equipe entra e o que ela
 * pode fazer em cada uma (lancar, corrigir ou apagar, ver valores). O servidor confere em toda requisicao.
 */
class OperadoresPorPropriedadeIT extends IntegrationTestBase {

    private static final String SENHA = "senhaSegura123";

    @Autowired
    private JdbcTemplate jdbc;

    private Sessao titular;
    private Sessao operador;
    private Long operadorId;
    private Long propA;
    private Long propB;
    private Long categoria;
    private final int ano = LocalDate.now().getYear() - 1;

    private HttpHeaders cab(String token, Long propriedade) {
        HttpHeaders h = authHeaders(token);
        h.set("X-Propriedade-Id", String.valueOf(propriedade));
        return h;
    }

    private <T> ResponseEntity<T> em(HttpMethod metodo, Long prop, String token, String caminho, Object corpo, Class<T> tipo) {
        return rest.exchange(caminho, metodo, new HttpEntity<>(corpo, cab(token, prop)), tipo);
    }

    private ResponseEntity<AcessoDaEquipe> liberar(Long prop, boolean ativo, boolean lancar, boolean editar, boolean valores) {
        return put("/api/usuarios/" + operadorId + "/acessos/" + prop, titular.token(),
                new AlterarAcesso(ativo, lancar, editar, valores), AcessoDaEquipe.class);
    }

    private GastoRequest gasto(Long safra) {
        return new GastoRequest(safra, null, null, categoria, null, new BigDecimal("12"), LocalDate.of(ano, 4, 1));
    }

    @BeforeEach
    void montar() {
        String sufixo = String.valueOf(System.nanoTime());
        titular = cadastrar("Titular", null, "opprop." + sufixo + "@teste.com", SENHA);
        propA = get("/api/propriedades", titular.token(), PropriedadeResponse[].class).getBody()[0].id();
        propB = post("/api/propriedades", titular.token(),
                new PropriedadeRequest("Sítio do Morro", null, null, null, null, null), PropriedadeResponse.class).getBody().id();
        String emailOp = "opprop-op." + sufixo + "@teste.com";
        operadorId = post("/api/usuarios/operadores", titular.token(), new NovoOperador("Operador", emailOp, SENHA),
                UsuarioResponse.class).getBody().id();
        operador = login(emailOp, SENHA);
        categoria = criarCatalogoSimples("/api/categorias-gasto", titular.token(), "Adubo-" + sufixo);
    }

    @Test
    void titularVeEmQuaisPropriedadesOOperadorEntraELiberaOutra() {
        List<AcessoDaEquipe> antes = List.of(get("/api/usuarios/" + operadorId + "/acessos", titular.token(), AcessoDaEquipe[].class).getBody());
        assertThat(antes).extracting(AcessoDaEquipe::propriedadeId).containsExactlyInAnyOrder(propA, propB);
        assertThat(antes).filteredOn(a -> a.propriedadeId().equals(propA)).allMatch(AcessoDaEquipe::ativo);
        assertThat(antes).filteredOn(a -> a.propriedadeId().equals(propB)).noneMatch(AcessoDaEquipe::ativo);

        assertThat(liberar(propB, true, true, false, false).getBody().ativo()).isTrue();
        PropriedadeResponse[] doOperador = get("/api/propriedades", operador.token(), PropriedadeResponse[].class).getBody();
        assertThat(doOperador).extracting(PropriedadeResponse::id).containsExactlyInAnyOrder(propA, propB);
        PropriedadeResponse b = List.of(doOperador).stream().filter(p -> p.id().equals(propB)).findFirst().orElseThrow();
        assertThat(b.papel()).isEqualTo("OPERADOR");
        assertThat(b.podeLancar()).isTrue();
        assertThat(b.podeEditar()).isFalse();
        assertThat(b.podeVerValores()).isFalse();
        // O titular pode tudo nas dele.
        assertThat(get("/api/propriedades", titular.token(), PropriedadeResponse[].class).getBody())
                .allMatch(p -> p.podeLancar() && p.podeEditar() && p.podeVerValores());
    }

    @Test
    void permissoesDeCadaPropriedadeValemNoServidor() {
        Long safraB = em(HttpMethod.POST, propB, titular.token(), "/api/safras", new SafraRequest(ano, ano, null), SafraResponse.class)
                .getBody().id();
        Long gastoDoTitular = em(HttpMethod.POST, propB, titular.token(), "/api/gastos", gasto(safraB), GastoResponse.class).getBody().id();
        liberar(propB, true, true, false, false);

        // Lanca, mas nao ve valores nem corrige.
        var lancado = em(HttpMethod.POST, propB, operador.token(), "/api/gastos", gasto(safraB), GastoResponse.class);
        assertThat(lancado.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        for (String caminho : List.of("/api/gastos", "/api/gastos/" + gastoDoTitular, "/api/vendas", "/api/relatorios/painel",
                "/api/relatorios/safras/" + safraB)) {
            assertThat(em(HttpMethod.GET, propB, operador.token(), caminho, null, Object.class).getStatusCode()).as(caminho)
                    .isEqualTo(HttpStatus.FORBIDDEN);
        }
        for (String caminho : List.of("/api/safras", "/api/colheitas", "/api/relatorios/estoque", "/api/relatorios/produtividade")) {
            assertThat(em(HttpMethod.GET, propB, operador.token(), caminho, null, Object.class).getStatusCode()).as(caminho)
                    .isEqualTo(HttpStatus.OK);
        }
        assertThat(em(HttpMethod.PUT, propB, operador.token(), "/api/gastos/" + gastoDoTitular, gasto(safraB), Object.class)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(em(HttpMethod.DELETE, propB, operador.token(), "/api/gastos/" + gastoDoTitular, null, Object.class)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // Na propriedade A, com tudo liberado, continua como antes.
        Long safraA = em(HttpMethod.POST, propA, operador.token(), "/api/safras", new SafraRequest(ano, ano, null), SafraResponse.class)
                .getBody().id();
        assertThat(em(HttpMethod.GET, propA, operador.token(), "/api/relatorios/painel", null, Object.class).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        Long gastoA = em(HttpMethod.POST, propA, operador.token(), "/api/gastos", gasto(safraA), GastoResponse.class).getBody().id();
        assertThat(em(HttpMethod.DELETE, propA, operador.token(), "/api/gastos/" + gastoA, null, Object.class).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);

        // Sem lancar: nem gasto, nem safra.
        liberar(propB, true, false, false, true);
        assertThat(em(HttpMethod.POST, propB, operador.token(), "/api/gastos", gasto(safraB), Object.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(em(HttpMethod.POST, propB, operador.token(), "/api/safras", new SafraRequest(ano - 1, ano - 1, null), Object.class)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(em(HttpMethod.GET, propB, operador.token(), "/api/gastos", null, Object.class).getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }

    @Test
    void tirarOAcessoValeNaHoraEGuardaNoHistorico() {
        liberar(propB, true, true, true, true);
        jdbc.update("UPDATE usuario SET propriedade_padrao_id = ? WHERE id = ?", propB, operadorId);
        liberar(propB, true, true, false, true);
        liberar(propB, false, true, false, true);

        @SuppressWarnings("unchecked")
        Map<String, Object> corpo = em(HttpMethod.GET, propB, operador.token(), "/api/safras", null, Map.class).getBody();
        assertThat(corpo).containsEntry("codigo", "PROPRIEDADE_SEM_ACESSO");
        // A padrao dele volta para uma que ele ainda pode usar.
        assertThat(jdbc.queryForObject("SELECT propriedade_padrao_id FROM usuario WHERE id = ?", Long.class, operadorId))
                .isEqualTo(propA);
        assertThat(get("/api/safras", operador.token(), Object.class).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(jdbc.queryForObject("SELECT ativo FROM acesso_propriedade WHERE usuario_id = ? AND propriedade_id = ?",
                Boolean.class, operadorId, propB)).isFalse(); // fica guardado, desligado

        assertThat(jdbc.queryForList("""
                SELECT tipo FROM registro_auditoria WHERE produtor_id = ? AND propriedade_id = ? AND alvo = ? ORDER BY id
                """, String.class, titular.produtorId(), propB, "usuario:" + operadorId))
                .containsExactly("ACESSO_CONCEDIDO", "ACESSO_ALTERADO", "ACESSO_REVOGADO");

        // Sem nenhuma propriedade: o servidor diz que nao ha acesso.
        liberar(propA, false, true, true, true);
        assertThat(get("/api/safras", operador.token(), Object.class).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(get("/api/propriedades", operador.token(), PropriedadeResponse[].class).getBody()).isEmpty();
    }

    @Test
    void soOTitularMexeESoNaPropriaConta() {
        // O operador nao libera nada para si.
        assertThat(put("/api/usuarios/" + operadorId + "/acessos/" + propB, operador.token(),
                new AlterarAcesso(true, true, true, true), Object.class).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(get("/api/usuarios/" + operadorId + "/acessos", operador.token(), Object.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        // O titular nao mexe no proprio acesso.
        assertThat(put("/api/usuarios/" + titular.usuarioId() + "/acessos/" + propB, titular.token(),
                new AlterarAcesso(false, true, true, true), Object.class).getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);

        // Outra conta: nem o operador dela, nem a propriedade dela.
        String sufixo = String.valueOf(System.nanoTime());
        Sessao outro = cadastrar("Outro", null, "opprop-x." + sufixo + "@teste.com", SENHA);
        Long propDoOutro = get("/api/propriedades", outro.token(), PropriedadeResponse[].class).getBody()[0].id();
        Long opDoOutro = post("/api/usuarios/operadores", outro.token(),
                new NovoOperador("Op do outro", "opprop-xo." + sufixo + "@teste.com", SENHA), UsuarioResponse.class).getBody().id();
        assertThat(put("/api/usuarios/" + opDoOutro + "/acessos/" + propA, titular.token(),
                new AlterarAcesso(true, true, true, true), Object.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(get("/api/usuarios/" + opDoOutro + "/acessos", titular.token(), Object.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(put("/api/usuarios/" + operadorId + "/acessos/" + propDoOutro, titular.token(),
                new AlterarAcesso(true, true, true, true), Object.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM acesso_propriedade WHERE usuario_id = ? AND propriedade_id = ?",
                Long.class, operadorId, propDoOutro)).isZero();
    }
}
