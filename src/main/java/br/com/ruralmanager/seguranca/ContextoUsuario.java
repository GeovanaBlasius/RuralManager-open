package br.com.ruralmanager.seguranca;

import br.com.ruralmanager.comum.AcessoProibidoException;
import br.com.ruralmanager.usuario.PerfilUsuario;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Unica porta de entrada para saber "quem esta chamando". O produtor vem do
 * token assinado, jamais de parametro enviado pelo cliente; e isso que sustenta
 * o isolamento entre produtores.
 */
@Component
public class ContextoUsuario {

    private final PropriedadeAtual propriedades;

    public ContextoUsuario(PropriedadeAtual propriedades) {
        this.propriedades = propriedades;
    }

    public UsuarioLogado atual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof JwtAuthenticationToken token)) {
            throw new AcessoProibidoException("Autenticação necessária.");
        }
        Jwt jwt = token.getToken();
        Long pid = jwt.getClaim("pid") == null ? null : ((Number) jwt.getClaim("pid")).longValue();
        return new UsuarioLogado(
                Long.valueOf(jwt.getSubject()),
                pid,
                PerfilUsuario.valueOf(jwt.getClaimAsString("perfil")));
    }

    /** Produtor do usuario logado; falha para quem nao tem produtor (ADMIN). */
    public Long produtorId() {
        Long pid = atual().produtorId();
        if (pid == null) {
            throw new AcessoProibidoException("Esta operação exige um usuário vinculado a um produtor.");
        }
        return pid;
    }

    /**
     * Propriedade em uso nesta requisicao, conferida no banco contra os acessos do usuario do token.
     * Todos os dados de producao e comercio sao filtrados por ela.
     */
    public Long propriedadeId() {
        return acessoAtual().propriedadeId();
    }

    /** O acesso do usuario a propriedade em uso: papel, permissoes e o titular (produtor) dela. */
    public PropriedadeAtual.Acesso acessoAtual() {
        UsuarioLogado eu = atual();
        if (!eu.perfil().exigeProdutor()) {
            throw new AcessoProibidoException("Esta operação exige um usuário vinculado a um produtor.");
        }
        return propriedades.resolver(eu.id());
    }

    /** A propriedade ja usada nesta requisicao, se houver; nunca falha nem consulta o banco. */
    public Long propriedadeJaResolvida() {
        return propriedades.jaResolvida();
    }

    public void exigirPerfil(PerfilUsuario... permitidos) {
        PerfilUsuario perfil = atual().perfil();
        for (PerfilUsuario p : permitidos) {
            if (p == perfil) {
                return;
            }
        }
        throw new AcessoProibidoException("Seu perfil não tem permissão para esta operação.");
    }

    /**
     * Exclusoes que levam outros dados junto (safra, cultura, colheita) ou que apagam cadastros e vendas
     * sao so do titular da conta (perfil PRODUTOR). O operador lanca e corrige, mas nao apaga a propriedade.
     */
    public void exigirTitular() {
        if (atual().perfil() != PerfilUsuario.PRODUTOR || !acessoAtual().titular()) {
            throw new AcessoProibidoException("Só o titular da conta pode fazer esta exclusão.");
        }
    }

    /** Lancar (criar) nesta propriedade: o titular sempre; o operador se o titular liberou. */
    public void exigirLancar() {
        PropriedadeAtual.Acesso a = acessoAtual();
        if (!a.titular() && !a.podeLancar()) {
            throw new AcessoProibidoException("O titular não liberou lançar nesta propriedade.");
        }
    }

    /** Corrigir ou apagar um lancamento nesta propriedade: o titular sempre; o operador se o titular liberou. */
    public void exigirEditar() {
        PropriedadeAtual.Acesso a = acessoAtual();
        if (!a.titular() && !a.podeEditar()) {
            throw new AcessoProibidoException("O titular não liberou corrigir ou apagar lançamentos nesta propriedade.");
        }
    }

    /** Ver valores em dinheiro (gastos, vendas, resultado): o titular sempre; o operador se o titular liberou. */
    public void exigirVerValores() {
        PropriedadeAtual.Acesso a = acessoAtual();
        if (!a.titular() && !a.podeVerValores()) {
            throw new AcessoProibidoException("O titular não liberou ver valores nesta propriedade.");
        }
    }
}
