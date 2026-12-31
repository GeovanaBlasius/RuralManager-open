import { useQuery } from '@tanstack/react-query';
import { api, ApiError } from '../api/client';
import { useAuth } from '../auth';
import { usePropriedade } from '../propriedade';
import { cofreDoAparelho } from './cofre';
import { guardarLista, lerLista } from './listasOffline';
import type { Cliente, Colheita, Cultura, Item, Pagina, Safra, Unidade } from '../api/types';
import { dataBr, numero } from './formato';

export interface Opcao {
  valor: string;
  rotulo: string;
  /** Dados extras usados para filtrar um select a partir de outro (ex.: lavouras de uma safra). */
  dados?: Record<string, string>;
}

export type Fonte =
  | 'safras' | 'produtos' | 'unidades' | 'culturas' | 'colheitas' | 'categorias' | 'destinos' | 'clientes';

interface Definicao<T> {
  caminho: string;
  paginada: boolean;
  mapa: (x: T) => Opcao;
}

function def<T>(d: Definicao<T>): Definicao<unknown> {
  return d as Definicao<unknown>;
}

const simples = (x: Item): Opcao => ({ valor: String(x.id), rotulo: x.nome });

const FONTES: Record<Fonte, Definicao<unknown>> = {
  safras: def<Safra>({ caminho: '/api/safras', paginada: false, mapa: (x) => ({ valor: String(x.id), rotulo: x.rotulo }) }),
  produtos: def<Item>({ caminho: '/api/produtos', paginada: false, mapa: simples }),
  categorias: def<Item>({ caminho: '/api/categorias-gasto', paginada: false, mapa: simples }),
  destinos: def<Item>({ caminho: '/api/destinos', paginada: false, mapa: simples }),
  unidades: def<Unidade>({
    caminho: '/api/unidades', paginada: false,
    mapa: (x) => ({ valor: String(x.id), rotulo: `${x.nome} (${x.sigla})` }),
  }),
  culturas: def<Cultura>({
    caminho: '/api/culturas', paginada: false,
    mapa: (x) => ({
      valor: String(x.id), rotulo: `${x.produtoNome} · ${x.variedade} (${x.safraRotulo})`,
      dados: { safraId: String(x.safraId) },
    }),
  }),
  colheitas: def<Colheita>({
    caminho: '/api/colheitas', paginada: true,
    mapa: (x) => ({
      valor: String(x.id),
      rotulo: `${x.produtoNome} · ${x.variedade} · ${dataBr(x.dataColheita)} · restam ${numero(x.estoque)} ${x.unidadeSigla}`,
      dados: { culturaId: String(x.culturaId), unidadeSigla: x.unidadeSigla, estoque: String(x.estoque) },
    }),
  }),
  clientes: def<Cliente>({
    caminho: '/api/clientes', paginada: true,
    mapa: (x) => ({ valor: String(x.id), rotulo: x.nome }),
  }),
};

/** Listas que podem crescer: usam busca e paginacao no servidor (SelecaoBusca) em vez do limite de 100. */
export type FonteBuscavel = 'colheitas' | 'clientes';

export const DEFINICOES_BUSCA: Record<FonteBuscavel, { caminho: string; mapa: (x: unknown) => Opcao }> = {
  colheitas: { caminho: '/api/colheitas', mapa: FONTES.colheitas.mapa },
  clientes: { caminho: '/api/clientes', mapa: FONTES.clientes.mapa },
};

export function ehBuscavel(fonte: Fonte | undefined): fonte is FonteBuscavel {
  return fonte === 'colheitas' || fonte === 'clientes';
}

function armazenamento(): Storage | null {
  try {
    return window.localStorage;
  } catch {
    return null;
  }
}

export function useOpcoes(fonte: Fonte, ativo = true): { opcoes: Opcao[]; carregando: boolean } {
  const d = FONTES[fonte];
  const usuarioId = useAuth().sessao?.usuario.id;
  const propriedadeId = usePropriedade().atual?.id ?? null;
  const q = useQuery({
    queryKey: ['opcoes', fonte, propriedadeId],
    enabled: ativo,
    staleTime: 30_000,
    queryFn: async (): Promise<Opcao[]> => {
      const s = armazenamento();
      try {
        const r = await api.get<unknown[] | Pagina<unknown>>(d.caminho);
        const itens = Array.isArray(r) ? r : r.itens;
        const opcoes = itens.map(d.mapa);
        // So nomes e ids, cifrados, para o formulario abrir na roca sem sinal (lib/listasOffline.ts).
        if (s && usuarioId !== undefined) void guardarLista(s, cofreDoAparelho, usuarioId, propriedadeId, fonte, opcoes).catch(() => undefined);
        return opcoes;
      } catch (e) {
        if (e instanceof ApiError && e.status === 0 && s && usuarioId !== undefined) {
          const guardada = await lerLista(s, cofreDoAparelho, usuarioId, propriedadeId, fonte).catch(() => null);
          if (guardada) return guardada;
        }
        throw e;
      }
    },
  });
  return { opcoes: q.data ?? [], carregando: q.isLoading };
}
