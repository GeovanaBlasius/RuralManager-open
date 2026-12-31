/**
 * Qual propriedade a pessoa esta usando neste aparelho. Guarda so o numero da propriedade, por usuario,
 * e o app manda ele em toda chamada (cabecalho X-Propriedade-Id). O servidor confere o acesso sempre:
 * mudar este numero a mao so faz a API responder que a propriedade nao existe.
 */
export const CABECALHO_PROPRIEDADE = 'X-Propriedade-Id';
export const PREFIXO_PROPRIEDADE = 'rm:propriedade:';
/** O servidor disse que a pessoa nao tem (mais) acesso a propriedade escolhida. */
export const EVENTO_PROPRIEDADE_SEM_ACESSO = 'rm:propriedade-sem-acesso';

type Leitura = Pick<Storage, 'getItem'>;
type Escrita = Pick<Storage, 'setItem' | 'removeItem'>;

function armazenamento(): Storage | null {
  try {
    return window.localStorage;
  } catch {
    return null;
  }
}

export function lerPropriedadeEscolhida(usuarioId: number, s: Leitura | null = armazenamento()): number | null {
  try {
    const v = s?.getItem(PREFIXO_PROPRIEDADE + usuarioId);
    const n = v ? Number(v) : NaN;
    return Number.isInteger(n) && n > 0 ? n : null;
  } catch {
    return null;
  }
}

export function gravarPropriedadeEscolhida(usuarioId: number, propriedadeId: number | null, s: Escrita | null = armazenamento()): void {
  try {
    if (propriedadeId === null) s?.removeItem(PREFIXO_PROPRIEDADE + usuarioId);
    else s?.setItem(PREFIXO_PROPRIEDADE + usuarioId, String(propriedadeId));
  } catch {
    // sem armazenamento: vale a padrao da conta
  }
}

export interface PropriedadeResumo {
  id: number;
  nome: string;
  padrao: boolean;
  /** O que a pessoa pode fazer nela. Ausente (guardado por versao antiga): tudo; o servidor confere sempre. */
  podeLancar?: boolean;
  podeEditar?: boolean;
  podeVerValores?: boolean;
}

export interface Permissoes { lancar: boolean; editar: boolean; verValores: boolean }

/** O que a tela mostra para a propriedade em uso. So esconde botoes: quem decide e o servidor. */
export function permissoesDe(p: PropriedadeResumo | null): Permissoes {
  return { lancar: p?.podeLancar !== false, editar: p?.podeEditar !== false, verValores: p?.podeVerValores !== false };
}

/**
 * Qual propriedade usar: a escolhida neste aparelho, se a pessoa ainda pode usa-la; senao a padrao; senao a
 * primeira da lista. Lista vazia (ou ainda nao carregada): nenhuma, e o servidor decide pela padrao.
 */
export function resolverPropriedade(lista: PropriedadeResumo[], escolhida: number | null): PropriedadeResumo | null {
  if (lista.length === 0) return null;
  return lista.find((p) => p.id === escolhida) ?? lista.find((p) => p.padrao) ?? lista[0];
}
