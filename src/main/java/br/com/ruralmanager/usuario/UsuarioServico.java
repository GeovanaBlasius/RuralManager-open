package br.com.ruralmanager.usuario;

import br.com.ruralmanager.auditoria.Auditoria;
import br.com.ruralmanager.auditoria.EventoAuditoria;
import br.com.ruralmanager.comum.RecursoNaoEncontradoException;
import br.com.ruralmanager.comum.RegraDeNegocioException;
import br.com.ruralmanager.produtor.ProdutorRepository;
import br.com.ruralmanager.propriedade.PropriedadeServico;
import br.com.ruralmanager.seguranca.ContextoUsuario;
import br.com.ruralmanager.usuario.UsuarioDtos.NovoOperador;
import br.com.ruralmanager.usuario.UsuarioDtos.UsuarioResponse;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * O produtor (perfil PRODUTOR) gerencia quem mais pode lancar dados na sua conta:
 * conjuge, filho, contador. Esses usuarios entram como OPERADOR, que nao gerencia ninguem.
 */
@Service
public class UsuarioServico {

    private final UsuarioRepository usuarios;
    private final ProdutorRepository produtores;
    private final PasswordEncoder encoder;
    private final ContextoUsuario contexto;
    private final Auditoria auditoria;
    private final PropriedadeServico propriedades;

    public UsuarioServico(UsuarioRepository usuarios, ProdutorRepository produtores, PasswordEncoder encoder,
                          ContextoUsuario contexto, Auditoria auditoria,
                          PropriedadeServico propriedades) {
        this.propriedades = propriedades;
        this.auditoria = auditoria;
        this.usuarios = usuarios;
        this.produtores = produtores;
        this.encoder = encoder;
        this.contexto = contexto;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        contexto.exigirPerfil(PerfilUsuario.PRODUTOR);
        return usuarios.findByProdutor_IdOrderByNome(contexto.produtorId()).stream().map(UsuarioResponse::de).toList();
    }

    @Transactional
    public UsuarioResponse criarOperador(NovoOperador req) {
        contexto.exigirPerfil(PerfilUsuario.PRODUTOR);
        if (usuarios.existsByEmailIgnoreCase(req.email().trim())) {
            throw new RegraDeNegocioException("Já existe um cadastro com este e-mail.");
        }
        Usuario u = new Usuario(req.nome(), req.email(), encoder.encode(req.senha()), PerfilUsuario.OPERADOR,
                produtores.getReferenceById(contexto.produtorId()));
        Usuario salvo = usuarios.save(u);
        // Nesta versao o operador recebe acesso a propriedade em que o titular esta trabalhando.
        propriedades.conceder(salvo.getId(), contexto.propriedadeId(), "OPERADOR", contexto.atual().id());
        auditoria.registrar(EventoAuditoria.OPERADOR_CRIADO, contexto.atual().id(), contexto.produtorId(), "usuario:" + salvo.getId());
        return UsuarioResponse.de(salvo);
    }

    @Transactional
    public UsuarioResponse alterarAtivo(Long id, boolean ativo) {
        contexto.exigirPerfil(PerfilUsuario.PRODUTOR);
        // Filtra pelo produtor: nao se desativa usuario de outra conta.
        Usuario u = usuarios.findByIdAndProdutor_Id(id, contexto.produtorId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário"));
        if (u.getId().equals(contexto.atual().id())) {
            throw new RegraDeNegocioException("Você não pode desativar o próprio acesso.");
        }
        if (ativo) {
            u.ativar();
        } else {
            u.desativar();
        }
        auditoria.registrar(ativo ? EventoAuditoria.OPERADOR_REATIVADO : EventoAuditoria.OPERADOR_DESATIVADO,
                contexto.atual().id(), contexto.produtorId(), "usuario:" + u.getId());
        return UsuarioResponse.de(u);
    }
}
