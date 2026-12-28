package br.com.ruralmanager;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.ruralmanager.producao.ProducaoDtos.GastoRequest;
import br.com.ruralmanager.producao.ProducaoDtos.GastoResponse;
import br.com.ruralmanager.producao.ProducaoDtos.SafraRequest;
import br.com.ruralmanager.producao.ProducaoDtos.SafraResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

/**
 * Lancamento feito sem internet chega com a chave gerada no aparelho (Idempotency-Key). Se a resposta
 * se perdeu e o aparelho envia de novo, o servidor devolve o mesmo registro em vez de duplicar. A chave
 * de uma conta nao revela nem reaproveita registro de outra.
 */
class ReenvioOfflineIT extends IntegrationTestBase {

    private ResponseEntity<GastoResponse> enviar(String token, GastoRequest req, UUID chave) {
        HttpHeaders h = authHeaders(token);
        h.set("Idempotency-Key", chave.toString());
        return rest.exchange("/api/gastos", HttpMethod.POST, new HttpEntity<>(req, h), GastoResponse.class);
    }

    private GastoRequest gasto(Sessao s) {
        int ano = LocalDate.now().getYear();
        Long safra = post("/api/safras", s.token(), new SafraRequest(ano, ano, null), SafraResponse.class).getBody().id();
        Long categoria = criarCatalogoSimples("/api/categorias-gasto", s.token(), "Cat-" + System.nanoTime());
        return new GastoRequest(safra, null, null, categoria, null, new BigDecimal("85.00"), LocalDate.now());
    }

    @Test
    void reenvioComAMesmaChaveNaoDuplica() {
        Sessao s = cadastrar("Produtor Reenvio", null, "reenvio." + System.nanoTime() + "@teste.com", "senhaSegura123");
        GastoRequest req = gasto(s);
        UUID chave = UUID.randomUUID();
        GastoResponse primeiro = enviar(s.token(), req, chave).getBody();
        GastoResponse segundo = enviar(s.token(), req, chave).getBody();
        assertThat(segundo.id()).isEqualTo(primeiro.id());
        assertThat(enviar(s.token(), req, UUID.randomUUID()).getBody().id()).isNotEqualTo(primeiro.id());
    }

    @Test
    void chaveDeOutraContaNaoDevolveORegistroDela() {
        Sessao a = cadastrar("Produtor A", null, "a." + System.nanoTime() + "@teste.com", "senhaSegura123");
        Sessao b = cadastrar("Produtor B", null, "b." + System.nanoTime() + "@teste.com", "senhaSegura123");
        UUID chave = UUID.randomUUID();
        GastoResponse deA = enviar(a.token(), gasto(a), chave).getBody();
        ResponseEntity<GastoResponse> deB = enviar(b.token(), gasto(b), chave);
        // A chave e unica no banco: a outra conta recebe conflito, nunca o gasto de A.
        assertThat(deB.getStatusCode().value()).isEqualTo(409);
        assertThat(deB.getBody() == null || !deA.id().equals(deB.getBody().id())).isTrue();
    }
}
