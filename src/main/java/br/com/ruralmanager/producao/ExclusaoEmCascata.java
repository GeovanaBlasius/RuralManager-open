package br.com.ruralmanager.producao;

import java.util.List;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Excluir uma safra, uma cultura ou uma colheita leva junto tudo o que depende dela, numa transacao so
 * (quem chama abre a transacao e ja conferiu que o registro e do produtor logado).
 *
 * O que vai junto:
 *  - safra: culturas, colheitas, gastos da safra (gerais ou de cultura/colheita), outras saidas e os itens
 *    de venda dessas colheitas;
 *  - cultura: colheitas, gastos ligados a cultura ou as colheitas dela, saidas e itens de venda;
 *  - colheita: gastos ligados a ela, saidas e itens de venda.
 * Uma venda que fica sem nenhum item e apagada; uma venda que ainda tem itens de outra safra continua, so
 * sem os itens apagados (o total da venda e a soma dos itens). Clientes nunca sao apagados.
 */
@Component
public class ExclusaoEmCascata {

    /** O que vai ser apagado, para o aviso antes de confirmar. */
    public record Contagem(int culturas, int colheitas, int gastos, int saidas, int itensDeVenda, int vendasApagadas,
                           int vendasAlteradas) {
    }

    private final NamedParameterJdbcTemplate jdbc;

    ExclusaoEmCascata(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private enum Alvo {
        SAFRA("c.cultura_id IN (SELECT id FROM cultura WHERE safra_id = :id)", "safra_id = :id",
                "safra_id = :id"),
        CULTURA("c.cultura_id = :id", "cultura_id = :id", "id = :id"),
        COLHEITA("c.id = :id", "colheita_id = :id", null);

        final String colheitas;
        final String gastos;
        /** Filtro das culturas apagadas (null: nenhuma). */
        final String culturas;

        Alvo(String colheitas, String gastos, String culturas) {
            this.colheitas = colheitas;
            this.gastos = gastos;
            this.culturas = culturas;
        }
    }

    public Contagem contarSafra(Long id) { return contar(Alvo.SAFRA, id); }
    public Contagem contarCultura(Long id) { return contar(Alvo.CULTURA, id); }
    public Contagem contarColheita(Long id) { return contar(Alvo.COLHEITA, id); }
    public void excluirSafra(Long id) { excluir(Alvo.SAFRA, id); }
    public void excluirCultura(Long id) { excluir(Alvo.CULTURA, id); }
    public void excluirColheita(Long id) { excluir(Alvo.COLHEITA, id); }

    private String colheitas(Alvo a) {
        return "SELECT c.id FROM colheita c WHERE " + a.colheitas;
    }

    /** Gastos do alvo ou ligados a alguma das colheitas que vao ser apagadas. */
    private String gastos(Alvo a) {
        return "SELECT id FROM gasto WHERE " + a.gastos + " OR colheita_id IN (" + colheitas(a) + ")";
    }

    private int contarSql(String sql, MapSqlParameterSource p) {
        Integer n = jdbc.queryForObject(sql, p, Integer.class);
        return n == null ? 0 : n;
    }

    private Contagem contar(Alvo a, Long id) {
        var p = new MapSqlParameterSource("id", id);
        String itens = "SELECT id, fatura_id FROM item_fatura WHERE colheita_id IN (" + colheitas(a) + ")";
        int vendasTocadas = contarSql("SELECT count(DISTINCT fatura_id) FROM (" + itens + ") i", p);
        int vendasApagadas = contarSql("SELECT count(*) FROM fatura f WHERE f.id IN (SELECT fatura_id FROM (" + itens
                + ") i) AND NOT EXISTS (SELECT 1 FROM item_fatura o WHERE o.fatura_id = f.id AND o.colheita_id NOT IN ("
                + colheitas(a) + "))", p);
        return new Contagem(
                a.culturas == null ? 0 : contarSql("SELECT count(*) FROM cultura WHERE " + a.culturas, p),
                contarSql("SELECT count(*) FROM (" + colheitas(a) + ") c", p),
                contarSql("SELECT count(*) FROM (" + gastos(a) + ") g", p),
                contarSql("SELECT count(*) FROM saida WHERE colheita_id IN (" + colheitas(a) + ")", p),
                contarSql("SELECT count(*) FROM (" + itens + ") i", p),
                vendasApagadas,
                vendasTocadas - vendasApagadas);
    }

    private void excluir(Alvo a, Long id) {
        var p = new MapSqlParameterSource("id", id);
        List<Long> faturas = jdbc.queryForList("SELECT DISTINCT fatura_id FROM item_fatura WHERE colheita_id IN ("
                + colheitas(a) + ")", p, Long.class);
        jdbc.update("DELETE FROM item_fatura WHERE colheita_id IN (" + colheitas(a) + ")", p);
        if (!faturas.isEmpty()) {
            jdbc.update("DELETE FROM fatura f WHERE f.id IN (:faturas) "
                    + "AND NOT EXISTS (SELECT 1 FROM item_fatura i WHERE i.fatura_id = f.id)",
                    new MapSqlParameterSource("faturas", faturas));
        }
        jdbc.update("DELETE FROM saida WHERE colheita_id IN (" + colheitas(a) + ")", p);
        jdbc.update("DELETE FROM gasto WHERE id IN (" + gastos(a) + ")", p);
        jdbc.update("DELETE FROM colheita c WHERE " + a.colheitas, p);
        if (a.culturas != null) jdbc.update("DELETE FROM cultura WHERE " + a.culturas, p);
        if (a == Alvo.SAFRA) jdbc.update("DELETE FROM safra WHERE id = :id", p);
    }
}
