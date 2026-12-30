package br.com.ruralmanager.propriedade;

import br.com.ruralmanager.propriedade.PropriedadeDtos.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Propriedades da conta: listar as que a pessoa pode usar, criar, editar, padrao e excluir (titular). */
@RestController
@RequestMapping("/api/propriedades")
public class PropriedadeController {

    private final PropriedadeServico servico;

    public PropriedadeController(PropriedadeServico servico) {
        this.servico = servico;
    }

    @GetMapping
    public List<PropriedadeResponse> listar() {
        return servico.minhas();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PropriedadeResponse criar(@Valid @RequestBody PropriedadeRequest req) {
        return servico.criar(req);
    }

    @PutMapping("/{id}")
    public PropriedadeResponse atualizar(@PathVariable Long id, @Valid @RequestBody PropriedadeRequest req) {
        return servico.atualizar(id, req);
    }

    @PutMapping("/{id}/padrao")
    public PropriedadeResponse padrao(@PathVariable Long id) {
        return servico.tornarPadrao(id);
    }

    @GetMapping("/{id}/exclusao")
    public PreviaExclusao previaExclusao(@PathVariable Long id) {
        return servico.previaExclusao(id);
    }

    @PostMapping("/{id}/excluir")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id, @Valid @RequestBody ExcluirRequest req) {
        servico.excluir(id, req.senha());
    }
}
