package br.com.ruralmanager.seguranca;

import br.com.ruralmanager.comum.AcessoProibidoException;
import br.com.ruralmanager.comum.RecursoNaoEncontradoException;
import br.com.ruralmanager.comum.RegraDeNegocioException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Qual propriedade a requisicao esta usando, conferido no banco a cada requisicao.
 *
 * O app manda o id no cabecalho {@value #CABECALHO}. O servidor so aceita se o usuario do token tiver acesso
 * ativo aquela propriedade; sem acesso, responde 404, como para qualquer registro de outra conta, para nao
 * revelar que a propriedade existe. Sem o cabecalho (app antigo em cache, ou quem tem uma propriedade so):
 * usa a unica propriedade da pessoa, ou a padrao dela; com varias e sem padrao, pede para escolher.
 * O resultado fica guardado so durante a requisicao.
 */
@Component
public class PropriedadeAtual {

    public static final String CABECALHO = "X-Propriedade-Id";
    private static final String ATRIBUTO = PropriedadeAtual.class.getName();

    /** O acesso da pessoa a propriedade em uso, com o titular (produtor) dela e as permissoes. */
    public record Acesso(Long propriedadeId, Long produtorId, String papel, boolean podeLancar, boolean podeEditar,
                         boolean podeVerValores) {
        public boolean titular() {
            return "TITULAR".equals(papel);
        }
    }

    private final JdbcTemplate jdbc;

    public PropriedadeAtual(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Acesso resolver(Long usuarioId) {
        RequestAttributes atributos = RequestContextHolder.getRequestAttributes();
        if (atributos != null) {
            Object guardado = atributos.getAttribute(ATRIBUTO, RequestAttributes.SCOPE_REQUEST);
            if (guardado instanceof Acesso a) {
                return a;
            }
        }
        Acesso acesso = buscar(usuarioId, cabecalho(atributos));
        if (atributos != null) {
            atributos.setAttribute(ATRIBUTO, acesso, RequestAttributes.SCOPE_REQUEST);
        }
        return acesso;
    }

    /** A propriedade ja resolvida nesta requisicao, sem consultar o banco nem falhar (para o historico). */
    public Long jaResolvida() {
        RequestAttributes atributos = RequestContextHolder.getRequestAttributes();
        if (atributos == null) {
            return null;
        }
        return atributos.getAttribute(ATRIBUTO, RequestAttributes.SCOPE_REQUEST) instanceof Acesso a
                ? a.propriedadeId() : null;
    }

    private static String cabecalho(RequestAttributes atributos) {
        if (atributos instanceof ServletRequestAttributes s) {
            HttpServletRequest req = s.getRequest();
            String valor = req.getHeader(CABECALHO);
            return valor == null || valor.isBlank() ? null : valor.trim();
        }
        return null;
    }

    private static final String SQL = """
            SELECT a.propriedade_id, p.produtor_id, a.papel, a.pode_lancar, a.pode_editar, a.pode_ver_valores
              FROM acesso_propriedade a
              JOIN propriedade p ON p.id = a.propriedade_id
             WHERE a.usuario_id = ? AND a.ativo
            """;

    private Acesso buscar(Long usuarioId, String cabecalho) {
        if (cabecalho != null) {
            long id;
            try {
                id = Long.parseLong(cabecalho);
            } catch (NumberFormatException e) {
                throw new RecursoNaoEncontradoException("Propriedade");
            }
            List<Acesso> um = jdbc.query(SQL + " AND a.propriedade_id = ?", PropriedadeAtual::linha, usuarioId, id);
            if (um.isEmpty()) {
                throw new RecursoNaoEncontradoException("Propriedade");
            }
            return um.get(0);
        }
        List<Acesso> todos = jdbc.query(SQL + " ORDER BY a.propriedade_id", PropriedadeAtual::linha, usuarioId);
        if (todos.isEmpty()) {
            throw new AcessoProibidoException("Sua conta não tem acesso a nenhuma propriedade. Fale com o titular.");
        }
        if (todos.size() == 1) {
            return todos.get(0);
        }
        Long padrao = jdbc.queryForObject("SELECT propriedade_padrao_id FROM usuario WHERE id = ?", Long.class, usuarioId);
        return todos.stream().filter(a -> a.propriedadeId().equals(padrao)).findFirst()
                .orElseThrow(() -> new RegraDeNegocioException("Escolha em qual propriedade você quer trabalhar."));
    }

    private static Acesso linha(java.sql.ResultSet rs, int i) throws java.sql.SQLException {
        return new Acesso(rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getBoolean(4), rs.getBoolean(5), rs.getBoolean(6));
    }
}
