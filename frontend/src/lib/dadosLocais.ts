import { limparSessao } from '../api/sessao';
import { cofreDoAparelho } from './cofre';
import { apagarFila, lerFila } from './filaOffline';
import { apagarListas } from './listasOffline';
import { removerPin } from './pin';
import { PREFIXO_PROPRIEDADE } from './propriedadeEscolhida';

/**
 * Tudo o que o app guarda neste aparelho, num lugar so:
 *  - sessao de login (token de curta duracao, nome e e-mail): api/sessao.ts
 *  - lancamentos aguardando envio, cifrados: lib/filaOffline.ts
 *  - nomes das listas de escolha para lancar sem internet, cifrados: lib/listasOffline.ts
 *  - a ultima safra e unidade usadas (so o numero de cada uma, por propriedade): lib/ultimaEscolha.ts
 *  - qual propriedade esta em uso (so o numero dela): lib/propriedadeEscolhida.ts
 *  - o PIN opcional (so um resumo dele, nunca o PIN): lib/pin.ts
 *  - tema e "aviso de privacidade ja lido": nao identificam ninguem e ficam.
 * O service worker guarda so as telas do app (HTML, JS, CSS e icones), nunca respostas da API.
 */
function armazenamento(): Storage | null {
  try {
    return window.localStorage;
  } catch {
    return null;
  }
}

/** Apaga deste aparelho tudo o que e da conta: ao sair, ao excluir a conta e ao errar o PIN demais. */
export async function apagarDadosDoAparelho(): Promise<void> {
  const s = armazenamento();
  limparSessao();
  if (s) {
    apagarFila(s);
    apagarListas(s);
    removerPin(s);
    for (let i = s.length - 1; i >= 0; i--) {
      const k = s.key(i);
      if (k?.startsWith('rm:ultima:') || k?.startsWith(PREFIXO_PROPRIEDADE)) s.removeItem(k);
    }
  }
  await cofreDoAparelho.esquecerChave();
}

/** Quantos lancamentos ainda nao foram enviados: sair da conta apaga eles, entao o app avisa antes. */
export async function pendentesDoAparelho(usuarioId: number): Promise<number> {
  const s = armazenamento();
  if (!s) return 0;
  try {
    return (await lerFila(s, cofreDoAparelho)).filter((i) => i.usuarioId === usuarioId && !i.erro).length;
  } catch {
    return 0;
  }
}
