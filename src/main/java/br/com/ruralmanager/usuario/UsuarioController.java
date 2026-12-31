package br.com.ruralmanager.usuario;

import br.com.ruralmanager.propriedade.AcessoDaEquipeServico;
import br.com.ruralmanager.propriedade.PropriedadeDtos.AcessoDaEquipe;
import br.com.ruralmanager.propriedade.PropriedadeDtos.AlterarAcesso;
import br.com.ruralmanager.usuario.UsuarioDtos.NovoOperador;
import br.com.ruralmanager.usuario.UsuarioDtos.UsuarioResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioServico servico;
    private final AcessoDaEquipeServico acessos;

    public UsuarioController(UsuarioServico servico, AcessoDaEquipeServico acessos) {
        this.servico = servico;
        this.acessos = acessos;
    }

    /** Em quais propriedades a pessoa da equipe entra, e o que pode fazer em cada uma. */
    @GetMapping("/{id}/acessos")
    public List<AcessoDaEquipe> acessos(@PathVariable Long id) {
        return acessos.daPessoa(id);
    }

    @PutMapping("/{id}/acessos/{propriedadeId}")
    public AcessoDaEquipe alterarAcesso(@PathVariable Long id, @PathVariable Long propriedadeId,
                                        @Valid @RequestBody AlterarAcesso req) {
        return acessos.alterar(id, propriedadeId, req);
    }

    @GetMapping
    public List<UsuarioResponse> listar() {
        return servico.listar();
    }

    @PostMapping("/operadores")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse criar(@Valid @RequestBody NovoOperador req) {
        return servico.criarOperador(req);
    }

    @PutMapping("/{id}/ativar")
    public UsuarioResponse ativar(@PathVariable Long id) {
        return servico.alterarAtivo(id, true);
    }

    @PutMapping("/{id}/desativar")
    public UsuarioResponse desativar(@PathVariable Long id) {
        return servico.alterarAtivo(id, false);
    }
}
