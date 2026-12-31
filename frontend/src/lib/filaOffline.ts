import { ApiError } from '../api/client';
import type { Cofre } from './cofre';

/**
 * Fila de lancamentos feitos sem internet. So guarda criacoes de registros que nao dependem de outro
 * registro ainda nao enviado (gasto, colheita, saida); o envio acontece sozinho quando a conexao volta.
 *
 * Seguranca e LGPD:
 *  - so o que ainda nao foi enviado fica no aparelho, e sai da fila assim que o servidor confirma;
 *  - a fila fica cifrada (lib/cofre.ts), nunca em texto aberto;
 *  - cada item tem uma chave unica gerada aqui, mandada no cabecalho Idempotency-Key: se a resposta se
 *    perder e o app enviar de novo, o servidor devolve o registro ja salvo em vez de duplicar;
 *  - item com mais de PRAZO_DIAS sem conseguir enviar e apagado (o aviso mostra quantos dias faltam); o
 *    recusado pelo servidor fica ate a pessoa descartar, porque so ela sabe o que fazer com ele;
 *  - cada item guarda o usuario que o criou: ninguem envia lancamento de outra conta;
 *  - cada item guarda a propriedade em que foi feito e vai para ela, mesmo que a pessoa troque de propriedade
 *    antes de a internet voltar. Se o servidor recusar (acesso tirado, propriedade excluida), o item fica
 *    guardado com o motivo, para a pessoa ver e decidir; nada some sem aviso.
 */
export interface ItemFila {
  /** Tambem e a chave de envio (Idempotency-Key). */
  id: string;
  usuarioId: number;
  /** Propriedade em que foi lancado. Itens de antes das varias propriedades nao tem: vao para a padrao. */
  propriedadeId?: number;
  /** Nome da propriedade, para o aviso mostrar onde o lancamento vai entrar. */
  propriedadeNome?: string;
  caminho: string;
  corpo: unknown;
  /** Texto curto para a pessoa reconhecer o item (ex.: "Gasto: Adubo"). */
  rotulo: string;
  criadoEm: string;
  /** Preenchido quando o servidor recusou (regra de negocio): precisa de atencao da pessoa. */
  erro?: string;
}

export interface Armazenamento {
  getItem(chave: string): string | null;
  setItem(chave: string, valor: string): void;
  removeItem(chave: string): void;
}

export const CHAVE_FILA = 'rm:fila-cifrada';
/** Onde a versao antiga guardava a fila em texto aberto: e migrada e apagada na primeira leitura. */
export const CHAVE_FILA_ANTIGA = 'rm:fila-offline';
export const EVENTO_FILA = 'rm:fila-mudou';
export const PRAZO_DIAS = 7;
const DIA = 24 * 60 * 60 * 1000;

/** Recursos que podem entrar na fila: nao dependem de id criado offline. */
export const RECURSOS_NA_FILA = new Set(['gastos', 'colheitas', 'saidas']);

/** Uma operacao por vez: o envio e um lancamento novo podem acontecer juntos e nao podem se sobrescrever. */
let fim: Promise<unknown> = Promise.resolve();
function emFila<T>(tarefa: () => Promise<T>): Promise<T> {
  const p = fim.then(tarefa, tarefa);
  fim = p.catch(() => undefined);
  return p;
}

function avisar(): void {
  if (typeof window !== 'undefined') window.dispatchEvent(new Event(EVENTO_FILA));
}

export function diasRestantes(item: ItemFila, agora = Date.now()): number {
  return Math.max(0, Math.ceil((Date.parse(item.criadoEm) + PRAZO_DIAS * DIA - agora) / DIA));
}

async function gravar(s: Armazenamento, c: Cofre, fila: ItemFila[]): Promise<void> {
  if (fila.length === 0) s.removeItem(CHAVE_FILA);
  else s.setItem(CHAVE_FILA, await c.cifrar(JSON.stringify(fila)));
  avisar();
}

async function ler(s: Armazenamento, c: Cofre, agora: number): Promise<ItemFila[]> {
  let lista: ItemFila[] = [];
  const cifrada = s.getItem(CHAVE_FILA);
  if (cifrada) {
    try {
      const v: unknown = JSON.parse(await c.decifrar(cifrada));
      if (Array.isArray(v)) lista = v as ItemFila[];
    } catch {
      // Chave apagada (saiu da conta) ou dado estragado: nao ha o que recuperar.
      s.removeItem(CHAVE_FILA);
    }
  }
  const antiga = s.getItem(CHAVE_FILA_ANTIGA);
  if (antiga) {
    try {
      const v: unknown = JSON.parse(antiga);
      if (Array.isArray(v)) lista = [...lista, ...(v as ItemFila[])];
    } catch {
      // ignorada
    }
  }
  const valida = lista.filter((i) => i.erro || Date.parse(i.criadoEm) + PRAZO_DIAS * DIA > agora);
  if (antiga || valida.length !== lista.length) {
    await gravar(s, c, valida);
    s.removeItem(CHAVE_FILA_ANTIGA);
  }
  return valida;
}

export function lerFila(s: Armazenamento, c: Cofre, agora = Date.now()): Promise<ItemFila[]> {
  return emFila(() => ler(s, c, agora));
}

export function enfileirar(s: Armazenamento, c: Cofre, item: Omit<ItemFila, 'id' | 'criadoEm'>): Promise<ItemFila> {
  return emFila(async () => {
    const novo: ItemFila = { ...item, id: crypto.randomUUID(), criadoEm: new Date().toISOString() };
    await gravar(s, c, [...(await ler(s, c, Date.now())), novo]);
    return novo;
  });
}

export function descartar(s: Armazenamento, c: Cofre, id: string): Promise<void> {
  return emFila(async () => gravar(s, c, (await ler(s, c, Date.now())).filter((i) => i.id !== id)));
}

/** Apaga a fila inteira deste aparelho (ao sair da conta). */
export function apagarFila(s: Armazenamento): void {
  s.removeItem(CHAVE_FILA);
  s.removeItem(CHAVE_FILA_ANTIGA);
  avisar();
}

/**
 * Erro que nao melhora tentando de novo (dado recusado). 401/408/429 sao temporarios; o resto de 4xx e definitivo.
 */
export function erroDefinitivo(e: unknown): e is ApiError {
  return e instanceof ApiError && e.status >= 400 && e.status < 500 && ![401, 408, 429].includes(e.status);
}

export interface ResumoEnvio {
  enviados: number;
  recusados: number;
  /** true se parou no meio por falta de conexao ou erro do servidor (tenta de novo depois). */
  interrompido: boolean;
}

/** Envia, em ordem, os itens pendentes deste usuario. Para no primeiro problema temporario para manter a ordem. */
export function enviarFila(
  s: Armazenamento,
  c: Cofre,
  usuarioId: number,
  postar: (caminho: string, corpo: unknown, chaveEnvio: string, propriedadeId?: number) => Promise<unknown>,
): Promise<ResumoEnvio> {
  return emFila(async () => {
    const resumo: ResumoEnvio = { enviados: 0, recusados: 0, interrompido: false };
    for (const item of await ler(s, c, Date.now())) {
      if (item.usuarioId !== usuarioId || item.erro) continue;
      try {
        await postar(item.caminho, item.corpo, item.id, item.propriedadeId);
        await gravar(s, c, (await ler(s, c, Date.now())).filter((i) => i.id !== item.id));
        resumo.enviados++;
      } catch (e) {
        if (erroDefinitivo(e)) {
          await gravar(s, c, (await ler(s, c, Date.now())).map((i) => (i.id === item.id ? { ...i, erro: e.message } : i)));
          resumo.recusados++;
        } else {
          resumo.interrompido = true;
          break;
        }
      }
    }
    return resumo;
  });
}
