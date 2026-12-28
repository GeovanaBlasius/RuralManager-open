package br.com.ruralmanager;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.ruralmanager.producao.ProducaoDtos.CulturaRequest;
import br.com.ruralmanager.producao.ProducaoDtos.SafraRequest;
import br.com.ruralmanager.producao.ProducaoDtos.SafraResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/**
 * Safra de um ano so (ex.: 2026) e safra que atravessa o ano (ex.: 2026/2027) convivendo para o
 * mesmo produtor, cada uma com o seu rotulo e a sua janela de plantio.
 */
class SafraFormatosIT extends IntegrationTestBase {

    @Test
    void safraDeUmAnoEDeDoisAnosConvivem() {
        var produtor = cadastrar("Produtor Safras", "03848335603", "safras." + System.nanoTime() + "@teste.com", "senhaSegura123");
        int ano = LocalDate.now().getYear() - 2;

        var umAno = post("/api/safras", produtor.token(), new SafraRequest(ano, ano, null), SafraResponse.class);
        var doisAnos = post("/api/safras", produtor.token(), new SafraRequest(ano, ano + 1, null), SafraResponse.class);
        assertThat(umAno.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(doisAnos.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(umAno.getBody().rotulo()).isEqualTo(String.valueOf(ano));
        assertThat(doisAnos.getBody().rotulo()).isEqualTo(ano + "/" + (ano + 1));

        // Repetir a de um ano so e recusado, com o rotulo certo na mensagem.
        var repetida = post("/api/safras", produtor.token(), new SafraRequest(ano, ano, null), Map.class);
        assertThat(repetida.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(String.valueOf(repetida.getBody().get("detail"))).contains("safra " + ano + ".");

        // Plantio no ano seguinte cabe na safra de dois anos, mas nao na de um ano so.
        Long produtoId = criarCatalogoSimples("/api/produtos", produtor.token(), "Milho-" + System.nanoTime());
        LocalDate plantioAnoSeguinte = LocalDate.of(ano + 1, 3, 10);
        var naUmAno = new CulturaRequest(umAno.getBody().id(), produtoId, "Verao", new BigDecimal("2"), plantioAnoSeguinte);
        var naDoisAnos = new CulturaRequest(doisAnos.getBody().id(), produtoId, "Verao", new BigDecimal("2"), plantioAnoSeguinte);
        assertThat(post("/api/culturas", produtor.token(), naUmAno, Object.class).getStatusCode())
                .isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(post("/api/culturas", produtor.token(), naDoisAnos, Object.class).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
    }
}
