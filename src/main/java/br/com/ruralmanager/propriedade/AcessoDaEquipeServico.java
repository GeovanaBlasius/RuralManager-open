package br.com.ruralmanager.propriedade;

import br.com.ruralmanager.auditoria.Auditoria;
import br.com.ruralmanager.auditoria.EventoAuditoria;
import br.com.ruralmanager.comum.RecursoNaoEncontradoException;
import br.com.ruralmanager.comum.RegraDeNegocioException;
import br.com.ruralmanager.propriedade.PropriedadeDtos.AcessoDaEquipe;
import br.com.ruralmanager.propriedade.PropriedadeDtos.AlterarAcesso;
import br.com.ruralmanager.seguranca.ContextoUsuario;
import br.com.ruralmanager.usuario.PerfilUsuario;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * O titular decide, propriedade por propriedade, quem da equipe entra e o que pode fazer: lancar, corrigir ou
 * apagar lancamentos e ver valores em dinheiro. So vale para operadores da propria conta e para propriedades
 * da propria conta: um operador nunca ganha acesso a propriedade de outro titular. Tirar o acesso vale na hora,
 * porque o servidor confere o acesso no banco a cada requisicao; o registro fica guardado, desligado.
 */
@Service
public class AcessoDaEquipeServico {

    private final JdbcTemplate jdbc;
    private final ContextoUsuario contexto;
    private final Auditoria auditoria;

    public AcessoDaEquipeServico(JdbcTemplate jdbc, ContextoUsuario contexto, Auditoria auditoria) {
        this.jdbc = jdbc;
        this.contexto = contexto;
        this.auditoria = auditoria;
    }

    /** Todas as propriedades da conta, com o acesso da pessoa em cada uma (desligado onde ela nunca entrou). */
    @Transactional(readOnly = true)
    public List<AcessoDaEquipe> daPessoa(Long usuarioId) {
        Long produtor = exigirOperadorDaConta(usuarioId);
        return jdbc.query("""
                SELECT p.id, p.nome, COALESCE(a.ativo, FALSE) AS ativo, COALESCE(a.pode_lancar, TRUE) AS lancar,
                       COALESCE(a.pode_editar, TRUE) AS editar, COALESCE(a.pode_ver_valores, TRUE) AS valores
                  FROM propriedade p
                  LEFT JOIN acesso_propriedade a ON a.propriedade_id = p.id AND a.usuario_id = ?
                 WHERE p.produtor_id = ?
                 ORDER BY p.nome, p.id
                """, (rs, i) -> new AcessoDaEquipe(rs.getLong("id"), rs.getString("nome"), rs.getBoolean("ativo"),
                rs.getBoolean("lancar"), rs.getBoolean("editar"), rs.getBoolean("valores")), usuarioId, produtor);
    }

    @Transactional
    public AcessoDaEquipe alterar(Long usuarioId, Long propriedadeId, AlterarAcesso req) {
        Long produtor = exigirOperadorDaConta(usuarioId);
        Long eu = contexto.atual().id();
        Integer daConta = jdbc.queryForObject("SELECT count(*) FROM propriedade WHERE id = ? AND produtor_id = ?",
                Integer.class, propriedadeId, produtor);
        if (daConta == null || daConta == 0) {
            throw new RecursoNaoEncontradoException("Propriedade");
        }
        Boolean antes = jdbc.query("SELECT ativo FROM acesso_propriedade WHERE usuario_id = ? AND propriedade_id = ?",
                (rs, i) -> rs.getBoolean(1), usuarioId, propriedadeId).stream().findFirst().orElse(null);
        boolean ativo = req.ativo();
        jdbc.update("""
                INSERT INTO acesso_propriedade (usuario_id, propriedade_id, papel, pode_lancar, pode_editar,
                                                pode_ver_valores, ativo, concedido_por, concedido_em, revogado_em)
                VALUES (?, ?, 'OPERADOR', ?, ?, ?, ?, ?, now(), CASE WHEN ? THEN NULL ELSE now() END)
                ON CONFLICT (usuario_id, propriedade_id) DO UPDATE SET
                       pode_lancar = EXCLUDED.pode_lancar, pode_editar = EXCLUDED.pode_editar,
                       pode_ver_valores = EXCLUDED.pode_ver_valores, ativo = EXCLUDED.ativo,
                       concedido_por = CASE WHEN EXCLUDED.ativo AND NOT acesso_propriedade.ativo
                                            THEN EXCLUDED.concedido_por ELSE acesso_propriedade.concedido_por END,
                       concedido_em = CASE WHEN EXCLUDED.ativo AND NOT acesso_propriedade.ativo
                                           THEN now() ELSE acesso_propriedade.concedido_em END,
                       revogado_em = CASE WHEN EXCLUDED.ativo THEN NULL
                                          WHEN acesso_propriedade.ativo THEN now() ELSE acesso_propriedade.revogado_em END
                """, usuarioId, propriedadeId, req.podeLancar(), req.podeEditar(), req.podeVerValores(), ativo, eu, ativo);
        // A padrao da pessoa sempre e uma propriedade que ela pode usar.
        jdbc.update("""
                UPDATE usuario u SET propriedade_padrao_id =
                       (SELECT min(a.propriedade_id) FROM acesso_propriedade a WHERE a.usuario_id = u.id AND a.ativo)
                 WHERE u.id = ? AND (u.propriedade_padrao_id IS NULL OR NOT EXISTS (
                       SELECT 1 FROM acesso_propriedade a WHERE a.usuario_id = u.id AND a.ativo
                          AND a.propriedade_id = u.propriedade_padrao_id))
                """, usuarioId);
        EventoAuditoria evento = !ativo
                ? (Boolean.TRUE.equals(antes) ? EventoAuditoria.ACESSO_REVOGADO : null)
                : (Boolean.TRUE.equals(antes) ? EventoAuditoria.ACESSO_ALTERADO : EventoAuditoria.ACESSO_CONCEDIDO);
        if (evento != null) {
            auditoria.registrarNaPropriedade(evento, eu, produtor, propriedadeId, "usuario:" + usuarioId);
        }
        return daPessoa(usuarioId).stream().filter(a -> a.propriedadeId().equals(propriedadeId)).findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException("Propriedade"));
    }

    /** So o titular, e so para operadores da propria conta; o titular nao mexe no proprio acesso. */
    private Long exigirOperadorDaConta(Long usuarioId) {
        contexto.exigirPerfil(PerfilUsuario.PRODUTOR);
        Long produtor = contexto.produtorId();
        String perfil = jdbc.query("SELECT perfil FROM usuario WHERE id = ? AND produtor_id = ?",
                (rs, i) -> rs.getString(1), usuarioId, produtor).stream().findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário"));
        if (!PerfilUsuario.OPERADOR.name().equals(perfil)) {
            throw new RegraDeNegocioException("O titular tem acesso a todas as propriedades da conta.");
        }
        return produtor;
    }
}
