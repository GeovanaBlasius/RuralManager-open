package br.com.ruralmanager.producao;

import br.com.ruralmanager.auditoria.Auditoria;
import br.com.ruralmanager.auditoria.EventoAuditoria;
import br.com.ruralmanager.comum.Datas;
import br.com.ruralmanager.comum.RecursoNaoEncontradoException;
import br.com.ruralmanager.comum.RegraDeNegocioException;
import br.com.ruralmanager.produtor.ProdutorRepository;
import br.com.ruralmanager.producao.ProducaoDtos.SafraRequest;
import br.com.ruralmanager.producao.ProducaoDtos.SafraResponse;
import br.com.ruralmanager.seguranca.ContextoUsuario;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SafraServico {

    private final SafraRepository safras;
    private final ProdutorRepository produtores;
    private final CulturaRepository culturas;
    private final GastoRepository gastos;
    private final ContextoUsuario contexto;
    private final Datas datas;
    private final ExclusaoEmCascata cascata;
    private final Auditoria auditoria;

    public SafraServico(SafraRepository safras, ProdutorRepository produtores, CulturaRepository culturas,
                        GastoRepository gastos, ContextoUsuario contexto, Datas datas, ExclusaoEmCascata cascata, Auditoria auditoria) {
        this.auditoria = auditoria;
        this.cascata = cascata;
        this.safras = safras;
        this.produtores = produtores;
        this.culturas = culturas;
        this.gastos = gastos;
        this.contexto = contexto;
        this.datas = datas;
    }

    /** Busca a safra garantindo que e do produtor logado; reutilizado pelos outros servicos. */
    public Safra buscar(Long id) {
        return safras.findByIdAndPropriedadeId(id, contexto.propriedadeId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Safra"));
    }

    @Transactional(readOnly = true)
    public List<SafraResponse> listar() {
        return safras.findByPropriedadeIdOrderByAnoInicioDesc(contexto.propriedadeId())
                .stream().map(SafraResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public SafraResponse obter(Long id) {
        return SafraResponse.de(buscar(id));
    }

    @Transactional
    public SafraResponse criar(SafraRequest req) {
        contexto.exigirLancar();
        Long pid = contexto.propriedadeId();
        validarPeriodo(req.anoInicio(), req.anoFim());
        if (safras.existsByPropriedadeIdAndAnoInicioAndAnoFim(pid, req.anoInicio().shortValue(), req.anoFim().shortValue())) {
            throw new RegraDeNegocioException("Você já cadastrou a safra " + Safra.rotulo(req.anoInicio(), req.anoFim()) + ".");
        }
        Safra s = new Safra(produtores.getReferenceById(contexto.acessoAtual().produtorId()), pid,
                req.anoInicio(), req.anoFim(), null);
        s.setDescricao(req.descricao());
        s.setNome(req.nome());
        return SafraResponse.de(safras.save(s));
    }

    @Transactional
    public SafraResponse atualizar(Long id, SafraRequest req) {
        contexto.exigirEditar();
        Safra s = buscar(id);
        boolean periodoMudou = s.getAnoInicio() != req.anoInicio() || s.getAnoFim() != req.anoFim();
        if (periodoMudou) {
            validarPeriodo(req.anoInicio(), req.anoFim());
            // Mudar o periodo com lavouras lancadas poderia deixar plantios fora da safra.
            if (culturas.existsBySafraId(id)) {
                throw new RegraDeNegocioException(
                        "Não é possível mudar o período de uma safra que já tem lavouras. Crie outra safra.");
            }
            if (safras.existsByPropriedadeIdAndAnoInicioAndAnoFimAndIdNot(s.getPropriedadeId(),
                    req.anoInicio().shortValue(), req.anoFim().shortValue(), id)) {
                throw new RegraDeNegocioException("Você já cadastrou a safra " + Safra.rotulo(req.anoInicio(), req.anoFim()) + ".");
            }
            s.definirPeriodo(req.anoInicio(), req.anoFim());
        }
        s.setDescricao(req.descricao());
        s.setNome(req.nome());
        return SafraResponse.de(s);
    }

    @Transactional
    public void excluir(Long id) {
        contexto.exigirTitular();
        buscar(id);
        cascata.excluirSafra(id);
        auditoria.registrar(EventoAuditoria.SAFRA_EXCLUIDA, contexto.atual().id(), contexto.produtorId(), "safra:" + id);
    }

    /** O que vai junto se a safra for excluida, para o aviso antes de confirmar. */
    @Transactional(readOnly = true)
    public ExclusaoEmCascata.Contagem previaExclusao(Long id) {
        buscar(id);
        return cascata.contarSafra(id);
    }

    private void validarPeriodo(Integer inicio, Integer fim) {
        if (inicio < 1900) {
            throw new RegraDeNegocioException("O ano de início deve ser 1900 ou posterior.");
        }
        if (fim < inicio || fim > inicio + 1) {
            throw new RegraDeNegocioException("O ano de fim deve ser o mesmo ano de início ou o seguinte.");
        }
        if (inicio > datas.hoje().getYear() + 1) {
            throw new RegraDeNegocioException("A safra não pode começar mais de um ano à frente.");
        }
    }
}
