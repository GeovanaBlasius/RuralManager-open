import type { Cofre } from './cofre';
import type { Armazenamento } from './filaOffline';
import type { Fonte, Opcao } from './fontes';

/**
 * Para lancar sem internet o formulario precisa das listas de escolha (safra, cultura, categoria, unidade,
 * destino). Elas sao guardadas cifradas (lib/cofre.ts), so com o nome e o id de cada opcao, nada de valores,
 * totais, clientes ou estoque. Sao trocadas a cada abertura com internet e apagadas ao sair da conta.
 */
export const CHAVE_LISTAS = 'rm:listas-cifradas';
export const FONTES_GUARDADAS: ReadonlySet<Fonte> = new Set<Fonte>(['safras', 'culturas', 'categorias', 'unidades', 'destinos', 'produtos']);

interface Guardado {
  usuarioId: number;
  listas: Partial<Record<Fonte, Opcao[]>>;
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
      const g = JSON.parse(await c.decifrar(bruto)) as Guardado;
      if (g.usuarioId === usuarioId) return g;
    } catch {
      s.removeItem(CHAVE_LISTAS);
    }
  }
  // Nada guardado, ou e de outra conta que usou este aparelho: comeca vazio (e sobrescreve).
  return { usuarioId, listas: {} };
}

export function guardarLista(s: Armazenamento, c: Cofre, usuarioId: number, fonte: Fonte, opcoes: Opcao[]): Promise<void> {
  if (!FONTES_GUARDADAS.has(fonte)) return Promise.resolve();
  return emFila(async () => {
    const g = await ler(s, c, usuarioId);
    g.listas[fonte] = opcoes.map(({ valor, rotulo, dados }) => ({ valor, rotulo, ...(dados ? { dados } : {}) }));
    s.setItem(CHAVE_LISTAS, await c.cifrar(JSON.stringify(g)));
  });
}

export function lerLista(s: Armazenamento, c: Cofre, usuarioId: number, fonte: Fonte): Promise<Opcao[] | null> {
  return emFila(async () => (await ler(s, c, usuarioId)).listas[fonte] ?? null);
}

export function apagarListas(s: Armazenamento): void {
  s.removeItem(CHAVE_LISTAS);
}
