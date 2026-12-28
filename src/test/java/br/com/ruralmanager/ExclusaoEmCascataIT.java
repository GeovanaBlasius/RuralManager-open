package br.com.ruralmanager;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.ruralmanager.comercial.ComercialDtos.ClienteRequest;
import br.com.ruralmanager.comercial.ComercialDtos.ClienteResponse;
import br.com.ruralmanager.comercial.ComercialDtos.FaturaRequest;
import br.com.ruralmanager.comercial.ComercialDtos.ItemFaturaRequest;
import br.com.ruralmanager.producao.ProducaoDtos.ColheitaRequest;
import br.com.ruralmanager.producao.ProducaoDtos.ColheitaResponse;
import br.com.ruralmanager.producao.ProducaoDtos.CulturaRequest;
import br.com.ruralmanager.producao.ProducaoDtos.CulturaResponse;
import br.com.ruralmanager.producao.ProducaoDtos.GastoRequest;
import br.com.ruralmanager.producao.ProducaoDtos.SafraRequest;
import br.com.ruralmanager.producao.ProducaoDtos.SafraResponse;
import br.com.ruralmanager.producao.ProducaoDtos.SaidaRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/**
 * Excluir a safra leva junto culturas, colheitas, gastos, saidas e os itens de venda dela, sem pedir para
 * apagar cada coisa antes. Uma venda que tambem tem item de outra safra continua, so sem o item apagado.
 * O cliente continua.
 */
class ExclusaoEmCascataIT extends IntegrationTestBase {

    @Test
    void excluirSafraLevaTudoQueEDelaEPreservaOResto() {
        Sessao s = cadastrar("Produtor Cascata", null, "cascata." + System.nanoTime() + "@teste.com", "senhaSegura123");
        int ano = LocalDate.now().getYear() - 1;
        LocalDate plantio = LocalDate.of(ano, 3, 1);
        LocalDate colheitaData = LocalDate.of(ano, 6, 1);
        Long produto = criarCatalogoSimples("/api/produtos", s.token(), "Cebola-" + System.nanoTime());
        Long unidade = criarUnidade(s.token(), "20");
        Long categoria = criarCatalogoSimples("/api/categorias-gasto", s.token(), "Adubo-" + System.nanoTime());
        Long destino = criarCatalogoSimples("/api/destinos", s.token(), "Consumo-" + System.nanoTime());

        Long[] safra = new Long[2];
        Long[] colheita = new Long[2];
        for (int i = 0; i < 2; i++) {
            safra[i] = post("/api/safras", s.token(), new SafraRequest(ano, ano + i, null), SafraResponse.class).getBody().id();
            Long cultura = post("/api/culturas", s.token(),
                    new CulturaRequest(safra[i], produto, "Crioula", new BigDecimal("2"), plantio), CulturaResponse.class).getBody().id();
            colheita[i] = post("/api/colheitas", s.token(),
                    new ColheitaRequest(cultura, unidade, new BigDecimal("100"), colheitaData), ColheitaResponse.class).getBody().id();
            post("/api/gastos", s.token(), new GastoRequest(safra[i], null, null, categoria, null, new BigDecimal("50"), colheitaData), Object.class);
            post("/api/gastos", s.token(), new GastoRequest(safra[i], cultura, null, categoria, null, new BigDecimal("30"), colheitaData), Object.class);
            post("/api/saidas", s.token(), new SaidaRequest(colheita[i], destino, new BigDecimal("5"), colheitaData, null), Object.class);
        }
        Long cliente = post("/api/clientes", s.token(), new ClienteRequest("Atacadista", novoCpf(), null, null), ClienteResponse.class)
                .getBody().id();
        // Venda so da safra 0 (vai embora) e venda das duas safras (fica, com o item da safra 1).
        post("/api/vendas", s.token(), new FaturaRequest(cliente, colheitaData,
                List.of(new ItemFaturaRequest(colheita[0], new BigDecimal("10"), new BigDecimal("5")))), Object.class);
        post("/api/vendas", s.token(), new FaturaRequest(cliente, colheitaData, List.of(
                new ItemFaturaRequest(colheita[0], new BigDecimal("10"), new BigDecimal("5")),
                new ItemFaturaRequest(colheita[1], new BigDecimal("10"), new BigDecimal("5")))), Object.class);

        @SuppressWarnings("unchecked")
        Map<String, Integer> previa = get("/api/safras/" + safra[0] + "/exclusao", s.token(), Map.class).getBody();
        assertThat(previa).containsEntry("culturas", 1).containsEntry("colheitas", 1).containsEntry("gastos", 2)
                .containsEntry("saidas", 1).containsEntry("itensDeVenda", 2).containsEntry("vendasApagadas", 1)
                .containsEntry("vendasAlteradas", 1);

        assertThat(delete("/api/safras/" + safra[0], s.token()).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        assertThat(get("/api/safras/" + safra[0], s.token(), Object.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(get("/api/colheitas/" + colheita[0], s.token(), Object.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(get("/api/colheitas/" + colheita[1], s.token(), Object.class).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(get("/api/clientes/" + cliente, s.token(), Object.class).getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        Map<String, Object> vendas = get("/api/vendas", s.token(), Map.class).getBody();
        assertThat((List<?>) vendas.get("itens")).hasSize(1);
        @SuppressWarnings("unchecked")
        Map<String, Object> gastos = get("/api/gastos", s.token(), Map.class).getBody();
        assertThat((List<?>) gastos.get("itens")).hasSize(2);
    }

    @Test
    void outraContaNaoVeNemExcluiAPrevia() {
        Sessao a = cadastrar("Produtor A", null, "ca." + System.nanoTime() + "@teste.com", "senhaSegura123");
        Sessao b = cadastrar("Produtor B", null, "cb." + System.nanoTime() + "@teste.com", "senhaSegura123");
        int ano = LocalDate.now().getYear();
        Long safra = post("/api/safras", a.token(), new SafraRequest(ano, ano, null), SafraResponse.class).getBody().id();
        assertThat(get("/api/safras/" + safra + "/exclusao", b.token(), Object.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(delete("/api/safras/" + safra, b.token()).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(get("/api/safras/" + safra, a.token(), Object.class).getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
