package br.com.ruralmanager.comercial;

import br.com.ruralmanager.auditoria.Auditoria;
import br.com.ruralmanager.auditoria.EventoAuditoria;
import br.com.ruralmanager.comercial.ComercialDtos.ClienteRequest;
import br.com.ruralmanager.comercial.ComercialDtos.ClienteResponse;
import br.com.ruralmanager.comum.Documentos;
import br.com.ruralmanager.comum.Pagina;
import br.com.ruralmanager.comum.RecursoNaoEncontradoException;
import br.com.ruralmanager.comum.RegraDeNegocioException;
import br.com.ruralmanager.produtor.ProdutorRepository;
import br.com.ruralmanager.seguranca.ContextoUsuario;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClienteServico {

    private final ClienteRepository clientes;
    private final FaturaRepository faturas;
    private final ProdutorRepository produtores;
    private final ContextoUsuario contexto;
    private final Auditoria auditoria;

    public ClienteServico(ClienteRepository clientes, FaturaRepository faturas, ProdutorRepository produtores,
                          ContextoUsuario contexto, Auditoria auditoria) {
        this.auditoria = auditoria;
        this.clientes = clientes;
        this.faturas = faturas;
        this.produtores = produtores;
        this.contexto = contexto;
    }

    public Cliente buscar(Long id) {
        return clientes.findByIdAndPropriedadeId(id, contexto.propriedadeId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente"));
    }

    @Transactional(readOnly = true)
    public Pagina<ClienteResponse> listar(String busca, Pageable pageable) {
        if (busca != null && !busca.isBlank()) {
            return Pagina.de(clientes.findByPropriedadeIdAndNomeContainingIgnoreCaseOrderByNome(
                    contexto.propriedadeId(), busca.trim(), pageable), ClienteResponse::de);
        }
        return Pagina.de(clientes.findByPropriedadeIdOrderByNome(contexto.propriedadeId(), pageable), ClienteResponse::de);
    }

    @Transactional(readOnly = true)
    public ClienteResponse obter(Long id) {
        return ClienteResponse.de(buscar(id));
    }

    @Transactional
    public ClienteResponse criar(ClienteRequest req) {
        contexto.exigirLancar();
        Long pid = contexto.propriedadeId();
        String doc = documento(req);
        if (clientes.existsByPropriedadeIdAndCpfCnpj(pid, doc)) {
            throw new RegraDeNegocioException("Você já cadastrou um cliente com este documento.");
        }
        Cliente c = new Cliente(produtores.getReferenceById(contexto.acessoAtual().produtorId()), pid, req.nome(), doc);
        c.setTelefone(req.telefone());
        c.setEndereco(req.endereco());
        return ClienteResponse.de(clientes.save(c));
    }

    @Transactional
    public ClienteResponse atualizar(Long id, ClienteRequest req) {
        contexto.exigirEditar();
        Cliente c = buscar(id);
        String doc = documento(req);
        if (clientes.existsByPropriedadeIdAndCpfCnpjAndIdNot(c.getPropriedadeId(), doc, id)) {
            throw new RegraDeNegocioException("Você já cadastrou um cliente com este documento.");
        }
        c.setNome(req.nome());
        c.setCpfCnpj(doc);
        c.setTelefone(req.telefone());
        c.setEndereco(req.endereco());
        return ClienteResponse.de(c);
    }

    @Transactional
    public void excluir(Long id) {
        contexto.exigirTitular();
        Cliente c = buscar(id);
        if (faturas.existsByClienteId(id)) {
            throw new RegraDeNegocioException("Este cliente tem vendas registradas e não pode ser excluído.");
        }
        clientes.delete(c);
        auditoria.registrar(EventoAuditoria.CLIENTE_EXCLUIDO, contexto.atual().id(), contexto.produtorId(), "cliente:" + id);
    }

    private String documento(ClienteRequest req) {
        String doc = Documentos.somenteDigitos(req.cpfCnpj());
        if (!Documentos.cpfOuCnpjValido(doc)) {
            throw new RegraDeNegocioException("CPF ou CNPJ inválido.");
        }
        return doc;
    }
}
