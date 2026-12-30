package br.com.ruralmanager.conta;

import br.com.ruralmanager.auditoria.Auditoria;
import br.com.ruralmanager.auditoria.EventoAuditoria;
import br.com.ruralmanager.comum.RegraDeNegocioException;
import br.com.ruralmanager.seguranca.ContextoUsuario;
import br.com.ruralmanager.seguranca.LimitadorDeTentativas;
import br.com.ruralmanager.usuario.PerfilUsuario;
import br.com.ruralmanager.usuario.Usuario;
import br.com.ruralmanager.usuario.UsuarioRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Direitos do titular (LGPD, art. 18): baixar todos os dados da conta e excluir a conta com tudo o
 * que pertence ao produtor. Tambem apaga sozinho os cadastros que nunca confirmaram o e-mail.
 *
 * Feito em SQL direto, tabela por tabela, porque cada consulta filtra pelo produtor do token e a
 * ordem das exclusoes segue as chaves estrangeiras (do mais dependente para o produtor).
 */
@Service
public class ContaServico {

    private static final Logger log = LoggerFactory.getLogger(ContaServico.class);

    /** Colunas que nunca saem na exportacao: senha e codigos, mesmo cifrados. */
    private static final Set<String> COLUNAS_SECRETAS = Set.of("senha_hash", "codigo_recuperacao_hash",
            "codigo_recuperacao_expira", "codigo_verificacao_hash", "codigo_verificacao_expira");

    /** Dias que um cadastro sem e-mail confirmado espera antes de ser apagado. */
    public static final int DIAS_CADASTRO_PENDENTE = 7;

    private static final String SAFRAS = "SELECT id FROM safra WHERE produtor_id = ?";
    private static final String CULTURAS = "SELECT id FROM cultura WHERE safra_id IN (" + SAFRAS + ")";
    private static final String COLHEITAS = "SELECT id FROM colheita WHERE cultura_id IN (" + CULTURAS + ")";
    private static final String CLIENTES = "SELECT id FROM cliente WHERE produtor_id = ?";
    private static final String FATURAS = "SELECT id FROM fatura WHERE cliente_id IN (" + CLIENTES + ")";
    private static final String USUARIOS = "SELECT id FROM usuario WHERE produtor_id = ?";

    private final JdbcTemplate jdbc;
    private final ContextoUsuario contexto;
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final LimitadorDeTentativas limitador;
    private final Clock relogio;
    private final Auditoria auditoria;

    public ContaServico(JdbcTemplate jdbc, ContextoUsuario contexto, UsuarioRepository usuarios,
                        PasswordEncoder encoder, LimitadorDeTentativas limitador, Clock relogio, Auditoria auditoria) {
        this.auditoria = auditoria;
        this.jdbc = jdbc;
        this.contexto = contexto;
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.limitador = limitador;
        this.relogio = relogio;
    }

    /** Tudo o que a conta do produtor guarda, menos senhas e codigos. So o proprio produtor pode baixar. */
    @Transactional
    public Map<String, Object> exportar() {
        contexto.exigirPerfil(PerfilUsuario.PRODUTOR);
        Long pid = contexto.produtorId();
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("geradoEm", LocalDateTime.now(relogio).toString());
        dados.put("produtor", linhas("SELECT * FROM produtor WHERE id = ?", pid));
        dados.put("usuarios", linhas("SELECT * FROM usuario WHERE produtor_id = ? ORDER BY id", pid));
        dados.put("safras", linhas("SELECT * FROM safra WHERE produtor_id = ? ORDER BY id", pid));
        dados.put("culturas", linhas("SELECT * FROM cultura WHERE safra_id IN (" + SAFRAS + ") ORDER BY id", pid));
        dados.put("colheitas", linhas("SELECT * FROM colheita WHERE cultura_id IN (" + CULTURAS + ") ORDER BY id", pid));
        dados.put("gastos", linhas("SELECT * FROM gasto WHERE safra_id IN (" + SAFRAS + ") ORDER BY id", pid));
        dados.put("saidas", linhas("SELECT * FROM saida WHERE colheita_id IN (" + COLHEITAS + ") ORDER BY id", pid));
        dados.put("clientes", linhas("SELECT * FROM cliente WHERE produtor_id = ? ORDER BY id", pid));
        dados.put("vendas", linhas("SELECT * FROM fatura WHERE cliente_id IN (" + CLIENTES + ") ORDER BY id", pid));
        dados.put("itensDeVenda", linhas("SELECT * FROM item_fatura WHERE fatura_id IN (" + FATURAS + ") ORDER BY id", pid));
        dados.put("chamadosDeSuporte", linhas(
                "SELECT * FROM chamado_suporte WHERE usuario_id IN (" + USUARIOS + ") ORDER BY id", pid));
        dados.put("propriedades", linhas("SELECT * FROM propriedade WHERE produtor_id = ? ORDER BY id", pid));
        dados.put("acessosAsPropriedades", linhas("SELECT a.* FROM acesso_propriedade a JOIN propriedade p ON p.id = a.propriedade_id "
                + "WHERE p.produtor_id = ? ORDER BY a.id", pid));
        dados.put("historicoDeAtividades", auditoria.paraExportar(pid));
        auditoria.registrar(EventoAuditoria.DADOS_EXPORTADOS, contexto.atual().id(), pid);
        return dados;
    }

    /**
     * Exclui a conta do produtor e tudo o que pertence a ele, inclusive os usuarios da equipe.
     * Pede a senha de novo: um token esquecido aberto num aparelho nao basta para apagar tudo.
     */
    @Transactional
    public void excluir(String senha) {
        contexto.exigirPerfil(PerfilUsuario.PRODUTOR);
        Long usuarioId = contexto.atual().id();
        Long pid = contexto.produtorId();
        String chave = "excluir-conta:" + usuarioId;
        limitador.exigirLiberado(chave);
        Usuario usuario = usuarios.findByIdAndProdutor_Id(usuarioId, pid)
                .orElseThrow(() -> new RegraDeNegocioException("Conta não encontrada."));
        if (senha == null || !encoder.matches(senha, usuario.getSenhaHash())) {
            limitador.registrarFalha(chave);
            throw new RegraDeNegocioException("Senha incorreta.");
        }
        limitador.registrarSucesso(chave);
        apagarProdutor(pid);
        log.info("Conta do produtor {} excluida a pedido do titular.", pid);
    }

    /** Todo dia de madrugada: apaga cadastros que nunca confirmaram o e-mail depois de alguns dias. */
    @Scheduled(cron = "0 30 4 * * *", zone = "America/Sao_Paulo")
    @Transactional
    public int limparCadastrosPendentes() {
        LocalDateTime limite = LocalDateTime.now(relogio).minusDays(DIAS_CADASTRO_PENDENTE);
        List<Long> produtores = jdbc.queryForList(
                "SELECT produtor_id FROM usuario WHERE email_verificado = FALSE AND perfil = 'PRODUTOR' "
                        + "AND produtor_id IS NOT NULL AND created_at < ?", Long.class, limite);
        for (Long pid : produtores) {
            apagarProdutor(pid);
        }
        if (!produtores.isEmpty()) {
            log.info("{} cadastro(s) sem e-mail confirmado ha mais de {} dias apagado(s).",
                    produtores.size(), DIAS_CADASTRO_PENDENTE);
        }
        return produtores.size();
    }

    private void apagarProdutor(Long pid) {
        jdbc.update("DELETE FROM item_fatura WHERE fatura_id IN (" + FATURAS + ")", pid);
        jdbc.update("DELETE FROM fatura WHERE cliente_id IN (" + CLIENTES + ")", pid);
        jdbc.update("DELETE FROM saida WHERE colheita_id IN (" + COLHEITAS + ")", pid);
        jdbc.update("DELETE FROM item_fatura WHERE colheita_id IN (" + COLHEITAS + ")", pid);
        jdbc.update("DELETE FROM gasto WHERE safra_id IN (" + SAFRAS + ")", pid);
        jdbc.update("DELETE FROM colheita WHERE cultura_id IN (" + CULTURAS + ")", pid);
        jdbc.update("DELETE FROM cultura WHERE safra_id IN (" + SAFRAS + ")", pid);
        jdbc.update("DELETE FROM safra WHERE produtor_id = ?", pid);
        jdbc.update("DELETE FROM cliente WHERE produtor_id = ?", pid);
        jdbc.update("DELETE FROM chamado_suporte WHERE usuario_id IN (" + USUARIOS + ")", pid);
        jdbc.update("DELETE FROM troca_de_email WHERE usuario_id IN (" + USUARIOS + ")", pid);
        jdbc.update("DELETE FROM usuario WHERE produtor_id = ?", pid);
        jdbc.update("DELETE FROM produtor WHERE id = ?", pid);
    }

    private List<Map<String, Object>> linhas(String sql, Long pid) {
        int parametros = (int) sql.chars().filter(c -> c == '?').count();
        Object[] args = new Object[parametros];
        java.util.Arrays.fill(args, pid);
        List<Map<String, Object>> resultado = jdbc.queryForList(sql, args);
        resultado.forEach(linha -> linha.keySet().removeIf(c -> COLUNAS_SECRETAS.contains(c.toLowerCase(Locale.ROOT))));
        return resultado;
    }
}
