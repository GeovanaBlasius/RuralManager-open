package br.com.ruralmanager.propriedade;

import br.com.ruralmanager.auditoria.Auditoria;
import br.com.ruralmanager.auditoria.EventoAuditoria;
import br.com.ruralmanager.comum.AcessoProibidoException;
import br.com.ruralmanager.comum.RecursoNaoEncontradoException;
import br.com.ruralmanager.comum.RegraDeNegocioException;
import br.com.ruralmanager.propriedade.PropriedadeDtos.*;
import br.com.ruralmanager.seguranca.ContextoUsuario;
import br.com.ruralmanager.seguranca.LimitadorDeTentativas;
import br.com.ruralmanager.usuario.PerfilUsuario;
import br.com.ruralmanager.usuario.Usuario;
import br.com.ruralmanager.usuario.UsuarioRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Propriedades da conta. Cada pessoa ve so as propriedades em que tem acesso ativo. So o titular cria,
 * edita e exclui; cada pessoa escolhe a propria propriedade padrao. Excluir mostra antes tudo o que vai
 * junto, pede a senha, e a ultima propriedade nao pode ser excluida (para isso existe "Excluir minha conta").
 */
@Service
public class PropriedadeServico {

    public static final String NOME_INICIAL = "Minha propriedade";

    private final JdbcTemplate jdbc;
    private final ContextoUsuario contexto;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final LimitadorDeTentativas limitador;
    private final Auditoria auditoria;

    public PropriedadeServico(JdbcTemplate jdbc, ContextoUsuario contexto, UsuarioRepository usuarios,
                              PasswordEncoder encoder, LimitadorDeTentativas limitador, Auditoria auditoria) {
        this.jdbc = jdbc;
        this.contexto = contexto;
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.limitador = limitador;
        this.auditoria = auditoria;
    }

    /** No cadastro: a primeira propriedade do produtor, com o titular como TITULAR e ela como padrao. */
    @Transactional
    public Long criarPrimeira(Long produtorId, Long usuarioId, String endereco) {
        Long id = inserir(produtorId, NOME_INICIAL, null, null, endereco == null ? null : truncar(endereco, 120), null, null);
        conceder(usuarioId, id, "TITULAR", null);
        jdbc.update("UPDATE usuario SET propriedade_padrao_id = ? WHERE id = ?", id, usuarioId);
        return id;
    }

    /** Da acesso a alguem da equipe na propriedade (ou religa um acesso desligado). */
    @Transactional
    public void conceder(Long usuarioId, Long propriedadeId, String papel, Long concedidoPor) {
        jdbc.update("""
                INSERT INTO acesso_propriedade (usuario_id, propriedade_id, papel, concedido_por, concedido_em)
                VALUES (?, ?, ?, ?, now())
                ON CONFLICT (usuario_id, propriedade_id) DO UPDATE SET ativo = TRUE, revogado_em = NULL
                """, usuarioId, propriedadeId, papel, concedidoPor);
    }

    @Transactional(readOnly = true)
    public List<PropriedadeResponse> minhas() {
        Long eu = contexto.atual().id();
        return jdbc.query("""
                SELECT p.id, p.nome, p.municipio, p.uf, p.localidade, p.area_ha, p.observacoes, a.papel,
                       (u.propriedade_padrao_id = p.id) AS padrao, a.pode_lancar, a.pode_editar, a.pode_ver_valores
                  FROM acesso_propriedade a
                  JOIN propriedade p ON p.id = a.propriedade_id
                  JOIN usuario u ON u.id = a.usuario_id
                 WHERE a.usuario_id = ? AND a.ativo
                 ORDER BY p.nome, p.id
                """, (rs, i) -> new PropriedadeResponse(rs.getLong("id"), rs.getString("nome"), rs.getString("municipio"),
                rs.getString("uf"), rs.getString("localidade"), rs.getBigDecimal("area_ha"), rs.getString("observacoes"),
                rs.getString("papel"), rs.getBoolean("padrao"),
                // O titular pode tudo na propriedade dele, seja qual for o que esta gravado.
                "TITULAR".equals(rs.getString("papel")) || rs.getBoolean("pode_lancar"),
                "TITULAR".equals(rs.getString("papel")) || rs.getBoolean("pode_editar"),
                "TITULAR".equals(rs.getString("papel")) || rs.getBoolean("pode_ver_valores")), eu);
    }

    @Transactional
    public PropriedadeResponse criar(PropriedadeRequest req) {
        contexto.exigirPerfil(PerfilUsuario.PRODUTOR);
        Long eu = contexto.atual().id();
        Long produtor = contexto.atual().produtorId();
        Long id;
        try {
            id = inserir(produtor, req.nome().trim(), vazio(req.municipio()), uf(req.uf()), vazio(req.localidade()),
                    req.areaHa(), vazio(req.observacoes()));
        } catch (DuplicateKeyException e) {
            throw new RegraDeNegocioException("Você já tem uma propriedade com este nome.");
        }
        conceder(eu, id, "TITULAR", eu);
        auditoria.registrarNaPropriedade(EventoAuditoria.PROPRIEDADE_CRIADA, eu, produtor, id, "propriedade:" + id);
        return uma(id);
    }

    @Transactional
    public PropriedadeResponse atualizar(Long id, PropriedadeRequest req) {
        exigirTitularDe(id);
        try {
            jdbc.update("""
                    UPDATE propriedade SET nome = ?, municipio = ?, uf = ?, localidade = ?, area_ha = ?, observacoes = ?,
                           updated_at = now() WHERE id = ?
                    """, req.nome().trim(), vazio(req.municipio()), uf(req.uf()), vazio(req.localidade()), req.areaHa(),
                    vazio(req.observacoes()), id);
        } catch (DuplicateKeyException e) {
            throw new RegraDeNegocioException("Você já tem uma propriedade com este nome.");
        }
        return uma(id);
    }

    /** Cada pessoa escolhe a propria propriedade padrao, entre as que pode usar. */
    @Transactional
    public PropriedadeResponse tornarPadrao(Long id) {
        Long eu = contexto.atual().id();
        exigirAcesso(eu, id);
        jdbc.update("UPDATE usuario SET propriedade_padrao_id = ? WHERE id = ?", id, eu);
        return uma(id);
    }

    @Transactional(readOnly = true)
    public PreviaExclusao previaExclusao(Long id) {
        exigirTitularDe(id);
        String nome = jdbc.queryForObject("SELECT nome FROM propriedade WHERE id = ?", String.class, id);
        return new PreviaExclusao(nome, contar("safra", id), contar("cultura", id), contar("colheita", id),
                contar("gasto", id), contar("saida", id), contar("cliente", id), contar("fatura", id),
                jdbc.queryForObject("SELECT count(*) FROM acesso_propriedade WHERE propriedade_id = ? AND ativo",
                        Long.class, id));
    }

    /** Apaga a propriedade e tudo o que e dela, numa transacao so. Pede a senha do titular. */
    @Transactional
    public void excluir(Long id, String senha) {
        exigirTitularDe(id);
        Long eu = contexto.atual().id();
        Long produtor = contexto.atual().produtorId();
        String chave = "excluir-propriedade:" + eu;
        limitador.exigirLiberado(chave);
        Usuario u = usuarios.findById(eu).orElseThrow(() -> new RecursoNaoEncontradoException("Usuário"));
        if (senha == null || !encoder.matches(senha, u.getSenhaHash())) {
            limitador.registrarFalha(chave);
            throw new RegraDeNegocioException("Senha incorreta.");
        }
        limitador.registrarSucesso(chave);
        Long total = jdbc.queryForObject("SELECT count(*) FROM propriedade WHERE produtor_id = ?", Long.class, produtor);
        if (total == null || total <= 1) {
            throw new RegraDeNegocioException(
                    "Esta é a única propriedade da conta e não pode ser excluída. Para apagar tudo, use Excluir minha conta.");
        }
        // Do mais dependente para o menos; o banco confere as chaves no fim.
        for (String tabela : List.of("item_fatura", "fatura", "saida", "gasto", "colheita", "cultura", "safra", "cliente")) {
            jdbc.update("DELETE FROM " + tabela + " WHERE propriedade_id = ?", id);
        }
        jdbc.update("DELETE FROM propriedade WHERE id = ?", id); // acessos saem junto; padroes viram nulo
        // Quem tinha a excluida como padrao passa a ter a mais antiga que ainda pode usar.
        jdbc.update("""
                UPDATE usuario u SET propriedade_padrao_id =
                       (SELECT min(a.propriedade_id) FROM acesso_propriedade a WHERE a.usuario_id = u.id AND a.ativo)
                 WHERE u.produtor_id = ? AND u.propriedade_padrao_id IS NULL
                """, produtor);
        auditoria.registrarNaPropriedade(EventoAuditoria.PROPRIEDADE_EXCLUIDA, eu, produtor, id, "propriedade:" + id);
    }

    private void exigirTitularDe(Long id) {
        Long eu = contexto.atual().id();
        String papel = exigirAcesso(eu, id);
        if (contexto.atual().perfil() != PerfilUsuario.PRODUTOR || !"TITULAR".equals(papel)) {
            throw new AcessoProibidoException("Só o titular da propriedade pode fazer isto.");
        }
    }

    /** Sem acesso ativo: 404, como qualquer registro de outra conta. */
    private String exigirAcesso(Long usuarioId, Long propriedadeId) {
        return jdbc.query("SELECT papel FROM acesso_propriedade WHERE usuario_id = ? AND propriedade_id = ? AND ativo",
                        (rs, i) -> rs.getString(1), usuarioId, propriedadeId)
                .stream().findFirst().orElseThrow(() -> new RecursoNaoEncontradoException("Propriedade"));
    }

    private PropriedadeResponse uma(Long id) {
        return minhas().stream().filter(p -> p.id().equals(id)).findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException("Propriedade"));
    }

    private Long inserir(Long produtorId, String nome, String municipio, String uf, String localidade,
                         java.math.BigDecimal area, String observacoes) {
        return jdbc.queryForObject("""
                INSERT INTO propriedade (produtor_id, nome, municipio, uf, localidade, area_ha, observacoes)
                VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, produtorId, nome, municipio, uf, localidade, area, observacoes);
    }

    private long contar(String tabela, Long id) {
        Long n = jdbc.queryForObject("SELECT count(*) FROM " + tabela + " WHERE propriedade_id = ?", Long.class, id);
        return n == null ? 0 : n;
    }

    private static String vazio(String v) {
        return v == null || v.isBlank() ? null : v.trim();
    }

    private static String uf(String v) {
        String s = vazio(v);
        return s == null ? null : s.toUpperCase(Locale.ROOT);
    }

    private static String truncar(String v, int max) {
        String s = v.trim();
        return s.length() <= max ? s : s.substring(0, max);
    }
}
