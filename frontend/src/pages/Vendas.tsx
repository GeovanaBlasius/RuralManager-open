import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api, ApiError } from '../api/client';
import { useAuth } from '../auth';
import { usePropriedade } from '../propriedade';
import { podeExcluirVendaOuSafra } from '../resources/permissoes';
import type { Pagina, Venda } from '../api/types';
import { dataBr, hojeIso, lerDecimal, moeda, numero } from '../lib/formato';
import { useAvisar } from '../ui/Toast';
import { SelecaoBusca } from '../ui/SelecaoBusca';
import { FormularioRecurso } from '../resources/CrudPagina';
import { clientes as recursoClientes } from '../resources/definicoes';
import { CampoForm, CartaoVazio, Carregando, Folha, Icones, MensagemErro } from '../ui/componentes';

interface ItemForm { colheitaId: string; quantidade: string; precoUnitario: string }
const itemVazio = (): ItemForm => ({ colheitaId: '', quantidade: '', precoUnitario: '' });
/** O que o seletor sabe da colheita escolhida: unidade e quanto ainda resta. */
interface InfoColheita { sigla: string; estoque: number }
const txt = (n: number) => String(n).replace('.', ',');

export function Vendas() {
  const { permissoes } = usePropriedade();
  const [params, setParams] = useSearchParams();
  const [pagina, setPagina] = useState(0);
  const [aberto, setAberto] = useState<{ venda?: Venda } | null>(params.get('novo') === '1' && permissoes.lancar ? {} : null);

  const q = useQuery({
    queryKey: ['vendas', pagina],
    // Vendas mostram valores: sem essa permissao, a lista nem e pedida.
    enabled: permissoes.verValores,
    queryFn: () => api.get<Pagina<Venda>>(`/api/vendas?pagina=${pagina}&tamanho=20`),
  });

  function fechar() {
    setAberto(null);
    if (params.has('novo')) { params.delete('novo'); setParams(params, { replace: true }); }
  }

  return (
    <>
      <div className="cabecalho-pagina">
        <h1>Vendas</h1>
        {permissoes.lancar && <button className="btn" type="button" onClick={() => setAberto({})}>+ Nova venda</button>}
      </div>
      {!permissoes.verValores && (
        <p className="aviso" role="status">
          O titular não liberou ver os valores nesta propriedade, então a lista de vendas fica escondida.
          {permissoes.lancar ? ' Você pode registrar vendas normalmente.' : ''}
        </p>
      )}
      {q.isLoading && <Carregando />}
      <MensagemErro erro={q.error} />
      {q.data && q.data.total > 0 && <p className="resumo-lista">{q.data.total} {q.data.total === 1 ? 'venda' : 'vendas'}</p>}
      {q.data && q.data.itens.length === 0 && (
        <CartaoVazio icone={Icones.venda} texto="Nenhuma venda ainda. Ao vender, o estoque baixa sozinho."
          botao={permissoes.lancar ? 'Registrar venda' : undefined} aoTocar={() => setAberto({})} />
      )}
      <div className="lista">
        {q.data?.itens.map((v) => (
          <button key={v.id} type="button" className="item" onClick={() => permissoes.editar && setAberto({ venda: v })}>
            <span className="icone-linha">{Icones.venda}</span>
            <div className="corpo">
              <div className="titulo">{v.clienteNome}</div>
              <div className="sub">{dataBr(v.dataCompra)}</div>
              <div className="detalhes">
                {v.itens.map((i) => <span key={i.id}>{i.produtoNome} {txt(i.quantidade)} {i.unidadeSigla}</span>)}
              </div>
            </div>
            <div className="destaque">{moeda(v.total)}</div>
          </button>
        ))}
      </div>
      {q.data && q.data.totalPaginas > 1 && (
        <div className="paginacao">
          <button className="btn secundario pequeno" type="button" disabled={pagina === 0} onClick={() => setPagina(pagina - 1)}>← Anteriores</button>
          <span>Página {pagina + 1} de {q.data.totalPaginas}</span>
          <button className="btn secundario pequeno" type="button" disabled={pagina + 1 >= q.data.totalPaginas} onClick={() => setPagina(pagina + 1)}>Próximas →</button>
        </div>
      )}
      {aberto && <FormularioVenda venda={aberto.venda} aoFechar={fechar} />}
    </>
  );
}

function FormularioVenda({ venda, aoFechar }: { venda?: Venda; aoFechar: () => void }) {
  const qc = useQueryClient();
  const { sessao } = useAuth();
  // Excluir venda e so do titular; o servidor tambem recusa o operador.
  const podeExcluir = podeExcluirVendaOuSafra(sessao?.usuario.perfil);
  const editando = venda !== undefined;

  const [clienteId, setClienteId] = useState(venda ? String(venda.clienteId) : '');
  const [data, setData] = useState(venda?.dataCompra ?? hojeIso());
  const [itens, setItens] = useState<ItemForm[]>(
    venda ? venda.itens.map((i) => ({ colheitaId: String(i.colheitaId), quantidade: txt(i.quantidade), precoUnitario: txt(i.precoUnitario) })) : [itemVazio()],
  );
  const [confirmando, setConfirmando] = useState(false);
  const [erroLocal, setErroLocal] = useState('');
  const [criandoCliente, setCriandoCliente] = useState(false);
  const [tocado, setTocado] = useState(false);
  const [infos, setInfos] = useState<Record<number, InfoColheita | undefined>>({});
  const avisar = useAvisar();

  const total = itens.reduce((s, i) => s + (lerDecimal(i.quantidade) ?? 0) * (lerDecimal(i.precoUnitario) ?? 0), 0);

  const salvar = useMutation({
    mutationFn: () => {
      const corpo = {
        clienteId: Number(clienteId),
        dataCompra: data,
        itens: itens.map((i) => ({ colheitaId: Number(i.colheitaId), quantidade: lerDecimal(i.quantidade), precoUnitario: lerDecimal(i.precoUnitario) })),
      };
      return editando ? api.put(`/api/vendas/${venda.id}`, corpo) : api.post('/api/vendas', corpo);
    },
    onSuccess: async () => { avisar(editando ? 'Venda atualizada.' : 'Venda salva. O estoque já foi baixado.'); await qc.invalidateQueries(); aoFechar(); },
  });
  const excluir = useMutation({
    mutationFn: () => api.del(`/api/vendas/${venda?.id}`),
    onSuccess: async () => { avisar('Venda excluída. A quantidade voltou para o estoque.'); await qc.invalidateQueries(); aoFechar(); },
  });

  const mudaItem = (k: number, campo: keyof ItemForm, valor: string) => {
    setTocado(true);
    setItens((l) => l.map((it, n) => (n === k ? { ...it, [campo]: valor } : it)));
  };

  function enviar(e: FormEvent) {
    e.preventDefault();
    setErroLocal('');
    if (!clienteId) return setErroLocal('Escolha o cliente.');
    for (const i of itens) {
      if (!i.colheitaId || !lerDecimal(i.quantidade) || !lerDecimal(i.precoUnitario)) {
        return setErroLocal('Preencha colheita, quantidade e preço de todos os itens.');
      }
    }
    salvar.mutate();
  }

  const erroServidor = salvar.error instanceof ApiError ? salvar.error.campos : {};

  return (
    <Folha titulo={editando ? 'Editar venda' : 'Nova venda'} aoFechar={aoFechar} sujo={tocado}>
      <form onSubmit={enviar} noValidate>
        <CampoForm id="cliente" rotulo="Cliente" erro={erroServidor.clienteId}>
          <div className="selecao-com-criar">
            <SelecaoBusca id="cliente" fonte="clientes" valor={clienteId} desabilitado={editando} obrigatorio
              aoMudar={(v) => { setTocado(true); setClienteId(v); }} />
            {!editando && (
              <button type="button" className="btn secundario pequeno" onClick={() => setCriandoCliente(true)} aria-label="Cadastrar novo cliente">+ Novo</button>
            )}
          </div>
        </CampoForm>
        {criandoCliente && (
          <FormularioRecurso
            recurso={recursoClientes}
            aninhado
            aoFechar={() => setCriandoCliente(false)}
            aoCriar={(novoId) => { setClienteId(String(novoId)); setCriandoCliente(false); }}
          />
        )}
        <CampoForm id="data" rotulo="Data da venda" erro={erroServidor.dataCompra}>
          <input id="data" type="date" value={data} onChange={(e) => { setTocado(true); setData(e.target.value); }} />
        </CampoForm>

        <h3 style={{ margin: '4px 0 10px' }}>Itens</h3>
        {itens.map((it, k) => {
          const info = infos[k];
          const qtd = lerDecimal(it.quantidade) ?? 0;
          const preco = lerDecimal(it.precoUnitario) ?? 0;
          // Na edicao, o que ja estava nesta venda volta para o estoque disponivel.
          const jaNaVenda = venda?.itens.find((i) => String(i.colheitaId) === it.colheitaId)?.quantidade ?? 0;
          const disponivel = info ? info.estoque + jaNaVenda : undefined;
          const passou = disponivel !== undefined && qtd > disponivel;
          return (
          <div className="linha-item-venda" key={k}>
            <CampoForm id={`col-${k}`} rotulo="Colheita">
              {/* A venda vem depois da colheita: aqui so se escolhe uma colheita que ja existe. */}
              <SelecaoBusca id={`col-${k}`} fonte="colheitas" valor={it.colheitaId} obrigatorio
                aoMudar={(v) => mudaItem(k, 'colheitaId', v)}
                aoEscolher={(o) => setInfos((m) => ({
                  ...m,
                  [k]: o?.dados ? { sigla: o.dados.unidadeSigla ?? '', estoque: Number(o.dados.estoque ?? 0) } : undefined,
                }))} />
            </CampoForm>
            <div className="campos-lado">
              <CampoForm id={`qtd-${k}`} rotulo={info?.sigla ? `Quantidade (${info.sigla})` : 'Quantidade'}
                dica={disponivel !== undefined && !passou ? `Disponível: ${numero(disponivel)} ${info?.sigla ?? ''}` : undefined}
                erro={passou ? `Só tem ${numero(disponivel ?? 0)} ${info?.sigla ?? ''} nesta colheita.` : undefined}>
                <input id={`qtd-${k}`} inputMode="decimal" value={it.quantidade} onChange={(e) => mudaItem(k, 'quantidade', e.target.value)} />
              </CampoForm>
              <CampoForm id={`preco-${k}`} rotulo={info?.sigla ? `Preço por ${info.sigla} (R$)` : 'Preço por unidade (R$)'}>
                <input id={`preco-${k}`} inputMode="decimal" value={it.precoUnitario} onChange={(e) => mudaItem(k, 'precoUnitario', e.target.value)} />
              </CampoForm>
            </div>
            {qtd > 0 && preco > 0 && <p className="resumo-lista" style={{ margin: '0 0 10px' }}>Subtotal: {moeda(qtd * preco)}</p>}
            {itens.length > 1 && (
              <button type="button" className="btn perigo pequeno" onClick={() => {
                setItens((l) => l.filter((_, n) => n !== k));
                setInfos((m) => { const novo: Record<number, InfoColheita | undefined> = {}; for (const [i, v] of Object.entries(m)) { const n = Number(i); if (n < k) novo[n] = v; else if (n > k) novo[n - 1] = v; } return novo; });
              }}>Remover item</button>
            )}
          </div>
          );
        })}
        <button type="button" className="btn secundario pequeno" onClick={() => { setTocado(true); setItens((l) => [...l, itemVazio()]); }}>+ Adicionar item</button>

        <p style={{ margin: '16px 0', fontWeight: 700 }}>Total: {moeda(total)}</p>
        {erroLocal && <div className="aviso erro" role="alert">{erroLocal}</div>}
        <MensagemErro erro={salvar.error ?? excluir.error} />
        <div className="acoes">
          <button className="btn cheio" type="submit" disabled={salvar.isPending}>{salvar.isPending ? 'Salvando…' : 'Salvar venda'}</button>
          {editando && !confirmando && podeExcluir && <button className="btn perigo cheio" type="button" onClick={() => setConfirmando(true)}>Excluir venda</button>}
          {editando && !podeExcluir && <p className="dica-titular">Só o titular da conta pode excluir esta venda.</p>}
          {editando && confirmando && (
            <button className="btn perigo cheio" type="button" disabled={excluir.isPending} onClick={() => excluir.mutate()}>
              Toque de novo para confirmar a exclusão
            </button>
          )}
        </div>
      </form>
    </Folha>
  );
}
