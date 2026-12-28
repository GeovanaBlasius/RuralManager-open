package br.com.ruralmanager;

import static org.assertj.core.api.Assertions.assertThat;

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
import br.com.ruralmanager.usuario.UsuarioDtos.NovoOperador;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/**
 * Exclusoes que levam outros dados junto (safra, cultura, colheita) e as de clientes e vendas sao so do
 * titular. O operador continua podendo apagar um gasto ou uma saida avulsa, para corrigir um lancamento.
 */
class ExclusaoSoDoTitularIT extends IntegrationTestBase {

    private Sessao titular;
    private Sessao operador;
    private Long safra;
    private Long cultura;
    private Long colheita;
    private Long gasto;
    private Long saida;
    private Long cliente;
    private Long venda;

    @BeforeEach
    void montar() {
        String sufixo = String.valueOf(System.nanoTime());
        titular = cadastrar("Titular", null, "titular-exc." + sufixo + "@teste.com", "senhaSegura123");
        String emailOp = "op-exc." + sufixo + "@teste.com";
        post("/api/usuarios/operadores", titular.token(), new NovoOperador("Operador", emailOp, "senhaSegura123"), Object.class);
        operador = login(emailOp, "senhaSegura123");

        int ano = LocalDate.now().getYear() - 1;
        LocalDate data = LocalDate.of(ano, 6, 1);
        Long produto = criarCatalogoSimples("/api/produtos", titular.token(), "Cebola-" + sufixo);
        Long unidade = criarUnidade(titular.token(), "20");
        Long categoria = criarCatalogoSimples("/api/categorias-gasto", titular.token(), "Adubo-" + sufixo);
        Long destino = criarCatalogoSimples("/api/destinos", titular.token(), "Consumo-" + sufixo);

        safra = post("/api/safras", titular.token(), new SafraRequest(ano, ano, null), SafraResponse.class).getBody().id();
        cultura = post("/api/culturas", titular.token(),
                new CulturaRequest(safra, produto, "Crioula", new BigDecimal("2"), LocalDate.of(ano, 3, 1)),
                CulturaResponse.class).getBody().id();
        colheita = post("/api/colheitas", titular.token(), new ColheitaRequest(cultura, unidade, new BigDecimal("100"), data),
                ColheitaResponse.class).getBody().id();
        gasto = post("/api/gastos", operador.token(), new GastoRequest(safra, null, null, categoria, null, new BigDecimal("50"), data),
                GastoResponse.class).getBody().id();
        saida = post("/api/saidas", operador.token(), new SaidaRequest(colheita, destino, new BigDecimal("5"), data, null),
                SaidaResponse.class).getBody().id();
        cliente = post("/api/clientes", titular.token(), new ClienteRequest("Atacadista", novoCpf(), null, null),
                ClienteResponse.class).getBody().id();
        venda = post("/api/vendas", titular.token(), new FaturaRequest(cliente, data,
                List.of(new ItemFaturaRequest(colheita, new BigDecimal("10"), new BigDecimal("5")))), FaturaResponse.class)
                .getBody().id();
    }

    @Test
    void operadorNaoApagaSafraCulturaColheitaClienteNemVenda() {
        for (String caminho : List.of("/api/safras/" + safra, "/api/culturas/" + cultura, "/api/colheitas/" + colheita,
                "/api/clientes/" + cliente, "/api/vendas/" + venda)) {
            assertThat(delete(caminho, operador.token()).getStatusCode()).as(caminho).isEqualTo(HttpStatus.FORBIDDEN);
            assertThat(get(caminho, titular.token(), Object.class).getStatusCode()).as(caminho).isEqualTo(HttpStatus.OK);
        }
    }

    @Test
    void operadorApagaUmGastoOuUmaSaidaAvulsa() {
        assertThat(delete("/api/gastos/" + gasto, operador.token()).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(delete("/api/saidas/" + saida, operador.token()).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(get("/api/safras/" + safra, titular.token(), Object.class).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void operadorAindaVeAPreviaMasSoOTitularConfirma() {
        assertThat(get("/api/safras/" + safra + "/exclusao", operador.token(), Object.class).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(delete("/api/vendas/" + venda, titular.token()).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(delete("/api/safras/" + safra, titular.token()).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(get("/api/colheitas/" + colheita, titular.token(), Object.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(delete("/api/clientes/" + cliente, titular.token()).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }
}
