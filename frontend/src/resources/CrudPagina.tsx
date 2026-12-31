import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useEffect, useState, type FormEvent } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api, ApiError } from '../api/client';
import type { Pagina } from '../api/types';
import { CampoForm, CartaoVazio, Carregando, Folha, MensagemErro, Vazio } from '../ui/componentes';
import { useAuth } from '../auth';
import { usePropriedade } from '../propriedade';
import { podeExcluir } from './permissoes';
import { oQueVaiJunto, type PreviaExclusao } from '../lib/exclusao';
import { cofreDoAparelho } from '../lib/cofre';
import { ehBuscavel, useOpcoes, type FonteBuscavel } from '../lib/fontes';
import { enfileirar, RECURSOS_NA_FILA } from '../lib/filaOffline';
import { SelecaoBusca } from '../ui/SelecaoBusca';
import { useAvisar } from '../ui/Toast';
import { lembrarEscolhas, valoresSugeridos } from '../lib/ultimaEscolha';
import type { Campo, Recurso, Valores } from './tipos';

interface Props<T extends { id: number }> {
  recurso: Recurso<T>;
  /** Se falso, esconde editar/excluir (ex.: perfil sem permissao). */
  podeEditar?: boolean;
  /** Se falso, esconde o botao de criar. Por padrao, igual a podeEditar. */
  podeCriar?: boolean;
}

export function CrudPagina<T extends { id: number }>({ recurso, podeEditar: podeEditarTela = true, podeCriar }: Props<T>) {
  // O que o titular liberou nesta propriedade: a tela esconde os botoes, e o servidor recusa de qualquer jeito.
  const { permissoes } = usePropriedade();
  const ehDaPropriedade = !['suporte'].includes(recurso.chave);
  const podeEditar = podeEditarTela && (!ehDaPropriedade || permissoes.editar);
  const criar = (podeCriar ?? podeEditarTela) && (!ehDaPropriedade || permissoes.lancar);
  // Gastos mostram valores: sem essa permissao, a lista nem e pedida.
  const semValores = recurso.chave === 'gastos' && !permissoes.verValores;
  const [params, setParams] = useSearchParams();
  const [pagina, setPagina] = useState(0);
  // O filtro pode vir no endereco (ex.: /gastos?safraId=7, vindo da tela da safra).
  const [filtro, setFiltro] = useState(() => (recurso.filtro ? params.get(recurso.filtro.parametro) ?? '' : ''));
  const [texto, setTexto] = useState('');
  const [busca, setBusca] = useState('');
  useEffect(() => {
    const t = setTimeout(() => { setBusca(texto.trim()); setPagina(0); }, 300);
    return () => clearTimeout(t);
  }, [texto]);
  const { sessao } = useAuth();
  const { atual: propriedadeAtual } = usePropriedade();
  const [aberto, setAberto] = useState<{ registro?: T } | null>(
    params.get('novo') === '1' && criar ? {} : null,
  );

  const filtroOpcoes = useOpcoes(recurso.filtro?.fonte ?? 'safras');

  const consulta = useQuery({
    queryKey: [recurso.chave, pagina, filtro, busca],
    enabled: !semValores,
    queryFn: async () => {
      const q = new URLSearchParams();
      if (recurso.paginado) {
        q.set('pagina', String(pagina));
        q.set('tamanho', '20');
      }
      if (recurso.filtro && filtro) q.set(recurso.filtro.parametro, filtro);
      if (recurso.busca && busca) q.set('busca', busca);
      const texto = q.toString();
      const r = await api.get<T[] | Pagina<T>>(`${recurso.caminho}${texto ? `?${texto}` : ''}`);
      return Array.isArray(r) ? { itens: r, totalPaginas: 1, total: r.length } : r;
    },
  });

  function fechar() {
    setAberto(null);
    if (params.has('novo')) {
      params.delete('novo');
      setParams(params, { replace: true });
    }
  }

  const itens = consulta.data?.itens ?? [];
  const total = consulta.data?.total ?? 0;
  const filtrando = !!filtro || !!busca;
  // Formulario novo ja vem com a safra do filtro da tela ou a ultima usada neste aparelho.
  const sugeridos = sessao
    ? valoresSugeridos(window.localStorage, sessao.usuario.id, recurso.campos.map((c) => c.nome),
      recurso.filtro ? { parametro: recurso.filtro.parametro, valor: filtro } : undefined, propriedadeAtual?.id)
    : {};
  const novo = `${recurso.feminino ? 'Nova' : 'Novo'}`;

  return (
    <>
      <div className="cabecalho-pagina">
        <h1>{recurso.titulo}</h1>
        {criar && (
          <button className="btn" type="button" onClick={() => setAberto({})}>
            + {novo}
          </button>
        )}
      </div>

      {semValores && (
        <p className="aviso" role="status">
          O titular não liberou ver os valores nesta propriedade, então a lista de gastos fica escondida.
          {criar ? ' Você pode lançar gastos normalmente.' : ''}
        </p>
      )}
      {!semValores && (recurso.filtro || recurso.busca) && (
        <div className="barra-lista">
          {recurso.busca && (
            <div className="campo">
              <label htmlFor="busca">{recurso.busca.rotulo}</label>
              <input id="busca" type="search" value={texto} placeholder={recurso.busca.dica}
                onChange={(e) => setTexto(e.target.value)} autoComplete="off" enterKeyHint="search" />
            </div>
          )}
          {recurso.filtro && (
            <div className="campo">
              <label htmlFor="filtro">{recurso.filtro.rotulo}</label>
              <select id="filtro" value={filtro} onChange={(e) => { setFiltro(e.target.value); setPagina(0); }}>
                <option value="">Todas</option>
                {filtroOpcoes.opcoes.map((o) => <option key={o.valor} value={o.valor}>{o.rotulo}</option>)}
              </select>
            </div>
          )}
        </div>
      )}

      {consulta.isLoading && <Carregando />}
      <MensagemErro erro={consulta.error} />
      {!consulta.isLoading && !consulta.error && total > 0 && recurso.paginado && (
        <p className="resumo-lista">{total} {total === 1 ? 'registro' : 'registros'}{filtrando ? ' encontrados' : ''}</p>
      )}
      {!consulta.isLoading && !consulta.error && !semValores && itens.length === 0 && (
        filtrando ? (
          <Vazio>Nada encontrado com esse filtro.</Vazio>
        ) : (
          <CartaoVazio icone={recurso.icone} texto={recurso.textoVazio}
            botao={criar ? `${novo} ${recurso.singular}` : undefined} aoTocar={() => setAberto({})} />
        )
      )}

      <div className="lista">
        {itens.map((r) => {
          const l = recurso.linha(r);
          return (
            <button key={r.id} type="button" className="item" onClick={() => podeEditar && setAberto({ registro: r })}>
              {recurso.icone && <span className="icone-linha">{recurso.icone}</span>}
              <div className="corpo">
                <div className="titulo">{l.titulo}</div>
                {l.subtitulo && <div className="sub">{l.subtitulo}</div>}
                {l.detalhes && l.detalhes.length > 0 && (
                  <div className="detalhes">{l.detalhes.map((d) => <span key={d}>{d}</span>)}</div>
                )}
              </div>
              {l.destaque && <div className="destaque">{l.destaque}</div>}
            </button>
          );
        })}
      </div>

      {recurso.paginado && (consulta.data?.totalPaginas ?? 1) > 1 && (
        <div className="paginacao">
          <button className="btn secundario pequeno" type="button" disabled={pagina === 0} onClick={() => setPagina(pagina - 1)}>
            ← Anteriores
          </button>
          <span>Página {pagina + 1} de {consulta.data?.totalPaginas}</span>
          <button className="btn secundario pequeno" type="button"
            disabled={pagina + 1 >= (consulta.data?.totalPaginas ?? 1)} onClick={() => setPagina(pagina + 1)}>
            Próximas →
          </button>
        </div>
      )}

      {aberto && (
        <FormularioRecurso recurso={recurso} registro={aberto.registro} aoFechar={fechar}
          valoresIniciais={aberto.registro ? undefined : sugeridos} />
      )}
    </>
  );
}

// ----------------------------------------------------------------------------

interface FormProps<T extends { id: number }> {
  recurso: Recurso<T>;
  registro?: T;
  aoFechar: () => void;
  /** Preenche campos antes de abrir (ex.: a safra ja escolhida no formulario pai). */
  valoresIniciais?: Valores;
  /** So quando criado (nao editando): devolve o id do item novo, para auto-selecionar no formulario pai. */
  aoCriar?: (id: number) => void;
  /** Quando aberto de dentro de outro formulario (criacao rapida): nao usa <form>, HTML nao permite form aninhado. */
  aninhado?: boolean;
}

export function FormularioRecurso<T extends { id: number }>({ recurso, registro, aoFechar, valoresIniciais, aoCriar, aninhado }: FormProps<T>) {
  const qc = useQueryClient();
  const editando = registro !== undefined;
  const [valores, setValores] = useState<Valores>(() => ({ ...recurso.paraFormulario(registro), ...valoresIniciais }));
  const [errosLocais, setErrosLocais] = useState<Record<string, string>>({});
  const [confirmando, setConfirmando] = useState(false);
  const [tocado, setTocado] = useState(false);

  const { sessao } = useAuth();
  const { atual: propriedade } = usePropriedade();
  const avisar = useAvisar();
  const nomeSingular = `${recurso.singular[0].toUpperCase()}${recurso.singular.slice(1)}`;
  // Exclusao em cascata e de cadastros (clientes) e so do titular; o servidor tambem recusa.
  const excluivel = podeExcluir(sessao?.usuario.perfil, recurso);
  const salvar = useMutation({
    mutationFn: async (): Promise<{ id?: number } | undefined> => {
      if (editando) return api.put(`${recurso.caminho}/${registro.id}`, recurso.paraPayload(valores));
      try {
        return await api.post<{ id: number }>(recurso.caminho, recurso.paraPayload(valores));
      } catch (e) {
        // Sem internet de verdade (o aparelho avisa que esta offline): guarda no aparelho e envia quando voltar.
        // So para criacoes que nao dependem de outro registro ainda nao enviado.
        const offline = e instanceof ApiError && e.status === 0 && !navigator.onLine;
        if (offline && sessao && RECURSOS_NA_FILA.has(recurso.chave) && !aninhado) {
          await enfileirar(window.localStorage, cofreDoAparelho, {
            usuarioId: sessao.usuario.id,
            ...(propriedade ? { propriedadeId: propriedade.id, propriedadeNome: propriedade.nome } : {}),
            caminho: recurso.caminho,
            corpo: recurso.paraPayload(valores),
            rotulo: `${nomeSingular}: ${valores.descricao || (valores.valor ? `R$ ${valores.valor}` : '') || (valores.quantidade ? `${valores.quantidade}` : '') || 'novo'}`,
          });
          return undefined;
        }
        throw e;
      }
    },
    onSuccess: async (resultado) => {
      if (sessao) lembrarEscolhas(window.localStorage, sessao.usuario.id, valores, propriedade?.id);
      avisar(
        resultado === undefined && !editando
          ? 'Sem internet: guardado no aparelho, envia sozinho quando a conexão voltar.'
          : `${nomeSingular} ${editando ? 'atualizad' : 'salv'}${recurso.feminino ? 'a' : 'o'}.`,
      );
      await qc.invalidateQueries(); // estoque e relatorios dependem de quase tudo
      if (!editando && aoCriar && resultado?.id !== undefined) aoCriar(resultado.id);
      aoFechar();
    },
  });

  const excluir = useMutation({
    mutationFn: () => api.del(`${recurso.caminho}/${registro?.id}`),
    onSuccess: async () => {
      avisar(`${nomeSingular} excluíd${recurso.feminino ? 'a' : 'o'}.`);
      await qc.invalidateQueries();
      aoFechar();
    },
  });

  function mudar(nome: string, valor: string) {
    setTocado(true);
    const dependentes = recurso.campos.find((c) => c.nome === nome)?.limpa ?? [];
    setValores((v) => {
      const novo = { ...v, [nome]: valor };
      for (const d of dependentes) novo[d] = '';
      return novo;
    });
    setErrosLocais((e) => ({ ...e, [nome]: '' }));
  }

  function enviar(e?: FormEvent) {
    e?.preventDefault();
    const faltando: Record<string, string> = {};
    for (const c of recurso.campos) {
      if (c.obrigatorio && !(valores[c.nome] ?? '').trim()) faltando[c.nome] = 'Campo obrigatório';
    }
    setErrosLocais(faltando);
    if (Object.keys(faltando).length === 0) salvar.mutate();
  }

  const errosServidor = salvar.error instanceof ApiError ? salvar.error.campos : {};
  const erro = salvar.error ?? excluir.error;

  const corpo = (
    <>
      {recurso.campos.map((c) => (
        <CampoRecurso
          key={c.nome}
          campo={c}
          valores={valores}
          editando={editando}
          erro={errosLocais[c.nome] || errosServidor[c.nome]}
          aoMudar={mudar}
        />
      ))}
      <MensagemErro erro={erro} />
      <div className="acoes">
        <button
          className="btn cheio"
          type={aninhado ? 'button' : 'submit'}
          disabled={salvar.isPending}
          onClick={aninhado ? () => enviar() : undefined}
        >
          {salvar.isPending ? 'Salvando…' : 'Salvar'}
        </button>
        {editando && !confirmando && excluivel && (
          <button className="btn perigo cheio" type="button" onClick={() => setConfirmando(true)}>
            Excluir
          </button>
        )}
        {editando && !excluivel && <p className="dica-titular">Só o titular da conta pode excluir {recurso.feminino ? 'esta' : 'este'} {recurso.singular}.</p>}
        {editando && confirmando && recurso.exclusaoEmCascata && (
          <AvisoExclusao caminho={`${recurso.caminho}/${registro?.id}/exclusao`} singular={recurso.singular}
            feminino={recurso.feminino} />
        )}
        {editando && confirmando && (
          <button className="btn perigo cheio" type="button" disabled={excluir.isPending} onClick={() => excluir.mutate()}>
            {excluir.isPending ? 'Excluindo…' : recurso.exclusaoEmCascata ? 'Excluir tudo' : 'Toque de novo para confirmar a exclusão'}
          </button>
        )}
        {editando && confirmando && (
          <button className="btn secundario cheio" type="button" onClick={() => setConfirmando(false)}>Cancelar</button>
        )}
      </div>
    </>
  );

  return (
    <Folha titulo={editando ? `Editar ${recurso.singular}` : `${recurso.feminino ? 'Nova' : 'Novo'} ${recurso.singular}`} aoFechar={aoFechar} sujo={tocado}>
      {aninhado ? <div>{corpo}</div> : <form onSubmit={enviar} noValidate>{corpo}</form>}
    </Folha>
  );
}

interface CampoProps {
  campo: Campo;
  valores: Valores;
  editando: boolean;
  erro?: string;
  aoMudar: (nome: string, valor: string) => void;
}

function CampoRecurso({ campo, valores, editando, erro, aoMudar }: CampoProps) {
  const id = `campo-${campo.nome}`;
  const valor = valores[campo.nome] ?? '';
  const travado = editando && campo.travadoAoEditar;
  const rotulo = campo.obrigatorio ? campo.rotulo : `${campo.rotulo} (opcional)`;

  return (
    <CampoForm id={id} rotulo={rotulo} erro={erro} dica={campo.dica}>
      {campo.tipo === 'selecao' && campo.fonte ? (
        <Selecao id={id} campo={campo} valor={valor} valores={valores} travado={travado} aoMudar={aoMudar} />
      ) : campo.tipo === 'textarea' ? (
        <textarea id={id} rows={3} value={valor} maxLength={campo.maxLength} onChange={(e) => aoMudar(campo.nome, e.target.value)} />
      ) : (
        <input
          id={id}
          type={campo.tipo === 'data' ? 'date' : campo.tipo === 'telefone' ? 'tel' : 'text'}
          inputMode={campo.tipo === 'numero' || campo.tipo === 'dinheiro' ? 'decimal' : campo.tipo === 'documento' ? 'numeric' : campo.tipo === 'telefone' ? 'tel' : undefined}
          aria-invalid={erro ? true : undefined}
          aria-describedby={erro || campo.dica ? `${id}-ajuda` : undefined}
          value={valor}
          maxLength={campo.maxLength}
          disabled={travado}
          onChange={(e) => aoMudar(campo.nome, e.target.value)}
          autoComplete="off"
        />
      )}
    </CampoForm>
  );
}

function Selecao({ id, campo, valor, valores, travado, aoMudar }: {
  id: string; campo: Campo; valor: string; valores: Valores; travado?: boolean;
  aoMudar: (nome: string, valor: string) => void;
}) {
  const buscavel = ehBuscavel(campo.fonte);
  const { opcoes, carregando } = useOpcoes(campo.fonte!, !buscavel);
  const visiveis = campo.filtrar ? opcoes.filter((o) => campo.filtrar!(o, valores)) : opcoes;
  // Um valor lembrado (ex.: a ultima safra) que nao existe mais nao pode ir escondido para o servidor.
  const invalido = !buscavel && !travado && !carregando && opcoes.length > 0 && !!valor && !visiveis.some((o) => o.valor === valor);
  useEffect(() => { if (invalido) aoMudar(campo.nome, ''); }, [invalido, aoMudar, campo.nome]);
  // So existe uma opcao (ex.: uma safra so): ja vem escolhida, um toque a menos no celular.
  const unica = !buscavel && !travado && !carregando && campo.obrigatorio && !valor && visiveis.length === 1 ? visiveis[0].valor : null;
  useEffect(() => { if (unica) aoMudar(campo.nome, unica); }, [unica, aoMudar, campo.nome]);
  const faltaPassoAnterior = !!campo.antes && !buscavel && !travado && !carregando && visiveis.length === 0;

  const select = buscavel ? (
    <SelecaoBusca
      id={id}
      fonte={campo.fonte as FonteBuscavel}
      valor={valor}
      desabilitado={travado}
      obrigatorio={campo.obrigatorio}
      parametros={campo.parametrosBusca ? campo.parametrosBusca(valores) : {}}
      textoBloqueado="Preencha o campo anterior primeiro"
      aoMudar={(v) => aoMudar(campo.nome, v)}
    />
  ) : (
    <select id={id} value={valor} disabled={travado || carregando || faltaPassoAnterior} onChange={(e) => aoMudar(campo.nome, e.target.value)}>
      <option value="">{carregando ? 'Carregando…' : faltaPassoAnterior ? 'Nada cadastrado ainda' : campo.obrigatorio ? 'Selecione…' : '— nenhum —'}</option>
      {visiveis.map((o) => <option key={o.valor} value={o.valor}>{o.rotulo}</option>)}
    </select>
  );

  if (!faltaPassoAnterior || !campo.antes) return select;
  return (
    <>
      {select}
      <div className="passo-antes" role="note">
        <p>{campo.antes.texto}</p>
        <Link className="btn pequeno" to={campo.antes.para}>{campo.antes.botao}</Link>
      </div>
    </>
  );
}

/** Antes de excluir uma safra, cultura ou colheita: mostra o que vai junto (nada some sem aviso). */
export function AvisoExclusao({ caminho, singular, feminino }: { caminho: string; singular: string; feminino?: boolean }) {
  const q = useQuery({ queryKey: ['exclusao', caminho], queryFn: () => api.get<PreviaExclusao>(caminho), staleTime: 0 });
  const junto = q.data ? oQueVaiJunto(q.data) : [];
  const esta = `${feminino ? 'esta' : 'este'} ${singular}`;
  return (
    <div className="aviso erro aviso-exclusao" role="alert">
      {q.isLoading && <p>Conferindo o que está ligado a {esta}…</p>}
      {q.data && junto.length === 0 && <p>Excluir {esta}? Não há mais nada ligado a ela.</p>}
      {q.data && junto.length > 0 && (
        <>
          <p><strong>Excluir {esta} apaga junto:</strong></p>
          <ul>{junto.map((j) => <li key={j}>{j}</li>)}</ul>
          <p>Os clientes continuam. Não dá para desfazer.</p>
        </>
      )}
      {q.error && <p>Não deu para conferir o que vai junto. Tente de novo com internet.</p>}
    </div>
  );
}

