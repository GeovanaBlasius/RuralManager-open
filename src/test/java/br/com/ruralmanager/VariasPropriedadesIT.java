package br.com.ruralmanager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.ruralmanager.comercial.ComercialDtos.ClienteRequest;
import br.com.ruralmanager.comercial.ComercialDtos.ClienteResponse;
import br.com.ruralmanager.comercial.ComercialDtos.FaturaRequest;
import br.com.ruralmanager.comercial.ComercialDtos.FaturaResponse;
import br.com.ruralmanager.comercial.ComercialDtos.ItemFaturaRequest;
import br.com.ruralmanager.producao.ProducaoDtos.ColheitaRequest;
import br.com.ruralmanager.producao.ProducaoDtos.ColheitaResponse;
import br.com.ruralmanager.producao.ProducaoDtos.CulturaRequest;
import br.com.ruralmanager.producao.ProducaoDtos.CulturaResponse;
import br.com.ruralmanager.producao.ProducaoDtos.GastoRequest;
import br.com.ruralmanager.producao.ProducaoDtos.GastoResponse;
import br.com.ruralmanager.producao.ProducaoDtos.SafraRequest;
import br.com.ruralmanager.producao.ProducaoDtos.SafraResponse;
import br.com.ruralmanager.producao.ProducaoDtos.SaidaRequest;
import br.com.ruralmanager.producao.ProducaoDtos.SaidaResponse;
import br.com.ruralmanager.propriedade.PropriedadeDtos.ExcluirRequest;
import br.com.ruralmanager.propriedade.PropriedadeDtos.PreviaExclusao;
import br.com.ruralmanager.propriedade.PropriedadeDtos.PropriedadeRequest;
import br.com.ruralmanager.propriedade.PropriedadeDtos.PropriedadeResponse;
import br.com.ruralmanager.usuario.UsuarioDtos.NovoOperador;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
 * Varias propriedades por conta: cada propriedade com os proprios registros, o servidor conferindo a
 * propriedade em toda requisicao, padrao, operadores so onde tem acesso, exclusao so do titular e o banco
 * recusando ligar registros de propriedades diferentes.
 */
class VariasPropriedadesIT extends IntegrationTestBase {

    private static final String SENHA = "senhaSegura123";

    @Autowired
    private JdbcTemplate jdbc;

    private Sessao titular;
    private Long propA;
    private Long propB;
    private Long produto;
    private Long unidade;
    private Long categoria;
    private Long destino;
    private final int ano = LocalDate.now().getYear() - 1;

    // ---------- chamadas com a propriedade no cabecalho ----------

    private HttpHeaders cab(String token, Long propriedade) {
        HttpHeaders h = authHeaders(token);
        if (propriedade != null) {
            h.set("X-Propriedade-Id", String.valueOf(propriedade));
        }
        return h;
    }

    private <T> ResponseEntity<T> getEm(Long prop, String token, String caminho, Class<T> tipo) {
        return rest.exchange(caminho, HttpMethod.GET, new HttpEntity<>(cab(token, prop)), tipo);
    }

    private <T> ResponseEntity<T> postEm(Long prop, String token, String caminho, Object corpo, Class<T> tipo) {
        return rest.exchange(caminho, HttpMethod.POST, new HttpEntity<>(corpo, cab(token, prop)), tipo);
    }

    private ResponseEntity<Void> deleteEm(Long prop, String token, String caminho) {
        return rest.exchange(caminho, HttpMethod.DELETE, new HttpEntity<>(cab(token, prop)), Void.class);
    }

    private Long minhaPrimeira(String token) {
        PropriedadeResponse[] lista = get("/api/propriedades", token, PropriedadeResponse[].class).getBody();
        assertThat(lista).hasSize(1);
        return lista[0].id();
    }

    private record Lancamentos(Long safra, Long cultura, Long colheita, Long gasto, Long saida, Long cliente, Long venda) {
    }

    /** Uma safra completa (cultura, colheita, gasto, saida, cliente e venda) na propriedade. */
    private Lancamentos lancarTudo(Long prop, String token, String cpfCliente) {
        Long safra = postEm(prop, token, "/api/safras", new SafraRequest(ano, ano, null), SafraResponse.class).getBody().id();
        Long cultura = postEm(prop, token, "/api/culturas",
                new CulturaRequest(safra, produto, "Crioula", new BigDecimal("2"), LocalDate.of(ano, 3, 1)),
                CulturaResponse.class).getBody().id();
        Long colheita = postEm(prop, token, "/api/colheitas",
                new ColheitaRequest(cultura, unidade, new BigDecimal("100"), LocalDate.of(ano, 6, 1)),
                ColheitaResponse.class).getBody().id();
        Long gasto = postEm(prop, token, "/api/gastos",
                new GastoRequest(safra, cultura, null, categoria, null, new BigDecimal("50"), LocalDate.of(ano, 4, 1)),
                GastoResponse.class).getBody().id();
        Long saida = postEm(prop, token, "/api/saidas",
                new SaidaRequest(colheita, destino, new BigDecimal("5"), LocalDate.of(ano, 6, 2), null),
                SaidaResponse.class).getBody().id();
        Long cliente = postEm(prop, token, "/api/clientes", new ClienteRequest("Atacadista", cpfCliente, null, null),
                ClienteResponse.class).getBody().id();
        Long venda = postEm(prop, token, "/api/vendas", new FaturaRequest(cliente, LocalDate.of(ano, 6, 3),
                List.of(new ItemFaturaRequest(colheita, new BigDecimal("10"), new BigDecimal("5")))), FaturaResponse.class)
                .getBody().id();
        return new Lancamentos(safra, cultura, colheita, gasto, saida, cliente, venda);
    }

    @BeforeEach
    void montar() {
        String sufixo = String.valueOf(System.nanoTime());
        titular = cadastrar("Titular", null, "props." + sufixo + "@teste.com", SENHA);
        propA = minhaPrimeira(titular.token());
        var criada = post("/api/propriedades", titular.token(),
                new PropriedadeRequest("Sítio do Morro", "Aurora", "sc", "Linha Fictícia", new BigDecimal("12.5"), null),
                PropriedadeResponse.class);
        assertThat(criada.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        propB = criada.getBody().id();
        assertThat(criada.getBody().uf()).isEqualTo("SC");
        produto = criarCatalogoSimples("/api/produtos", titular.token(), "Cebola-" + sufixo);
        unidade = criarUnidade(titular.token(), "20");
        categoria = criarCatalogoSimples("/api/categorias-gasto", titular.token(), "Adubo-" + sufixo);
        destino = criarCatalogoSimples("/api/destinos", titular.token(), "Consumo-" + sufixo);
    }

    @Test
    void cadastroNovoJaNasceComUmaPropriedadePadrao() {
        PropriedadeResponse[] lista = get("/api/propriedades", titular.token(), PropriedadeResponse[].class).getBody();
        assertThat(lista).hasSize(2);
        assertThat(lista).anyMatch(p -> p.id().equals(propA) && p.padrao() && "TITULAR".equals(p.papel())
                && "Minha propriedade".equals(p.nome()));
        assertThat(lista).anyMatch(p -> p.id().equals(propB) && !p.padrao());
    }

    @Test
    void cadaPropriedadeTemOsPropriosRegistros() {
        String cpf = novoCpf();
        Lancamentos a = lancarTudo(propA, titular.token(), cpf);
        // Mesmo periodo de safra e mesmo comprador na outra propriedade: registros independentes.
        Lancamentos b = lancarTudo(propB, titular.token(), cpf);
        assertThat(b.safra()).isNotEqualTo(a.safra());
        assertThat(b.cliente()).isNotEqualTo(a.cliente());

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> safrasA = getEm(propA, titular.token(), "/api/safras", List.class).getBody();
        assertThat(safrasA).extracting(s -> ((Number) s.get("id")).longValue()).containsExactly(a.safra());
        // Sem cabecalho vale a padrao (A).
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> semCabecalho = get("/api/safras", titular.token(), List.class).getBody();
        assertThat(semCabecalho).extracting(s -> ((Number) s.get("id")).longValue()).containsExactly(a.safra());

        @SuppressWarnings("unchecked")
        Map<String, Object> painelB = getEm(propB, titular.token(), "/api/relatorios/painel", Map.class).getBody();
        assertThat(((Number) painelB.get("totalSafras")).intValue()).isEqualTo(1);
    }

    @Test
    void registroDeUmaPropriedadeNaoApareceNemMudaNaOutra() {
        Lancamentos b = lancarTudo(propB, titular.token(), novoCpf());
        for (String caminho : List.of("/api/safras/" + b.safra(), "/api/culturas/" + b.cultura(),
                "/api/colheitas/" + b.colheita(), "/api/gastos/" + b.gasto(), "/api/saidas/" + b.saida(),
                "/api/clientes/" + b.cliente(), "/api/vendas/" + b.venda(), "/api/relatorios/safras/" + b.safra(),
                "/api/safras/" + b.safra() + "/exclusao")) {
            assertThat(getEm(propA, titular.token(), caminho, Object.class).getStatusCode()).as(caminho)
                    .isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(getEm(propB, titular.token(), caminho, Object.class).getStatusCode()).as(caminho)
                    .isEqualTo(HttpStatus.OK);
        }
        for (String caminho : List.of("/api/gastos/" + b.gasto(), "/api/saidas/" + b.saida(), "/api/vendas/" + b.venda(),
                "/api/safras/" + b.safra())) {
            assertThat(deleteEm(propA, titular.token(), caminho).getStatusCode()).as(caminho).isEqualTo(HttpStatus.NOT_FOUND);
        }
        assertThat(getEm(propB, titular.token(), "/api/safras/" + b.safra(), Object.class).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        // Lancar em A usando a safra de B: recusado, como se a safra nao existisse.
        assertThat(postEm(propA, titular.token(), "/api/gastos",
                new GastoRequest(b.safra(), null, null, categoria, null, new BigDecimal("1"), LocalDate.of(ano, 4, 1)),
                Object.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void propriedadeDeOutraContaOuIdInventadoDa404() {
        Sessao outro = cadastrar("Outro", null, "props-x." + System.nanoTime() + "@teste.com", SENHA);
        Long propDoOutro = minhaPrimeira(outro.token());
        assertThat(getEm(propDoOutro, titular.token(), "/api/safras", Object.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        HttpHeaders h = authHeaders(titular.token());
        h.set("X-Propriedade-Id", "abc");
        assertThat(rest.exchange("/api/safras", HttpMethod.GET, new HttpEntity<>(h), Object.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(get("/api/propriedades/" + propDoOutro + "/exclusao", titular.token(), Object.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        // O app reconhece o caso e volta para uma propriedade que a pessoa pode usar.
        @SuppressWarnings("unchecked")
        Map<String, Object> corpo = getEm(propDoOutro, titular.token(), "/api/safras", Map.class).getBody();
        assertThat(corpo).containsEntry("codigo", "PROPRIEDADE_SEM_ACESSO");
    }

    @Test
    void excluirAPadraoEscolheOutraPadrao() {
        put("/api/propriedades/" + propB + "/padrao", titular.token(), null, PropriedadeResponse.class);
        assertThat(post("/api/propriedades/" + propB + "/excluir", titular.token(), new ExcluirRequest(SENHA), Void.class)
                .getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        PropriedadeResponse[] lista = get("/api/propriedades", titular.token(), PropriedadeResponse[].class).getBody();
        assertThat(lista).hasSize(1);
        assertThat(lista[0].id()).isEqualTo(propA);
        assertThat(lista[0].padrao()).isTrue();
        assertThat(get("/api/safras", titular.token(), Object.class).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void padraoDecideQuandoOAppNaoDizQual() {
        Long safraB = postEm(propB, titular.token(), "/api/safras", new SafraRequest(ano, ano, null), SafraResponse.class)
                .getBody().id();
        assertThat(put("/api/propriedades/" + propB + "/padrao", titular.token(), null, PropriedadeResponse.class)
                .getBody().padrao()).isTrue();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> semCabecalho = get("/api/safras", titular.token(), List.class).getBody();
        assertThat(semCabecalho).extracting(s -> ((Number) s.get("id")).longValue()).containsExactly(safraB);

        // Varias propriedades e nenhuma padrao: o servidor pede para escolher, nao adivinha.
        jdbc.update("UPDATE usuario SET propriedade_padrao_id = NULL WHERE id = ?", titular.usuarioId());
        assertThat(get("/api/safras", titular.token(), Object.class).getStatusCode())
                .isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    @Test
    void operadorSoTrabalhaOndeTemAcesso() {
        String emailOp = "props-op." + System.nanoTime() + "@teste.com";
        // O operador ganha acesso a propriedade em que o titular esta (A, a padrao).
        post("/api/usuarios/operadores", titular.token(), new NovoOperador("Operador", emailOp, SENHA), Object.class);
        Sessao operador = login(emailOp, SENHA);

        PropriedadeResponse[] doOperador = get("/api/propriedades", operador.token(), PropriedadeResponse[].class).getBody();
        assertThat(doOperador).extracting(PropriedadeResponse::id).containsExactly(propA);
        assertThat(doOperador[0].papel()).isEqualTo("OPERADOR");
        assertThat(getEm(propB, operador.token(), "/api/safras", Object.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(postEm(propA, operador.token(), "/api/safras", new SafraRequest(ano, ano, null), Object.class)
                .getStatusCode()).isEqualTo(HttpStatus.CREATED);

        assertThat(post("/api/propriedades", operador.token(), new PropriedadeRequest("Outra", null, null, null, null, null),
                Object.class).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(get("/api/propriedades/" + propA + "/exclusao", operador.token(), Object.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(post("/api/propriedades/" + propB + "/excluir", operador.token(), new ExcluirRequest(SENHA), Object.class)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        // Acesso desligado: cai na hora, so naquela propriedade.
        jdbc.update("UPDATE acesso_propriedade SET ativo = FALSE, revogado_em = now() WHERE usuario_id = ? AND propriedade_id = ?",
                operador.usuarioId(), propA);
        assertThat(getEm(propA, operador.token(), "/api/safras", Object.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(get("/api/safras", operador.token(), Object.class).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(getEm(propA, titular.token(), "/api/safras", Object.class).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void excluirPropriedadeMostraAntesPedeSenhaENaoApagaAOutra() {
        Lancamentos a = lancarTudo(propA, titular.token(), novoCpf());
        lancarTudo(propB, titular.token(), novoCpf());

        PreviaExclusao previa = get("/api/propriedades/" + propB + "/exclusao", titular.token(), PreviaExclusao.class).getBody();
        assertThat(previa.nome()).isEqualTo("Sítio do Morro");
        assertThat(previa.safras()).isEqualTo(1);
        assertThat(previa.culturas()).isEqualTo(1);
        assertThat(previa.colheitas()).isEqualTo(1);
        assertThat(previa.gastos()).isEqualTo(1);
        assertThat(previa.saidas()).isEqualTo(1);
        assertThat(previa.clientes()).isEqualTo(1);
        assertThat(previa.vendas()).isEqualTo(1);

        assertThat(post("/api/propriedades/" + propB + "/excluir", titular.token(), new ExcluirRequest("senhaErrada000"),
                Object.class).getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(post("/api/propriedades/" + propB + "/excluir", titular.token(), new ExcluirRequest(SENHA), Void.class)
                .getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        assertThat(get("/api/propriedades", titular.token(), PropriedadeResponse[].class).getBody())
                .extracting(PropriedadeResponse::id).containsExactly(propA);
        for (String tabela : List.of("safra", "cultura", "colheita", "gasto", "saida", "cliente", "fatura", "item_fatura")) {
            assertThat(jdbc.queryForObject("SELECT count(*) FROM " + tabela + " WHERE propriedade_id = ?", Long.class, propB))
                    .as(tabela).isZero();
        }
        assertThat(getEm(propA, titular.token(), "/api/vendas/" + a.venda(), Object.class).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        // A ultima propriedade nao se exclui: para isso existe "Excluir minha conta".
        assertThat(post("/api/propriedades/" + propA + "/excluir", titular.token(), new ExcluirRequest(SENHA), Object.class)
                .getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(jdbc.queryForList("SELECT tipo FROM registro_auditoria WHERE produtor_id = ? AND propriedade_id = ?",
                String.class, titular.produtorId(), propB)).contains("PROPRIEDADE_EXCLUIDA");
    }

    @Test
    void reenvioOfflineNuncaDevolveLancamentoDeOutraPropriedade() {
        Long safraA = postEm(propA, titular.token(), "/api/safras", new SafraRequest(ano, ano, null), SafraResponse.class).getBody().id();
        Long safraB = postEm(propB, titular.token(), "/api/safras", new SafraRequest(ano, ano, null), SafraResponse.class).getBody().id();
        String chave = UUID.randomUUID().toString();
        HttpHeaders ha = cab(titular.token(), propA);
        ha.set("Idempotency-Key", chave);
        GastoResponse gastoA = rest.exchange("/api/gastos", HttpMethod.POST, new HttpEntity<>(
                new GastoRequest(safraA, null, null, categoria, null, new BigDecimal("7"), LocalDate.of(ano, 4, 1)), ha),
                GastoResponse.class).getBody();
        // Mesmo envio de novo, na mesma propriedade: devolve o mesmo, sem duplicar.
        assertThat(rest.exchange("/api/gastos", HttpMethod.POST, new HttpEntity<>(
                new GastoRequest(safraA, null, null, categoria, null, new BigDecimal("7"), LocalDate.of(ano, 4, 1)), ha),
                GastoResponse.class).getBody().id()).isEqualTo(gastoA.id());

        HttpHeaders hb = cab(titular.token(), propB);
        hb.set("Idempotency-Key", chave);
        ResponseEntity<String> naOutra = rest.exchange("/api/gastos", HttpMethod.POST, new HttpEntity<>(
                new GastoRequest(safraB, null, null, categoria, null, new BigDecimal("7"), LocalDate.of(ano, 4, 1)), hb),
                String.class);
        assertThat(naOutra.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(naOutra.getBody()).doesNotContain("\"id\":" + gastoA.id() + ",");
    }

    @Test
    void oBancoRecusaLigarRegistrosDePropriedadesDiferentes() {
        Lancamentos a = lancarTudo(propA, titular.token(), novoCpf());
        Lancamentos b = lancarTudo(propB, titular.token(), novoCpf());
        // Gasto da safra de B apontando para a cultura de A.
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO gasto (safra_id, cultura_id, categoria_gasto_id, descricao, valor, data_gasto, created_at, updated_at)
                VALUES (?, ?, ?, 'x', 1, ?, now(), now())
                """, b.safra(), a.cultura(), categoria, LocalDate.of(ano, 4, 1))).hasMessageContaining("violates foreign key");
        // Item de venda de B usando a colheita de A.
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO item_fatura (fatura_id, colheita_id, quantidade, preco_unitario, created_at, updated_at)
                VALUES (?, ?, 1, 1, now(), now())
                """, b.venda(), a.colheita())).hasMessageContaining("violates foreign key");
        // O historico guarda o produtor e a propriedade em que a exclusao aconteceu.
        assertThat(deleteEm(propB, titular.token(), "/api/gastos/" + b.gasto()).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM registro_auditoria
                 WHERE tipo = 'GASTO_EXCLUIDO' AND produtor_id = ? AND propriedade_id = ? AND alvo = ?
                """, Long.class, titular.produtorId(), propB, "gasto:" + b.gasto())).isEqualTo(1L);
        // Registro novo herda a propriedade do pai.
        assertThat(jdbc.queryForObject("SELECT propriedade_id FROM colheita WHERE id = ?", Long.class, b.colheita()))
                .isEqualTo(propB);
    }
}
