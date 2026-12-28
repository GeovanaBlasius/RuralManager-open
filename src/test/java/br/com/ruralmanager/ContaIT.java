package br.com.ruralmanager;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.ruralmanager.comercial.ComercialDtos.ClienteRequest;
import br.com.ruralmanager.comercial.ComercialDtos.ClienteResponse;
import br.com.ruralmanager.comercial.ComercialDtos.FaturaRequest;
import br.com.ruralmanager.comercial.ComercialDtos.FaturaResponse;
import br.com.ruralmanager.comercial.ComercialDtos.ItemFaturaRequest;
import br.com.ruralmanager.conta.ContaServico;
import br.com.ruralmanager.producao.ProducaoDtos.ColheitaRequest;
import br.com.ruralmanager.producao.ProducaoDtos.ColheitaResponse;
import br.com.ruralmanager.producao.ProducaoDtos.CulturaRequest;
import br.com.ruralmanager.producao.ProducaoDtos.CulturaResponse;
import br.com.ruralmanager.producao.ProducaoDtos.GastoRequest;
import br.com.ruralmanager.producao.ProducaoDtos.SafraRequest;
import br.com.ruralmanager.producao.ProducaoDtos.SafraResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;

/** LGPD: baixar os proprios dados, excluir a conta e limpar cadastros nunca confirmados. */
class ContaIT extends IntegrationTestBase {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ContaServico contas;

    private Sessao a;
    private Sessao b;
    private String emailA;
    private Long safraB;

    @BeforeEach
    void montarCenario() {
        emailA = "conta.a." + System.nanoTime() + "@teste.com";
        a = cadastrar("Produtor A", null, emailA, "senhaSegura123");
        b = cadastrar("Produtor B", null, "conta.b." + System.nanoTime() + "@teste.com", "senhaSegura123");

        Long produto = criarCatalogoSimples("/api/produtos", a.token(), "Milho-" + System.nanoTime());
        Long categoria = criarCatalogoSimples("/api/categorias-gasto", a.token(), "Adubo-" + System.nanoTime());
        Long unidade = criarUnidade(a.token(), "60");
        Long safra = post("/api/safras", a.token(), new SafraRequest(2026, 2027, null), SafraResponse.class).getBody().id();
        Long cultura = post("/api/culturas", a.token(),
                new CulturaRequest(safra, produto, "Comum", new BigDecimal("10"), LocalDate.now()),
                CulturaResponse.class).getBody().id();
        Long colheita = post("/api/colheitas", a.token(),
                new ColheitaRequest(cultura, unidade, new BigDecimal("300"), LocalDate.now()),
                ColheitaResponse.class).getBody().id();
        post("/api/gastos", a.token(),
                new GastoRequest(safra, cultura, null, categoria, "Ureia", new BigDecimal("80"), LocalDate.now()), Object.class);
        Long cliente = post("/api/clientes", a.token(),
                new ClienteRequest("Comprador", "93541134780", null, null), ClienteResponse.class).getBody().id();
        post("/api/vendas", a.token(), new FaturaRequest(cliente, LocalDate.now(),
                List.of(new ItemFaturaRequest(colheita, new BigDecimal("5"), new BigDecimal("70")))), FaturaResponse.class);

        safraB = post("/api/safras", b.token(), new SafraRequest(2026, 2027, null), SafraResponse.class).getBody().id();
    }

    @Test
    @SuppressWarnings("unchecked")
    void exportaSoOsDadosDoProprioProdutorESemSenha() {
        var resp = get("/api/conta/dados", a.token(), Map.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> dados = resp.getBody();
        assertThat((List<?>) dados.get("safras")).hasSize(1);
        assertThat((List<?>) dados.get("culturas")).hasSize(1);
        assertThat((List<?>) dados.get("colheitas")).hasSize(1);
        assertThat((List<?>) dados.get("gastos")).hasSize(1);
        assertThat((List<?>) dados.get("clientes")).hasSize(1);
        assertThat((List<?>) dados.get("vendas")).hasSize(1);
        assertThat((List<?>) dados.get("itensDeVenda")).hasSize(1);

        Map<String, Object> usuario = ((List<Map<String, Object>>) dados.get("usuarios")).get(0);
        assertThat(usuario.get("email")).isEqualTo(emailA);
        assertThat(usuario).doesNotContainKeys("senha_hash", "codigo_verificacao_hash", "codigo_recuperacao_hash");
        assertThat(dados.toString()).doesNotContain(String.valueOf(safraB) + ", produtor_id=" + b.produtorId());
    }

    @Test
    void excluirPedeASenhaCerta() {
        var resp = post("/api/conta/excluir", a.token(), Map.of("senha", "senhaErrada99"), Object.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
        assertThat(contar("produtor", "id", a.produtorId())).isEqualTo(1);
    }

    @Test
    void excluirApagaTudoDoProdutorENadaDosOutros() {
        var resp = post("/api/conta/excluir", a.token(), Map.of("senha", "senhaSegura123"), Void.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        assertThat(contar("produtor", "id", a.produtorId())).isZero();
        assertThat(contar("usuario", "produtor_id", a.produtorId())).isZero();
        assertThat(contar("safra", "produtor_id", a.produtorId())).isZero();
        assertThat(contar("cliente", "produtor_id", a.produtorId())).isZero();
        // B segue intacto.
        assertThat(contar("produtor", "id", b.produtorId())).isEqualTo(1);
        assertThat(contar("safra", "id", safraB)).isEqualTo(1);
        // E quem foi excluido nao entra mais.
        var login = rest.postForEntity("/api/auth/login", Map.of("email", emailA, "senha", "senhaSegura123"), Object.class);
        assertThat(login.getStatusCode().is2xxSuccessful()).isFalse();
    }

    @Test
    void semLoginNaoHaAcesso() {
        assertThat(get("/api/conta/dados", null, Object.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(post("/api/conta/excluir", null, Map.of("senha", "x"), Object.class).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void limpaCadastroNaoConfirmadoAntigoEMantemOsDemais() {
        String pendente = "pendente." + System.nanoTime() + "@teste.com";
        var cadastro = rest.postForEntity("/api/auth/cadastro",
                Map.of("nome", "Nunca Confirmou", "cpf", novoCpf(), "email", pendente, "senha", "senhaSegura123"),
                Map.class);
        assertThat(cadastro.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        jdbc.update("UPDATE usuario SET created_at = ? WHERE email = ?",
                LocalDateTime.now().minusDays(ContaServico.DIAS_CADASTRO_PENDENTE + 1), pendente);

        contas.limparCadastrosPendentes();

        assertThat(jdbc.queryForObject("SELECT count(*) FROM usuario WHERE email = ?", Integer.class, pendente)).isZero();
        assertThat(contar("produtor", "id", a.produtorId())).isEqualTo(1);
    }

    private int contar(String tabela, String coluna, Long valor) {
        return jdbc.queryForObject("SELECT count(*) FROM " + tabela + " WHERE " + coluna + " = ?", Integer.class, valor);
    }
}
