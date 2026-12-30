package br.com.ruralmanager;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * A migracao V21 sobre um banco com dados de antes dela: sobe um banco novo ate a V20, cadastra dois
 * produtores ficticios com safra, cultura, colheita, gasto, saida, cliente, venda e operador, roda a V21 e
 * confere que nada sumiu, que tudo ficou na propriedade do proprio produtor e que os acessos nasceram certos.
 */
class MigracaoVariasPropriedadesIT extends IntegrationTestBase {

    @Autowired
    private DataSource principal;

    @Test
    void migraDadosExistentesSemPerderNadaNemMisturarProdutores() throws Exception {
        String banco = "migracao_" + System.nanoTime();
        String url;
        String usuarioBanco;
        try (Connection c = principal.getConnection()) {
            url = c.getMetaData().getURL();
            usuarioBanco = c.getMetaData().getUserName();
            c.createStatement().execute("CREATE DATABASE " + banco);
        }
        String urlNova = url.replaceFirst("/[^/?]+(\\?|$)", "/" + banco + "$1");
        String senhaBanco = System.getenv("RM_IT_LOCAL_URL") != null ? "postgres" : POSTGRES.getPassword();
        DriverManagerDataSource ds = new DriverManagerDataSource(urlNova, usuarioBanco, senhaBanco);

        Flyway.configure().dataSource(ds).locations("classpath:db/migration").target("20").load().migrate();
        JdbcTemplate db = new JdbcTemplate(ds);
        long[] produtores = new long[2];
        for (int i = 0; i < 2; i++) {
            produtores[i] = criarProdutorComTudo(db, i);
        }
        Map<String, Long> antes = contagens(db);

        Flyway.configure().dataSource(ds).locations("classpath:db/migration").load().migrate();

        assertThat(contagens(db)).isEqualTo(antes);
        for (long pid : produtores) {
            List<Long> props = db.queryForList("SELECT id FROM propriedade WHERE produtor_id = ?", Long.class, pid);
            assertThat(props).hasSize(1);
            long prop = props.get(0);
            assertThat(db.queryForObject("SELECT nome FROM propriedade WHERE id = ?", String.class, prop))
                    .isEqualTo("Minha propriedade");
            // Tudo o que era do produtor ficou na propriedade dele, e so ali.
            assertThat(db.queryForObject("SELECT count(*) FROM safra WHERE produtor_id = ? AND propriedade_id <> ?",
                    Long.class, pid, prop)).isZero();
            for (String tabela : List.of("safra", "cultura", "colheita", "gasto", "saida", "cliente", "fatura", "item_fatura")) {
                assertThat(db.queryForObject("SELECT count(*) FROM " + tabela + " WHERE propriedade_id = ?", Long.class, prop))
                        .as(tabela).isEqualTo(1L);
            }
            List<Map<String, Object>> acessos = db.queryForList("""
                    SELECT u.perfil, a.papel, a.ativo, (u.propriedade_padrao_id = a.propriedade_id) AS padrao
                      FROM acesso_propriedade a JOIN usuario u ON u.id = a.usuario_id
                     WHERE a.propriedade_id = ? ORDER BY u.perfil DESC
                    """, prop);
            assertThat(acessos).hasSize(2);
            assertThat(acessos.get(0)).containsEntry("perfil", "PRODUTOR").containsEntry("papel", "TITULAR")
                    .containsEntry("ativo", true).containsEntry("padrao", true);
            assertThat(acessos.get(1)).containsEntry("perfil", "OPERADOR").containsEntry("papel", "OPERADOR")
                    .containsEntry("ativo", true).containsEntry("padrao", true);
        }
        // As colunas antigas continuam (nada irreversivel nesta versao).
        assertThat(db.queryForObject("SELECT count(*) FROM information_schema.columns WHERE table_name = 'safra' "
                + "AND column_name = 'produtor_id'", Long.class)).isEqualTo(1L);

        try (Connection c = principal.getConnection()) {
            ds = null;
            c.createStatement().execute("DROP DATABASE IF EXISTS " + banco + " WITH (FORCE)");
        }
    }

    private static Map<String, Long> contagens(JdbcTemplate db) {
        Map<String, Long> m = new java.util.TreeMap<>();
        for (String tabela : List.of("produtor", "usuario", "safra", "cultura", "colheita", "gasto", "saida", "cliente",
                "fatura", "item_fatura")) {
            m.put(tabela, db.queryForObject("SELECT count(*) FROM " + tabela, Long.class));
        }
        return m;
    }

    /** Dados ficticios, inseridos como estavam antes da V21. */
    private static long criarProdutorComTudo(JdbcTemplate db, int i) {
        long produtor = db.queryForObject("""
                INSERT INTO produtor (cpf, nome, endereco, created_at, updated_at)
                VALUES (?, ?, 'Linha Ficticia', now(), now()) RETURNING id""", Long.class, novoCpf(), "Produtor " + i);
        for (String perfil : List.of("PRODUTOR", "OPERADOR")) {
            db.update("""
                    INSERT INTO usuario (produtor_id, nome, email, senha_hash, perfil, ativo, email_verificado, created_at, updated_at)
                    VALUES (?, ?, ?, 'x', ?, TRUE, TRUE, now(), now())""",
                    produtor, perfil + i, perfil.toLowerCase() + i + "." + System.nanoTime() + "@teste.com", perfil);
        }
        long produto = db.queryForObject("SELECT min(id) FROM produto", Long.class);
        long unidade = db.queryForObject("SELECT min(id) FROM unidade_medida", Long.class);
        long categoria = db.queryForObject("SELECT min(id) FROM categoria_gasto", Long.class);
        long destino = db.queryForObject("SELECT min(id) FROM destino", Long.class);
        long safra = db.queryForObject("""
                INSERT INTO safra (produtor_id, ano_inicio, ano_fim, created_at, updated_at)
                VALUES (?, 2025, 2025, now(), now()) RETURNING id""", Long.class, produtor);
        long cultura = db.queryForObject("""
                INSERT INTO cultura (safra_id, produto_id, variedade, area_ha, data_plantio, created_at, updated_at)
                VALUES (?, ?, 'Crioula', 2, '2025-03-01', now(), now()) RETURNING id""", Long.class, safra, produto);
        long colheita = db.queryForObject("""
                INSERT INTO colheita (cultura_id, unidade_medida_id, quantidade, data_colheita, created_at, updated_at)
                VALUES (?, ?, 100, '2025-06-01', now(), now()) RETURNING id""", Long.class, cultura, unidade);
        db.update("""
                INSERT INTO gasto (safra_id, cultura_id, colheita_id, categoria_gasto_id, descricao, valor, data_gasto, created_at, updated_at)
                VALUES (?, ?, ?, ?, 'Adubo', 50, '2025-04-01', now(), now())""", safra, cultura, colheita, categoria);
        db.update("""
                INSERT INTO saida (colheita_id, destino_id, quantidade, data_saida, created_at, updated_at)
                VALUES (?, ?, 5, '2025-06-02', now(), now())""", colheita, destino);
        long cliente = db.queryForObject("""
                INSERT INTO cliente (produtor_id, nome, cpf_cnpj, created_at, updated_at)
                VALUES (?, 'Atacadista', ?, now(), now()) RETURNING id""", Long.class, produtor, novoCpf());
        long fatura = db.queryForObject("""
                INSERT INTO fatura (cliente_id, data_compra, created_at, updated_at)
                VALUES (?, '2025-06-03', now(), now()) RETURNING id""", Long.class, cliente);
        db.update("""
                INSERT INTO item_fatura (fatura_id, colheita_id, quantidade, preco_unitario, created_at, updated_at)
                VALUES (?, ?, 10, 5, now(), now())""", fatura, colheita);
        return produtor;
    }
}
