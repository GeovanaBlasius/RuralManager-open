package br.com.ruralmanager.producao;

import br.com.ruralmanager.auditoria.Auditoria;
import br.com.ruralmanager.auditoria.EventoAuditoria;
import br.com.ruralmanager.catalogo.Destino;
import br.com.ruralmanager.catalogo.DestinoRepository;
import br.com.ruralmanager.comercial.ItemFaturaRepository;
import br.com.ruralmanager.comum.Datas;
import br.com.ruralmanager.comum.Pagina;
import br.com.ruralmanager.comum.RecursoNaoEncontradoException;
import br.com.ruralmanager.comum.RegraDeNegocioException;
import br.com.ruralmanager.producao.ProducaoDtos.SaidaRequest;
import br.com.ruralmanager.producao.ProducaoDtos.SaidaResponse;
import br.com.ruralmanager.seguranca.ContextoUsuario;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Producao que sai do estoque sem ser venda: consumo, semente, ração, perda, doacao. */
@Service
public class SaidaServico {

    private final SaidaRepository saidas;
    private final ColheitaServico colheitas;
    private final DestinoRepository destinos;
    private final ItemFaturaRepository itens;
    private final ContextoUsuario contexto;
    private final Datas datas;
    private final Auditoria auditoria;

    public SaidaServico(SaidaRepository saidas, ColheitaServico colheitas, DestinoRepository destinos,
                        ItemFaturaRepository itens, ContextoUsuario contexto, Datas datas, Auditoria auditoria) {
        this.auditoria = auditoria;
        this.saidas = saidas;
        this.colheitas = colheitas;
        this.destinos = destinos;
        this.itens = itens;
        this.contexto = contexto;
        this.datas = datas;
    }

    private Saida buscar(Long id) {
        return saidas.findByIdAndColheita_Cultura_Safra_PropriedadeId(id, contexto.propriedadeId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Saída"));
    }

    @Transactional(readOnly = true)
    public Pagina<SaidaResponse> listar(Pageable pageable) {
        return Pagina.de(saidas.findByColheita_Cultura_Safra_PropriedadeIdOrderByDataSaidaDesc(
                contexto.propriedadeId(), pageable), SaidaResponse::de);
    }

    @Transactional(readOnly = true)
    public SaidaResponse obter(Long id) {
        return SaidaResponse.de(buscar(id));
    }

    @Transactional
    public SaidaResponse criar(SaidaRequest req) {
        contexto.exigirLancar();
        return criar(req, null);
    }

    /** Com chaveEnvio (lancamento feito sem internet), um reenvio devolve a saida ja salva. */
    @Transactional
    public SaidaResponse criar(SaidaRequest req, UUID chaveEnvio) {
        contexto.exigirLancar();
        if (chaveEnvio != null) {
            var ja = saidas.findByChaveEnvioAndColheita_Cultura_Safra_PropriedadeId(chaveEnvio, contexto.propriedadeId());
            if (ja.isPresent()) return SaidaResponse.de(ja.get());
        }
        Colheita colheita = colheitas.buscarTravando(req.colheitaId());
        Destino destino = destino(req.destinoId());
        validar(colheita, req);
        BigDecimal outros = itens.totalVendido(colheita.getId()).add(saidas.totalDestinado(colheita.getId()));
        exigirEstoque(colheita, outros, req.quantidade());
        Saida nova = new Saida(colheita, destino, req.quantidade(), req.dataSaida(), req.observacao());
        nova.setChaveEnvio(chaveEnvio);
        return SaidaResponse.de(saidas.save(nova));
    }

    @Transactional
    public SaidaResponse atualizar(Long id, SaidaRequest req) {
        contexto.exigirEditar();
        Saida s = buscar(id);
        if (!s.getColheita().getId().equals(req.colheitaId())) {
            throw new RegraDeNegocioException("Não é possível mover a saída para outra colheita.");
        }
        Colheita colheita = colheitas.buscarTravando(req.colheitaId());
        validar(colheita, req);
        // O estoque disponivel desconta tudo, menos esta mesma saida (que esta sendo reescrita).
        BigDecimal outros = itens.totalVendido(colheita.getId())
                .add(saidas.totalDestinadoExceto(colheita.getId(), id));
        exigirEstoque(colheita, outros, req.quantidade());
        s.setDestino(destino(req.destinoId()));
        s.setQuantidade(req.quantidade());
        s.setDataSaida(req.dataSaida());
        s.setObservacao(req.observacao());
        return SaidaResponse.de(s);
    }

    @Transactional
    public void excluir(Long id) {
        contexto.exigirEditar();
        Saida s = buscar(id);
        colheitas.buscarTravando(s.getColheita().getId());
        saidas.delete(s);
        auditoria.registrar(EventoAuditoria.SAIDA_EXCLUIDA, contexto.atual().id(), contexto.produtorId(), "saida:" + id);
    }

    // ---------- apoio ----------

    private Destino destino(Long id) {
        return destinos.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Destino"));
    }

    private void validar(Colheita colheita, SaidaRequest req) {
        datas.naoFutura(req.dataSaida(), "A data da saída");
        if (req.dataSaida().isBefore(colheita.getDataColheita())) {
            throw new RegraDeNegocioException("A saída não pode ser anterior à colheita ("
                    + colheita.getDataColheita() + ").");
        }
    }

    private void exigirEstoque(Colheita colheita, BigDecimal jaComprometido, BigDecimal pedido) {
        BigDecimal disponivel = colheita.getQuantidade().subtract(jaComprometido);
        if (pedido.compareTo(disponivel) > 0) {
            throw new RegraDeNegocioException("Estoque insuficiente: restam "
                    + disponivel.stripTrailingZeros().toPlainString() + " "
                    + colheita.getUnidadeMedida().getSigla() + " nesta colheita.");
        }
    }
}
