package br.com.ruralmanager.auth;

import br.com.ruralmanager.auditoria.Auditoria;
import br.com.ruralmanager.auditoria.EventoAuditoria;
import br.com.ruralmanager.auth.AuthDtos.*;
import br.com.ruralmanager.propriedade.PropriedadeServico;
import br.com.ruralmanager.comum.Documentos;
import br.com.ruralmanager.comum.EmailNaoVerificadoException;
import br.com.ruralmanager.comum.RegraDeNegocioException;
import br.com.ruralmanager.comum.ServicoIndisponivelException;
import br.com.ruralmanager.email.EmailServico;
import br.com.ruralmanager.email.PropriedadesEmail;
import br.com.ruralmanager.produtor.Produtor;
import br.com.ruralmanager.produtor.ProdutorRepository;
import br.com.ruralmanager.seguranca.LimitadorDeTentativas;
import br.com.ruralmanager.seguranca.TokenService;
import br.com.ruralmanager.usuario.PerfilUsuario;
import br.com.ruralmanager.usuario.Usuario;
import br.com.ruralmanager.usuario.UsuarioRepository;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final String MSG_CREDENCIAIS = "E-mail ou senha incorretos.";
    private static final String MSG_CODIGO = "Código inválido ou expirado.";

    private final UsuarioRepository usuarios;
    private final ProdutorRepository produtores;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final LimitadorDeTentativas limitador;
    private final EmailServico email;
    private final PropriedadesEmail propriedadesEmail;
    private final Auditoria auditoria;
    private final PropriedadeServico propriedades;
    /** Hash de uma senha qualquer, usado para gastar o mesmo tempo quando o e-mail nao existe. */
    private final String hashFalso;
    private final SecureRandom aleatorio = new SecureRandom();

    public AuthService(UsuarioRepository usuarios, ProdutorRepository produtores, PasswordEncoder encoder,
                       TokenService tokens, LimitadorDeTentativas limitador, EmailServico email,
                       PropriedadesEmail propriedadesEmail, Auditoria auditoria, PropriedadeServico propriedades) {
        this.propriedadesEmail = propriedadesEmail;
        this.auditoria = auditoria;
        this.propriedades = propriedades;
        this.usuarios = usuarios;
        this.produtores = produtores;
        this.encoder = encoder;
        this.tokens = tokens;
        this.limitador = limitador;
        this.email = email;
        this.hashFalso = encoder.encode("senha-inexistente-para-igualar-tempo");
    }

    /**
     * Com a verificacao ligada (padrao), a conta nasce pendente: so entra depois de confirmar o codigo de
     * 6 digitos enviado ao e-mail. Se nao houver como enviar e-mail, o cadastro e recusado com 503 em vez de
     * criar uma conta que ninguem consegue ativar. Cadastros pendentes nao seguram CPF nem e-mail: um novo
     * cadastro com o mesmo CPF ou e-mail substitui o pendente (quem nunca confirmou nao tem dado nenhum).
     */
    @Transactional
    public CadastroResponse cadastrar(CadastroRequest req) {
        String cpf = Documentos.somenteDigitos(req.cpf());
        if (!Documentos.cpfValido(cpf)) {
            throw new RegraDeNegocioException("CPF inválido.");
        }
        String endereco = req.email().trim().toLowerCase(Locale.ROOT);
        boolean verificar = propriedadesEmail.exigirVerificacao();
        if (verificar && !email.disponivel()) {
            throw new ServicoIndisponivelException(
                    "Cadastro indisponível no momento: o envio do e-mail de confirmação não está configurado.");
        }
        if (verificar) {
            // Cada cadastro dispara um e-mail para um endereco qualquer: limita para nao virar spam.
            limitador.exigirLiberado("cadastro:" + endereco);
            limitador.registrarFalha("cadastro:" + endereco);
        }
        liberarCadastrosPendentes(cpf, endereco);
        if (produtores.existsByCpf(cpf)) {
            throw new RegraDeNegocioException("Já existe um cadastro com este CPF.");
        }
        if (usuarios.existsByEmailIgnoreCase(endereco)) {
            throw new RegraDeNegocioException("Já existe um cadastro com este e-mail.");
        }
        Produtor produtor = new Produtor(cpf, req.nome());
        produtor.setTelefone(req.telefone());
        produtores.save(produtor);

        Usuario usuario = new Usuario(req.nome(), endereco, encoder.encode(req.senha()), PerfilUsuario.PRODUTOR, produtor);
        if (!verificar) {
            usuario.registrarAcesso(LocalDateTime.now());
            usuarios.save(usuario);
            propriedades.criarPrimeira(produtor.getId(), usuario.getId(), null);
            auditoria.registrar(EventoAuditoria.CADASTRO, usuario.getId(), produtor.getId());
            return new CadastroResponse(endereco, false, false, resposta(usuario));
        }
        String codigo = gerarCodigo();
        usuario.exigirVerificacao(encoder.encode(codigo), LocalDateTime.now().plusMinutes(15));
        usuarios.save(usuario);
        propriedades.criarPrimeira(produtor.getId(), usuario.getId(), null);
        auditoria.registrar(EventoAuditoria.CADASTRO, usuario.getId(), produtor.getId());
        boolean enviado = enviarCodigoDeVerificacao(usuario, codigo);
        return new CadastroResponse(endereco, true, enviado, null);
    }

    /** Apaga cadastros que nunca confirmaram o e-mail e ocupam este CPF ou este e-mail. */
    private void liberarCadastrosPendentes(String cpf, String endereco) {
        List<Usuario> pendentes = new ArrayList<>(usuarios.findByEmailIgnoreCaseAndEmailVerificadoFalse(endereco));
        usuarios.findByProdutor_CpfAndEmailVerificadoFalse(cpf).stream()
                .filter(u -> !pendentes.contains(u)).forEach(pendentes::add);
        if (pendentes.isEmpty()) {
            return;
        }
        for (Usuario u : pendentes) {
            Produtor p = u.getProdutor();
            usuarios.delete(u);
            if (p != null) {
                produtores.delete(p);
            }
        }
        // O Hibernate faz DELETE depois de INSERT no mesmo flush; forca agora para liberar as chaves unicas.
        usuarios.flush();
    }

    private boolean enviarCodigoDeVerificacao(Usuario usuario, String codigo) {
        return email.enviar(usuario.getEmail(), "Confirme seu e-mail no RuralManager",
                "<p>Ola, " + HtmlUtils.htmlEscape(usuario.getNome()) + ".</p>"
                        + "<p>Use o código abaixo para confirmar seu e-mail e ativar sua conta no RuralManager. "
                        + "Ele vale por 15 minutos.</p>"
                        + "<p style=\"font-size:28px;font-weight:bold;letter-spacing:4px;\">" + codigo + "</p>"
                        + "<p>Se você não criou esta conta, pode ignorar este e-mail.</p>");
    }

    @Transactional
    public AuthResponse verificarEmail(VerificarEmailRequest req) {
        String endereco = req.email().trim().toLowerCase(Locale.ROOT);
        String chave = "verificar:" + endereco;
        limitador.exigirLiberado(chave);
        Usuario usuario = usuarios.findByEmailIgnoreCase(endereco).orElse(null);
        boolean codigoOk = usuario != null
                && usuario.isAtivo()
                && !usuario.isEmailVerificado()
                && usuario.getCodigoVerificacaoHash() != null
                && usuario.getCodigoVerificacaoExpira() != null
                && usuario.getCodigoVerificacaoExpira().isAfter(LocalDateTime.now())
                && encoder.matches(req.codigo(), usuario.getCodigoVerificacaoHash());
        if (!codigoOk) {
            limitador.registrarFalha(chave);
            throw new RegraDeNegocioException(MSG_CODIGO);
        }
        limitador.registrarSucesso(chave);
        usuario.confirmarEmail();
        usuario.registrarAcesso(LocalDateTime.now());
        auditoria.registrar(EventoAuditoria.EMAIL_CONFIRMADO, usuario.getId(), usuario.getProdutorId());
        return resposta(usuario);
    }

    /**
     * Gera um codigo novo para quem ainda nao confirmou. Responde sempre igual (204) exista ou nao a conta;
     * a unica excecao e o servico de e-mail nao estar configurado, o que nao depende de quem pede.
     */
    @Transactional
    public void reenviarCodigo(ReenviarCodigoRequest req) {
        String endereco = req.email().trim().toLowerCase(Locale.ROOT);
        String chave = "reenviar:" + endereco;
        limitador.exigirLiberado(chave);
        if (!email.disponivel()) {
            throw new ServicoIndisponivelException(
                    "Não foi possível enviar o código: o envio de e-mail não está configurado.");
        }
        limitador.registrarFalha(chave); // conta cada pedido: no maximo 10 reenvios por 15 minutos
        Usuario usuario = usuarios.findByEmailIgnoreCase(endereco).orElse(null);
        if (usuario != null && usuario.isAtivo() && !usuario.isEmailVerificado()) {
            String codigo = gerarCodigo();
            usuario.exigirVerificacao(encoder.encode(codigo), LocalDateTime.now().plusMinutes(15));
            enviarCodigoDeVerificacao(usuario, codigo);
        }
    }

    @Transactional
    public AuthResponse entrar(LoginRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        Usuario usuario = usuarios.findByEmailIgnoreCase(email).orElse(null);
        limitador.exigirLiberado(email);

        // Sempre confere um hash, exista ou nao o e-mail, para o tempo de resposta nao revelar quem tem conta.
        boolean senhaOk = encoder.matches(req.senha(), usuario != null ? usuario.getSenhaHash() : hashFalso);

        if (usuario == null || !senhaOk || !usuario.isAtivo()) {
            int falhas = limitador.registrarFalha(email);
            // So entra no historico quando o e-mail e de uma conta (tentativa em e-mail qualquer nao e de ninguem).
            // No maximo 10 por janela de 15 min, porque depois disso o limitador recusa antes de chegar aqui.
            if (usuario != null) {
                auditoria.registrarFalha(falhas >= limitador.maximo() ? EventoAuditoria.LOGIN_BLOQUEADO
                        : EventoAuditoria.LOGIN_FALHOU, usuario.getId(), usuario.getProdutorId());
            }
            throw new BadCredentialsException(MSG_CREDENCIAIS);
        }
        limitador.registrarSucesso(email);
        if (!usuario.isEmailVerificado()) {
            // Senha certa, e-mail ainda nao confirmado: a tela leva a pessoa a digitar o codigo.
            throw new EmailNaoVerificadoException();
        }
        usuario.registrarAcesso(LocalDateTime.now());
        auditoria.registrar(EventoAuditoria.LOGIN, usuario.getId(), usuario.getProdutorId());
        return resposta(usuario);
    }

    /**
     * Sempre se comporta do mesmo jeito exista ou nao o e-mail, para nao revelar
     * quais contas existem. So quem recebe o codigo e quem tem acesso aquela caixa de entrada.
     */
    @Transactional
    public void esqueciSenha(EsqueciSenhaRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        limitador.exigirLiberado("recuperar:" + email);
        if (!this.email.disponivel()) {
            // Nao depende de quem pede nem de a conta existir, entao nao revela nada; evita dizer "enviamos" sem enviar.
            throw new ServicoIndisponivelException(
                    "Não foi possível enviar o código: o envio de e-mail não está configurado. Fale com o suporte.");
        }
        limitador.registrarFalha("recuperar:" + email); // conta cada pedido: evita usar o sistema para encher caixa de e-mail
        Usuario usuario = usuarios.findByEmailIgnoreCase(email).orElse(null);
        if (usuario != null && usuario.isAtivo()) {
            String codigo = gerarCodigo();
            usuario.definirCodigoRecuperacao(encoder.encode(codigo), LocalDateTime.now().plusMinutes(15));
            auditoria.registrar(EventoAuditoria.RECUPERACAO_PEDIDA, usuario.getId(), usuario.getProdutorId());
            this.email.enviar(usuario.getEmail(), "Código para redefinir sua senha",
                    "<p>Ola, " + HtmlUtils.htmlEscape(usuario.getNome()) + ".</p>"
                            + "<p>Use o código abaixo para redefinir sua senha no RuralManager. "
                            + "Ele vale por 15 minutos.</p>"
                            + "<p style=\"font-size:28px;font-weight:bold;letter-spacing:4px;\">" + codigo + "</p>"
                            + "<p>Se você não pediu isso, pode ignorar este e-mail.</p>");
        }
    }

    @Transactional
    public void redefinirSenha(RedefinirSenhaRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        limitador.exigirLiberado("redefinir:" + email);
        Usuario usuario = usuarios.findByEmailIgnoreCase(email).orElse(null);
        boolean codigoOk = usuario != null
                && usuario.getCodigoRecuperacaoHash() != null
                && usuario.getCodigoRecuperacaoExpira() != null
                && usuario.getCodigoRecuperacaoExpira().isAfter(LocalDateTime.now())
                && encoder.matches(req.codigo(), usuario.getCodigoRecuperacaoHash());
        if (!codigoOk) {
            limitador.registrarFalha("redefinir:" + email);
            throw new RegraDeNegocioException(MSG_CODIGO);
        }
        limitador.registrarSucesso("redefinir:" + email);
        usuario.setSenhaHash(encoder.encode(req.novaSenha()));
        usuario.limparCodigoRecuperacao();
        // Quem redefine a senha pode estar tirando um invasor da conta: todos os aparelhos saem.
        usuario.encerrarSessoes();
        auditoria.registrar(EventoAuditoria.SENHA_REDEFINIDA, usuario.getId(), usuario.getProdutorId());
    }

    /**
     * Troca da propria senha, para qualquer perfil, confirmando a senha atual. Os outros aparelhos saem
     * da conta; quem trocou recebe um token novo e continua entrando.
     */
    @Transactional
    public AuthResponse trocarSenha(Long usuarioId, TrocarSenhaRequest req) {
        Usuario usuario = usuarios.findById(usuarioId)
                .orElseThrow(() -> new BadCredentialsException("Sessão inválida."));
        String chave = "trocar-senha:" + usuarioId;
        limitador.exigirLiberado(chave);
        if (!encoder.matches(req.senhaAtual(), usuario.getSenhaHash())) {
            limitador.registrarFalha(chave);
            auditoria.registrarFalha(EventoAuditoria.SENHA_ALTERACAO_RECUSADA, usuario.getId(), usuario.getProdutorId());
            throw new RegraDeNegocioException("A senha atual não confere.");
        }
        if (encoder.matches(req.novaSenha(), usuario.getSenhaHash())) {
            throw new RegraDeNegocioException("A nova senha precisa ser diferente da atual.");
        }
        limitador.registrarSucesso(chave);
        usuario.setSenhaHash(encoder.encode(req.novaSenha()));
        usuario.limparCodigoRecuperacao();
        usuario.encerrarSessoes();
        auditoria.registrar(EventoAuditoria.SENHA_ALTERADA, usuario.getId(), usuario.getProdutorId());
        return resposta(usuario);
    }

    /** Encerra a sessao em todos os aparelhos, inclusive neste: a pessoa precisa entrar de novo. */
    @Transactional
    public void sairDeTodos(Long usuarioId) {
        usuarios.findById(usuarioId).ifPresent(u -> {
            u.encerrarSessoes();
            auditoria.registrar(EventoAuditoria.SAIU_DE_TODOS, u.getId(), u.getProdutorId());
        });
    }

    private String gerarCodigo() {
        return String.format("%06d", aleatorio.nextInt(1_000_000));
    }

    @Transactional(readOnly = true)
    public UsuarioResumo eu(Long usuarioId) {
        return usuarios.findById(usuarioId).map(AuthService::resumo)
                .orElseThrow(() -> new BadCredentialsException("Sessão inválida."));
    }

    private AuthResponse resposta(Usuario u) {
        return new AuthResponse(tokens.emitir(u), "Bearer", tokens.segundosDeValidade(), resumo(u));
    }

    public static UsuarioResumo resumo(Usuario u) {
        return new UsuarioResumo(u.getId(), u.getNome(), u.getEmail(), u.getPerfil(),
                u.getProdutorId(), u.getProdutor() == null ? null : u.getProdutor().getNome());
    }
}
