/**
 * Cofre do aparelho: cifra com AES-GCM (Web Crypto) o pouco que o app precisa guardar para funcionar sem
 * internet (a fila de lancamentos pendentes e a lista de nomes para os campos de escolha).
 *
 * A chave nasce no proprio aparelho, fica no IndexedDB como chave "nao exportavel": nenhum codigo, nem o do
 * proprio app, consegue ler os bytes dela, so pedir ao navegador para cifrar e decifrar. Copiar o
 * armazenamento do navegador para outro lugar nao leva junto uma chave usavel. Ao sair da conta a chave e
 * apagada, e o que estava cifrado com ela vira lixo ilegivel.
 *
 * O que continua possivel: alguem com o celular desbloqueado e o app aberto ve o que o app mostra. Para isso
 * existe o PIN opcional (lib/pin.ts).
 */
export interface Cofre {
  cifrar(texto: string): Promise<string>;
  decifrar(cifrado: string): Promise<string>;
  /** Apaga a chave: tudo o que foi cifrado com ela deixa de poder ser lido. */
  esquecerChave(): Promise<void>;
}

const BANCO = 'rm-cofre';
const LOJA = 'chaves';
const ID_CHAVE = 'principal';

function paraBase64(bytes: Uint8Array): string {
  let s = '';
  for (const b of bytes) s += String.fromCharCode(b);
  return btoa(s);
}

function deBase64(texto: string): Uint8Array {
  const s = atob(texto);
  const bytes = new Uint8Array(s.length);
  for (let i = 0; i < s.length; i++) bytes[i] = s.charCodeAt(i);
  return bytes;
}

/** Cofre a partir de uma forma de obter a chave. Usado pelo app (IndexedDB) e pelos testes (memoria). */
export function criarCofre(obterChave: () => Promise<CryptoKey>, apagarChave: () => Promise<void>): Cofre {
  return {
    async cifrar(texto) {
      const iv = crypto.getRandomValues(new Uint8Array(12));
      const dados = await crypto.subtle.encrypt({ name: 'AES-GCM', iv }, await obterChave(), new TextEncoder().encode(texto));
      const junto = new Uint8Array(iv.length + dados.byteLength);
      junto.set(iv);
      junto.set(new Uint8Array(dados), iv.length);
      return paraBase64(junto);
    },
    async decifrar(cifrado) {
      const junto = deBase64(cifrado);
      const claro = await crypto.subtle.decrypt(
        { name: 'AES-GCM', iv: junto.slice(0, 12) }, await obterChave(), junto.slice(12));
      return new TextDecoder().decode(claro);
    },
    esquecerChave: apagarChave,
  };
}

export function novaChave(): Promise<CryptoKey> {
  // extractable = false: o navegador nunca entrega os bytes da chave.
  return crypto.subtle.generateKey({ name: 'AES-GCM', length: 256 }, false, ['encrypt', 'decrypt']) as Promise<CryptoKey>;
}

function abrirBanco(): Promise<IDBDatabase> {
  return new Promise((ok, erro) => {
    const req = indexedDB.open(BANCO, 1);
    req.onupgradeneeded = () => req.result.createObjectStore(LOJA);
    req.onsuccess = () => ok(req.result);
    req.onerror = () => erro(req.error);
  });
}

function pedir<T>(banco: IDBDatabase, modo: IDBTransactionMode, acao: (loja: IDBObjectStore) => IDBRequest): Promise<T> {
  return new Promise((ok, erro) => {
    const req = acao(banco.transaction(LOJA, modo).objectStore(LOJA));
    req.onsuccess = () => ok(req.result as T);
    req.onerror = () => erro(req.error);
  });
}

let chaveEmUso: Promise<CryptoKey> | null = null;

async function chaveDoAparelho(): Promise<CryptoKey> {
  if (!chaveEmUso) {
    chaveEmUso = (async () => {
      const banco = await abrirBanco();
      try {
        const guardada = await pedir<CryptoKey | undefined>(banco, 'readonly', (l) => l.get(ID_CHAVE));
        if (guardada) return guardada;
        const nova = await novaChave();
        await pedir(banco, 'readwrite', (l) => l.put(nova, ID_CHAVE));
        return nova;
      } finally {
        banco.close();
      }
    })();
    chaveEmUso.catch(() => { chaveEmUso = null; });
  }
  return chaveEmUso;
}

async function apagarChaveDoAparelho(): Promise<void> {
  chaveEmUso = null;
  try {
    const banco = await abrirBanco();
    try {
      await pedir(banco, 'readwrite', (l) => l.delete(ID_CHAVE));
    } finally {
      banco.close();
    }
  } catch {
    // sem IndexedDB: nao havia chave guardada
  }
}

export const cofreDoAparelho: Cofre = criarCofre(chaveDoAparelho, apagarChaveDoAparelho);
