package br.com.ruralmanager.conta;

import br.com.ruralmanager.auditoria.Auditoria;
import br.com.ruralmanager.auditoria.EventoAuditoria;
import br.com.ruralmanager.comum.Documentos;
import br.com.ruralmanager.comum.RegraDeNegocioException;
import br.com.ruralmanager.conta.PerfilDtos.*;
import br.com.ruralmanager.email.EmailServico;
import br.com.ruralmanager.email.PropriedadesEmail;
import br.com.ruralmanager.produtor.Produtor;
import br.com.ruralmanager.produtor.ProdutorRepository;
import br.com.ruralmanager.seguranca.ContextoUsuario;
import br.com.ruralmanager.seguranca.LimitadorDeTentativas;
import br.com.ruralmanager.usuario.PerfilUsuario;
import br.com.ruralmanager.usuario.Usuario;
import br.com.ruralmanager.usuario.UsuarioRepository;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

/**
 * Correcao de dados pessoais (LGPD, art. 18, III). Cada pessoa corrige o proprio nome e e-mail; o titular
 * corrige tambem o CPF, o telefone e o endereco do produtor. CPF e e-mail pedem a senha atual. Com a
 * confirmacao de e-mail ligada, o e-mail novo so vale depois do codigo mandado para ele; o endereco antigo
 * recebe um aviso. Tudo vai para o historico de atividades, sem o valor antigo nem o novo.
 */
@Service
public class PerfilServico {

    private static final int MINUTOS_DO_CODIGO = 15;

    private final UsuarioRepository usuarios;
    private final ProdutorRepository produtores;
    private final ContextoUsuario contexto;
    private final PasswordEncoder encoder;
    private final LimitadorDeTentativas limitador;
    private final EmailServico email;
    private final PropriedadesEmail propriedades;
    private final Auditoria auditoria;
    private final JdbcTemplate jdbc;
    private final Clock relogio;
    private final SecureRandom aleatorio = new SecureRandom();

    public PerfilServico(UsuarioRepository usuarios, ProdutorRepository produtores, ContextoUsuario contexto,
                         PasswordEncoder encoder, LimitadorDeTentativas limitador, EmailServico email,
                         PropriedadesEmail propriedades, Auditoria auditoria, JdbcTemplate jdbc, Clock relogio) {
        this.usuarios = usuarios;
        this.produtores = produtores;
        this.contexto = contexto;
        this.encoder = encoder;
        this.limitador = limitador;
        this.email = email;
        this.propriedades = propriedades;
        this.auditoria = auditoria;
        this.jdbc = jdbc;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public PerfilResponse ver() {
        return resposta(eu());
    }

    @Transactional
    public PerfilResponse corrigirDados(DadosRequest req) {
        Usuario u = eu();
        String nome = req.nome().trim();
        u.setNome(nome);
        if (titular(u)) {
            Produtor p = u.getProdutor();
            p.setNome(nome);
            p.setTelefone(vazioComoNulo(req.telefone()));
            p.setEndereco(vazioComoNulo(req.endereco()));
        }
        auditoria.registrar(EventoAuditoria.DADOS_CORRIGIDOS, u.getId(), u.getProdutorId());
        return resposta(u);
    }

    @Transactional
    public PerfilResponse corrigirCpf(CpfRequest req) {
        Usuario u = eu();
        if (!titular(u)) {
            throw new br.com.ruralmanager.comum.AcessoProibidoException("Só o titular da conta corrige o CPF.");
        }
        conferirSenha(u, req.senha(), "cpf:");
        String cpf = Documentos.somenteDigitos(req.cpf());
        if (!Documentos.cpfValido(cpf)) {
            throw new RegraDeNegocioException("CPF inválido.");
        }
        Produtor p = u.getProdutor();
        if (!cpf.equals(p.getCpf())) {
            if (produtores.existsByCpf(cpf)) {
                throw new RegraDeNegocioException("Este CPF já está em outra conta. Fale com o suporte.");
            }
            p.setCpf(cpf);
            auditoria.registrar(EventoAuditoria.CPF_CORRIGIDO, u.getId(), u.getProdutorId());
        }
        return resposta(u);
    }

    /**
     * Pede a troca do e-mail. Com a confirmacao ligada, manda um codigo para o endereco novo e so troca depois
     * de confirmado; sem ela, troca na hora. Em qualquer caso confere a senha atual.
     */
    @Transactional
    public EmailResponse trocarEmail(EmailRequest req) {
        Usuario u = eu();
        conferirSenha(u, req.senha(), "email:");
        String novo = req.email().trim().toLowerCase(Locale.ROOT);
        if (novo.equalsIgnoreCase(u.getEmail())) {
            throw new RegraDeNegocioException("Este já é o e-mail da conta.");
        }
        if (usuarios.existsByEmailIgnoreCase(novo)) {
            throw new RegraDeNegocioException("Este e-mail já está em uso em outra conta.");
        }
        if (!propriedades.exigirVerificacao()) {
            String antigo = u.getEmail();
            u.setEmail(novo);
            limparPendente(u.getId());
            avisarEnderecoAntigo(antigo, u.getNome());
            auditoria.registrar(EventoAuditoria.EMAIL_TROCADO, u.getId(), u.getProdutorId());
            return new EmailResponse(false, false, resposta(u));
        }
        if (!email.disponivel()) {
            throw new br.com.ruralmanager.comum.ServicoIndisponivelException(
                    "Não foi possível trocar o e-mail agora: o envio de e-mail não está configurado. Fale com o suporte.");
        }
        String chave = "codigo-email:" + u.getId();
        limitador.exigirLiberado(chave);
        limitador.registrarFalha(chave); // conta cada pedido: evita usar o sistema para mandar e-mail a qualquer endereco
        String codigo = String.format("%06d", aleatorio.nextInt(1_000_000));
        limparPendente(u.getId());
        jdbc.update("INSERT INTO troca_de_email (usuario_id, email_novo, codigo_hash, expira_em) VALUES (?, ?, ?, ?)",
                u.getId(), novo, encoder.encode(codigo), LocalDateTime.now(relogio).plusMinutes(MINUTOS_DO_CODIGO));
        boolean enviado = email.enviar(novo, "Confirme seu novo e-mail no RuralManager",
                "<p>Ola, " + HtmlUtils.htmlEscape(u.getNome()) + ".</p>"
                        + "<p>Use o código abaixo para confirmar este endereço como o novo e-mail da sua conta no "
                        + "RuralManager. Ele vale por " + MINUTOS_DO_CODIGO + " minutos.</p>"
                        + "<p style=\"font-size:28px;font-weight:bold;letter-spacing:4px;\">" + codigo + "</p>"
                        + "<p>Se você não pediu isso, pode ignorar este e-mail.</p>");
        auditoria.registrar(EventoAuditoria.EMAIL_TROCA_PEDIDA, u.getId(), u.getProdutorId());
        return new EmailResponse(true, enviado, resposta(u));
    }

    @Transactional
    public PerfilResponse confirmarEmail(ConfirmarEmailRequest req) {
        Usuario u = eu();
        String chave = "confirmar-email:" + u.getId();
        limitador.exigirLiberado(chave);
        record Pendente(String email, String hash, LocalDateTime expira) {
        }
        List<Pendente> p = jdbc.query("SELECT email_novo, codigo_hash, expira_em FROM troca_de_email WHERE usuario_id = ?",
                (rs, i) -> new Pendente(rs.getString(1), rs.getString(2), rs.getObject(3, LocalDateTime.class)), u.getId());
        boolean ok = !p.isEmpty() && p.get(0).expira().isAfter(LocalDateTime.now(relogio))
                && encoder.matches(req.codigo(), p.get(0).hash());
        if (!ok) {
            limitador.registrarFalha(chave);
            throw new RegraDeNegocioException("Código inválido ou vencido. Peça um novo.");
        }
        limitador.registrarSucesso(chave);
        String novo = p.get(0).email();
        if (usuarios.existsByEmailIgnoreCase(novo)) {
            limparPendente(u.getId());
            throw new RegraDeNegocioException("Este e-mail já está em uso em outra conta.");
        }
        String antigo = u.getEmail();
        u.setEmail(novo);
        limparPendente(u.getId());
        avisarEnderecoAntigo(antigo, u.getNome());
        auditoria.registrar(EventoAuditoria.EMAIL_TROCADO, u.getId(), u.getProdutorId());
        return resposta(u);
    }

    @Transactional
    public PerfilResponse cancelarTrocaDeEmail() {
        Usuario u = eu();
        limparPendente(u.getId());
        return resposta(u);
    }

    private void avisarEnderecoAntigo(String antigo, String nome) {
        if (!email.disponivel()) {
            return;
        }
        // Aviso, nao pedido de acao: se nao foi a pessoa, ela entra em contato. Sem o endereco novo no texto.
        email.enviar(antigo, "O e-mail da sua conta no RuralManager foi trocado",
                "<p>Ola, " + HtmlUtils.htmlEscape(nome) + ".</p>"
                        + "<p>O e-mail de acesso da sua conta no RuralManager acabou de ser trocado.</p>"
                        + "<p>Se foi você, está tudo certo. Se não foi, responda ao suporte do RuralManager.</p>");
    }

    private void conferirSenha(Usuario u, String senha, String prefixo) {
        String chave = prefixo + u.getId();
        limitador.exigirLiberado(chave);
        if (senha == null || !encoder.matches(senha, u.getSenhaHash())) {
            limitador.registrarFalha(chave);
            throw new RegraDeNegocioException("A senha atual não confere.");
        }
        limitador.registrarSucesso(chave);
    }

    private void limparPendente(Long usuarioId) {
        jdbc.update("DELETE FROM troca_de_email WHERE usuario_id = ?", usuarioId);
    }

    private Usuario eu() {
        return usuarios.findById(contexto.atual().id()).orElseThrow(() -> new BadCredentialsException("Sessão inválida."));
    }

    private static boolean titular(Usuario u) {
        return u.getPerfil() == PerfilUsuario.PRODUTOR && u.getProdutor() != null;
    }

    private PerfilResponse resposta(Usuario u) {
        String pendente = jdbc.query("SELECT email_novo FROM troca_de_email WHERE usuario_id = ? AND expira_em > ?",
                (rs, i) -> rs.getString(1), u.getId(), LocalDateTime.now(relogio)).stream().findFirst().orElse(null);
        if (titular(u)) {
            Produtor p = u.getProdutor();
            return new PerfilResponse(u.getNome(), u.getEmail(), u.getPerfil().name(), p.getCpf(), p.getTelefone(),
                    p.getEndereco(), pendente);
        }
        return new PerfilResponse(u.getNome(), u.getEmail(), u.getPerfil().name(), null, null, null, pendente);
    }

    private static String vazioComoNulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
