package br.com.ruralmanager.auditoria;

import br.com.ruralmanager.seguranca.ContextoUsuario;
import br.com.ruralmanager.usuario.PerfilUsuario;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** "Atividade da conta": o titular ve a conta inteira; os outros perfis, so o que eles mesmos fizeram. */
@RestController
@RequestMapping("/api/conta/atividade")
public class AtividadeController {

    private final Auditoria auditoria;
    private final ContextoUsuario contexto;

    public AtividadeController(Auditoria auditoria, ContextoUsuario contexto) {
        this.auditoria = auditoria;
        this.contexto = contexto;
    }

    @GetMapping
    public List<Auditoria.Evento> listar() {
        var eu = contexto.atual();
        return auditoria.daConta(eu.id(), eu.produtorId(), eu.perfil() == PerfilUsuario.PRODUTOR);
    }
}
