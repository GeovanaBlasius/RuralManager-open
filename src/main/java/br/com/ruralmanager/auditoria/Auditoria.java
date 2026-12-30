package br.com.ruralmanager.auditoria;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import br.com.ruralmanager.seguranca.ContextoUsuario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Historico de atividades: o que aconteceu de importante na conta, quando, por quem (id) e se deu certo.
 *
 * Nunca guarda senha, token, codigo, e-mail, IP nem o conteudo dos dados: so o tipo do evento e ids.
 * {@link #registrar} grava junto com a operacao (se ela for desfeita, o registro tambem e);
 * {@link #registrarFalha} grava numa transacao propria, para a tentativa errada ficar mesmo quando a
 * operacao termina com erro. No banco (V19) o registro nao aceita alteracao e so pode ser apagado
 * depois de {@value #DIAS_DE_RETENCAO} dias.
 */
@Service
public class Auditoria {

    private static final Logger log = LoggerFactory.getLogger(Auditoria.class);

    /** Prazo de retencao: o mesmo que a trava do banco aceita. */
    public static final int DIAS_DE_RETENCAO = 365;

    /** Quantos eventos a tela "Atividade da conta" mostra. */
    public static final int LIMITE_DA_TELA = 50;

    private final JdbcTemplate jdbc;
    private final Clock relogio;
    private final ContextoUsuario contexto;

    public Auditoria(JdbcTemplate jdbc, Clock relogio, ContextoUsuario contexto) {
        this.jdbc = jdbc;
        this.relogio = relogio;
        this.contexto = contexto;
    }

    public record Evento(OffsetDateTime quando, String tipo, String descricao, boolean sucesso, String quem,
                         boolean foiVoce) {
    }

    /** Grava junto com a operacao em andamento. */
    @Transactional(propagation = Propagation.REQUIRED)
    public void registrar(EventoAuditoria tipo, Long usuarioId, Long produtorId, String alvo) {
        inserir(tipo, usuarioId, produtorId, alvo, true);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void registrar(EventoAuditoria tipo, Long usuarioId, Long produtorId) {
        inserir(tipo, usuarioId, produtorId, null, true);
    }

    /** Para eventos sobre uma propriedade que nao e a da requisicao (criar ou excluir uma propriedade). */
    @Transactional(propagation = Propagation.REQUIRED)
    public void registrarNaPropriedade(EventoAuditoria tipo, Long usuarioId, Long produtorId, Long propriedadeId, String alvo) {
        gravar(tipo, usuarioId, produtorId, propriedadeId, alvo, true);
    }

    /** Grava numa transacao propria: fica registrado mesmo que a operacao termine com erro. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarFalha(EventoAuditoria tipo, Long usuarioId, Long produtorId) {
        inserir(tipo, usuarioId, produtorId, null, false);
    }

    private void inserir(EventoAuditoria tipo, Long usuarioId, Long produtorId, String alvo, boolean sucesso) {
        // A propriedade em uso, se esta requisicao ja a conferiu (lancamentos e exclusoes); login nao tem.
        gravar(tipo, usuarioId, produtorId, contexto.propriedadeJaResolvida(), alvo, sucesso);
    }

    private void gravar(EventoAuditoria tipo, Long usuarioId, Long produtorId, Long propriedadeId, String alvo,
                        boolean sucesso) {
        try {
            jdbc.update("INSERT INTO registro_auditoria (tipo, sucesso, usuario_id, produtor_id, propriedade_id, alvo) "
                            + "VALUES (?, ?, ?, ?, ?, ?)",
                    tipo.name(), sucesso, usuarioId, produtorId, propriedadeId, alvo);
        } catch (RuntimeException e) {
            // Falha no registro nao derruba a operacao da pessoa; fica no log, sem dado pessoal.
            log.error("Nao foi possivel gravar o evento {} no historico: {}", tipo, e.getClass().getSimpleName());
        }
    }

    /**
     * Ultimos eventos da conta, do mais novo para o mais antigo. O titular ve a conta inteira, equipe
     * incluida; quem nao e titular ve so o que ele mesmo fez. O nome de quem fez vem dos usuarios da propria
     * conta; de quem ja nao existe aparece "Pessoa removida".
     */
    @Transactional(readOnly = true)
    public List<Evento> daConta(Long usuarioId, Long produtorId, boolean contaInteira) {
        boolean todos = contaInteira && produtorId != null;
        String filtro = todos ? "r.produtor_id = ?" : "r.usuario_id = ?";
        return jdbc.query("""
                SELECT r.criado_em, r.tipo, r.sucesso, r.usuario_id, u.nome
                  FROM registro_auditoria r
                  LEFT JOIN usuario u ON u.id = r.usuario_id
                 WHERE %s
                 ORDER BY r.criado_em DESC, r.id DESC
                 LIMIT %d
                """.formatted(filtro, LIMITE_DA_TELA),
                (rs, i) -> {
                    EventoAuditoria tipo = EventoAuditoria.deNome(rs.getString("tipo"));
                    Long quem = rs.getObject("usuario_id", Long.class);
                    String nome = rs.getString("nome");
                    return new Evento(rs.getObject("criado_em", OffsetDateTime.class), tipo.name(), tipo.descricao(),
                            rs.getBoolean("sucesso"),
                            nome != null ? nome : (quem == null ? null : "Pessoa removida"),
                            usuarioId.equals(quem));
                },
                todos ? produtorId : usuarioId);
    }

    /** Para o "Baixar meus dados": tudo o que o historico guarda sobre a conta. */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> paraExportar(Long produtorId) {
        return jdbc.queryForList("SELECT id, criado_em, tipo, sucesso, usuario_id, propriedade_id, alvo FROM registro_auditoria "
                + "WHERE produtor_id = ? ORDER BY id", produtorId);
    }

    /** Todo dia de madrugada: apaga o que passou do prazo de retencao (o banco so deixa apagar esses). */
    @Scheduled(cron = "0 45 4 * * *", zone = "America/Sao_Paulo")
    @Transactional
    public int apagarVencidos() {
        int apagados = jdbc.update("DELETE FROM registro_auditoria WHERE criado_em < ?",
                OffsetDateTime.now(relogio).minusDays(DIAS_DE_RETENCAO + 1L));
        if (apagados > 0) {
            log.info("{} registro(s) do historico com mais de {} dias apagado(s).", apagados, DIAS_DE_RETENCAO);
        }
        return apagados;
    }
}
