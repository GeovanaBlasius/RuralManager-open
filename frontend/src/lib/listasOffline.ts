import type { Cofre } from './cofre';
import type { Armazenamento } from './filaOffline';
import type { Fonte, Opcao } from './fontes';
import type { PropriedadeResumo } from './propriedadeEscolhida';

/**
 * Para lancar sem internet o formulario precisa das listas de escolha (safra, cultura, categoria, unidade,
 * destino). Elas sao guardadas cifradas (lib/cofre.ts), so com o nome e o id de cada opcao, nada de valores,
 * totais, clientes ou estoque, separadas por propriedade (a safra de uma propriedade nunca aparece na outra).
 * Tambem fica o nome e o id das propriedades, para o seletor abrir sem sinal. Sao trocadas a cada abertura
 * com internet e apagadas ao sair da conta.
 */
export const CHAVE_LISTAS = 'rm:listas-cifradas';
export const FONTES_GUARDADAS: ReadonlySet<Fonte> = new Set<Fonte>(['safras', 'culturas', 'categorias', 'unidades', 'destinos', 'produtos']);
/** Sem propriedade conhecida (lista ainda nao carregada): o servidor usou a padrao. */
const SEM_PROPRIEDADE = '_';

interface Guardado {
  versao: 2;
  usuarioId: number;
  listas: Record<string, Partial<Record<Fonte, Opcao[]>>>;
  propriedades?: PropriedadeResumo[];
}

let fim: Promise<unknown> = Promise.resolve();
function emFila<T>(tarefa: () => Promise<T>): Promise<T> {
  const p = fim.then(tarefa, tarefa);
  fim = p.catch(() => undefined);
  return p;
}

async function ler(s: Armazenamento, c: Cofre, usuarioId: number): Promise<Guardado> {
  const bruto = s.getItem(CHAVE_LISTAS);
  if (bruto) {
    try {
      const g = JSON.parse(await c.decifrar(bruto)) as Partial<Guardado>;
      // Formato antigo (sem propriedade) e descartado: as listas voltam na proxima abertura com internet.
      if (g.versao === 2 && g.usuarioId === usuarioId && g.listas) return g as Guardado;
    } catch {
      s.removeItem(CHAVE_LISTAS);
    }
  }
  // Nada guardado, ou e de outra conta que usou este aparelho: comeca vazio (e sobrescreve).
  return { versao: 2, usuarioId, listas: {} };
}

const chaveDa = (propriedadeId: number | null) => (propriedadeId === null ? SEM_PROPRIEDADE : String(propriedadeId));

export function guardarLista(
  s: Armazenamento, c: Cofre, usuarioId: number, propriedadeId: number | null, fonte: Fonte, opcoes: Opcao[],
): Promise<void> {
  if (!FONTES_GUARDADAS.has(fonte)) return Promise.resolve();
  return emFila(async () => {
    const g = await ler(s, c, usuarioId);
    const k = chaveDa(propriedadeId);
    g.listas[k] = { ...g.listas[k], [fonte]: opcoes.map(({ valor, rotulo, dados }) => ({ valor, rotulo, ...(dados ? { dados } : {}) })) };
    s.setItem(CHAVE_LISTAS, await c.cifrar(JSON.stringify(g)));
  });
}

export function lerLista(
  s: Armazenamento, c: Cofre, usuarioId: number, propriedadeId: number | null, fonte: Fonte,
): Promise<Opcao[] | null> {
  return emFila(async () => (await ler(s, c, usuarioId)).listas[chaveDa(propriedadeId)]?.[fonte] ?? null);
}

export function guardarPropriedades(s: Armazenamento, c: Cofre, usuarioId: number, lista: PropriedadeResumo[]): Promise<void> {
  return emFila(async () => {
    const g = await ler(s, c, usuarioId);
    g.propriedades = lista.map(({ id, nome, padrao, podeLancar, podeEditar, podeVerValores }) => ({ id, nome, padrao, podeLancar, podeEditar, podeVerValores }));
    // Listas de propriedades que a pessoa nao usa mais (excluida, acesso tirado) saem do aparelho.
    const validas = new Set([SEM_PROPRIEDADE, ...lista.map((p) => String(p.id))]);
    for (const k of Object.keys(g.listas)) if (!validas.has(k)) delete g.listas[k];
    s.setItem(CHAVE_LISTAS, await c.cifrar(JSON.stringify(g)));
  });
}

export function lerPropriedades(s: Armazenamento, c: Cofre, usuarioId: number): Promise<PropriedadeResumo[] | null> {
  return emFila(async () => (await ler(s, c, usuarioId)).propriedades ?? null);
}

export function apagarListas(s: Armazenamento): void {
  s.removeItem(CHAVE_LISTAS);
}
