import type { Armazenamento } from './filaOffline';

/**
 * PIN opcional do app, para quem empresta o celular ou deixa ele em cima da mesa do galpao.
 *
 * Nunca guardamos o PIN: so um resumo dele (PBKDF2-SHA-256 com sal aleatorio e muitas voltas), que serve para
 * conferir o que a pessoa digitou e nao para descobrir o PIN. O app pede o PIN ao abrir e ao voltar depois de
 * alguns minutos fora. Depois de TENTATIVAS erros seguidos, sai da conta e apaga os dados deste aparelho.
 * O PIN tranca a tela do app; ele nao substitui a senha da conta nem o bloqueio do proprio celular.
 */
export const CHAVE_PIN = 'rm:pin';
export const TENTATIVAS = 5;
export const MINUTOS_FORA = 5;
const VOLTAS = 210_000;

export interface PinGuardado {
  usuarioId: number;
  sal: string;
  resumo: string;
  erros: number;
}

const hex = (b: ArrayBuffer | Uint8Array) => [...new Uint8Array(b)].map((x) => x.toString(16).padStart(2, '0')).join('');
const deHex = (h: string) => new Uint8Array(h.match(/../g)!.map((x) => parseInt(x, 16)));

export function pinValido(pin: string): boolean {
  return /^\d{4,6}$/.test(pin);
}

async function resumir(pin: string, sal: Uint8Array<ArrayBuffer>): Promise<string> {
  const base = await crypto.subtle.importKey('raw', new TextEncoder().encode(pin), 'PBKDF2', false, ['deriveBits']);
  return hex(await crypto.subtle.deriveBits({ name: 'PBKDF2', hash: 'SHA-256', salt: sal, iterations: VOLTAS }, base, 256));
}

export function lerPin(s: Armazenamento, usuarioId: number): PinGuardado | null {
  try {
    const p = JSON.parse(s.getItem(CHAVE_PIN) ?? 'null') as PinGuardado | null;
    return p && p.usuarioId === usuarioId ? p : null;
  } catch {
    return null;
  }
}

export async function definirPin(s: Armazenamento, usuarioId: number, pin: string): Promise<void> {
  if (!pinValido(pin)) throw new Error('O PIN tem de 4 a 6 números.');
  const sal = crypto.getRandomValues(new Uint8Array(16));
  const p: PinGuardado = { usuarioId, sal: hex(sal), resumo: await resumir(pin, sal), erros: 0 };
  s.setItem(CHAVE_PIN, JSON.stringify(p));
}

export function removerPin(s: Armazenamento): void {
  s.removeItem(CHAVE_PIN);
}

export type ResultadoPin = { certo: true } | { certo: false; restam: number };

/** Confere o PIN. Errar conta tentativa; acertar zera. Com restam 0, quem chamou deve apagar tudo. */
export async function conferirPin(s: Armazenamento, usuarioId: number, pin: string): Promise<ResultadoPin> {
  const p = lerPin(s, usuarioId);
  if (!p) return { certo: true };
  // Comparacao do resumo inteiro: o tempo nao depende de quantos digitos batem.
  const certo = (await resumir(pin, deHex(p.sal))) === p.resumo;
  const erros = certo ? 0 : p.erros + 1;
  s.setItem(CHAVE_PIN, JSON.stringify({ ...p, erros }));
  return certo ? { certo: true } : { certo: false, restam: Math.max(0, TENTATIVAS - erros) };
}
