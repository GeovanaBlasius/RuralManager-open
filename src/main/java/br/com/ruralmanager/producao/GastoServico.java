package br.com.ruralmanager.producao;

import br.com.ruralmanager.auditoria.Auditoria;
import br.com.ruralmanager.auditoria.EventoAuditoria;
import br.com.ruralmanager.catalogo.CategoriaGasto;
import br.com.ruralmanager.catalogo.CategoriaGastoRepository;
import br.com.ruralmanager.comum.Datas;
import br.com.ruralmanager.comum.Pagina;
import br.com.ruralmanager.comum.RecursoNaoEncontradoException;
import br.com.ruralmanager.comum.RegraDeNegocioException;
import br.com.ruralmanager.producao.ProducaoDtos.GastoRequest;
import br.com.ruralmanager.producao.ProducaoDtos.GastoResponse;
import br.com.ruralmanager.seguranca.ContextoUsuario;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Todo gasto pertence a uma safra; lavoura e colheita sao opcionais. Como o banco
 * usa chaves simples, e este servico que garante a coerencia entre os tres vinculos.
 */
@Service
public class GastoServico {

    private final GastoRepository gastos;
    private final SafraServico safras;
    private final CulturaServico culturas;
    private final ColheitaServico colheitas;
    private final CategoriaGastoRepository categorias;
    private final ContextoUsuario contexto;
    private final Datas datas;
    private final Auditoria auditoria;

    public GastoServico(GastoRepository gastos, SafraServico safras, CulturaServico culturas,
                        ColheitaServico colheitas, CategoriaGastoRepository categorias,
                        ContextoUsuario contexto, Datas datas, Auditoria auditoria) {
        this.auditoria = auditoria;
        this.gastos = gastos;
        this.safras = safras;
        this.culturas = culturas;
        this.colheitas = colheitas;
        this.categorias = categorias;
        this.contexto = contexto;
        this.datas = datas;
    }

    private Gasto buscar(Long id) {
        return gastos.findByIdAndSafra_PropriedadeId(id, contexto.propriedadeId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Gasto"));
    }

    @Transactional(readOnly = true)
    public Pagina<GastoResponse> listar(Long safraId, Pageable pageable) {
        contexto.exigirVerValores();
        Long pid = contexto.propriedadeId();
        var pagina = safraId == null
                ? gastos.findBySafra_PropriedadeIdOrderByDataGastoDesc(pid, pageable)
                : gastos.findBySafraIdAndSafra_PropriedadeIdOrderByDataGastoDesc(safraId, pid, pageable);
        return Pagina.de(pagina, GastoResponse::de);
    }

    @Transactional(readOnly = true)
    public GastoResponse obter(Long id) {
        contexto.exigirVerValores();
        return GastoResponse.de(buscar(id));
    }

    @Transactional
    public GastoResponse criar(GastoRequest req) {
        contexto.exigirLancar();
        return criar(req, null);
    }

    /** Com chaveEnvio (lancamento feito sem internet), um reenvio devolve o gasto ja salvo. */
    @Transactional
    public GastoResponse criar(GastoRequest req, UUID chaveEnvio) {
        contexto.exigirLancar();
        if (chaveEnvio != null) {
            var ja = gastos.findByChaveEnvioAndSafra_PropriedadeId(chaveEnvio, contexto.propriedadeId());
            if (ja.isPresent()) return GastoResponse.de(ja.get());
        }
        Safra safra = safras.buscar(req.safraId());
        Vinculos v = vinculos(safra, req);
        validarData(safra, req);
        CategoriaGasto cat = categoria(req.categoriaGastoId());
        Gasto g = new Gasto(safra, v.cultura(), v.colheita(), cat,
                descricaoOuCategoria(req.descricao(), cat), req.valor(), req.dataGasto());
        g.setChaveEnvio(chaveEnvio);
        return GastoResponse.de(gastos.save(g));
    }

    @Transactional
    public GastoResponse atualizar(Long id, GastoRequest req) {
        contexto.exigirEditar();
        Gasto g = buscar(id);
        if (!g.getSafra().getId().equals(req.safraId())) {
            throw new RegraDeNegocioException("Não é possível mover o gasto para outra safra.");
        }
        Vinculos v = vinculos(g.getSafra(), req);
        validarData(g.getSafra(), req);
        g.setCultura(v.cultura());
        g.setColheita(v.colheita());
        CategoriaGasto cat = categoria(req.categoriaGastoId());
        g.setCategoria(cat);
        g.setDescricao(descricaoOuCategoria(req.descricao(), cat));
        g.setValor(req.valor());
        g.setDataGasto(req.dataGasto());
        return GastoResponse.de(g);
    }

    @Transactional
    public void excluir(Long id) {
        contexto.exigirEditar();
        gastos.delete(buscar(id));
        auditoria.registrar(EventoAuditoria.GASTO_EXCLUIDO, contexto.atual().id(), contexto.produtorId(), "gasto:" + id);
    }

    // ---------- apoio ----------

    private record Vinculos(Cultura cultura, Colheita colheita) {
    }

    /**
     * Regras de coerencia:
     *  - a lavoura, se informada, e da mesma safra do gasto;
     *  - a colheita, se informada, e da lavoura informada (ou, se nao houver lavoura, define a lavoura).
     */
    private Vinculos vinculos(Safra safra, GastoRequest req) {
        Cultura cultura = null;
        Colheita colheita = null;
        if (req.culturaId() != null) {
            cultura = culturas.buscar(req.culturaId());
            if (!cultura.getSafra().getId().equals(safra.getId())) {
                throw new RegraDeNegocioException("A lavoura informada não pertence à safra do gasto.");
            }
        }
        if (req.colheitaId() != null) {
            colheita = colheitas.buscar(req.colheitaId());
            Cultura daColheita = colheita.getCultura();
            if (cultura == null) {
                cultura = daColheita;
                if (!cultura.getSafra().getId().equals(safra.getId())) {
                    throw new RegraDeNegocioException("A colheita informada não pertence à safra do gasto.");
                }
            } else if (!daColheita.getId().equals(cultura.getId())) {
                throw new RegraDeNegocioException("A colheita informada não pertence à lavoura do gasto.");
            }
        }
        return new Vinculos(cultura, colheita);
    }

    /** A descricao e opcional: em branco, o gasto fica com o nome da categoria (ex.: "Combustível"). */
    static String descricaoOuCategoria(String descricao, CategoriaGasto categoria) {
        return descricao == null || descricao.isBlank() ? categoria.getNome() : descricao.trim();
    }

    private CategoriaGasto categoria(Long id) {
        return categorias.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Categoria de gasto"));
    }

    private void validarData(Safra safra, GastoRequest req) {
        datas.naoFutura(req.dataGasto(), "A data do gasto");
        // Insumos sao comprados antes do plantio e contas fecham depois da colheita: tolera um ano para cada lado.
        int ano = req.dataGasto().getYear();
        if (ano < safra.getAnoInicio() - 1 || ano > safra.getAnoFim() + 1) {
            throw new RegraDeNegocioException("A data do gasto esta muito distante da safra " + safra.getRotulo() + ".");
        }
    }
}
