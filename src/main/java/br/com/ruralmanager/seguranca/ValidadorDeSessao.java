package br.com.ruralmanager.seguranca;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Confere, a cada requisicao, se o token ainda vale para o usuario: a conta existe, esta ativa e a
 * versao de sessao do token e a atual. Sem isso, um token roubado ou de um operador desativado
 * continuaria valendo ate expirar (8 h). A consulta e uma linha pela chave primaria.
 *
 * Token sem o claim "sv" (emitido antes desta versao) conta como versao 0: continua valendo ate
 * expirar, a nao ser que a pessoa ja tenha trocado a senha ou saido de todos os aparelhos.
 */
@Component
public class ValidadorDeSessao implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2TokenValidatorResult SESSAO_ENCERRADA = OAuth2TokenValidatorResult.failure(
            new OAuth2Error("invalid_token", "Sessão encerrada. Entre de novo.", null));

    private record EstadoDaConta(boolean ativo, int versaoSessao) {
    }

    private final JdbcTemplate jdbc;

    public ValidadorDeSessao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        long usuarioId;
        try {
            usuarioId = Long.parseLong(token.getSubject());
        } catch (NumberFormatException | NullPointerException e) {
            return SESSAO_ENCERRADA;
        }
        List<EstadoDaConta> estado = jdbc.query("SELECT ativo, versao_sessao FROM usuario WHERE id = ?",
                (rs, i) -> new EstadoDaConta(rs.getBoolean("ativo"), rs.getInt("versao_sessao")), usuarioId);
        if (estado.isEmpty() || !estado.get(0).ativo()) {
            return SESSAO_ENCERRADA;
        }
        Object sv = token.getClaim("sv");
        int versaoDoToken = sv instanceof Number n ? n.intValue() : 0;
        return versaoDoToken == estado.get(0).versaoSessao()
                ? OAuth2TokenValidatorResult.success()
                : SESSAO_ENCERRADA;
    }
}
