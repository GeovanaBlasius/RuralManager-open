/**
 * Tema da interface. O padrao continua o escuro de sempre; "claro" le melhor no sol, na lavoura;
 * "auto" segue o aparelho.
 * A escolha fica so neste aparelho (localStorage) e e aplicada antes do primeiro desenho da tela.
 */
export type Tema = 'auto' | 'claro' | 'escuro';

const CHAVE = 'rm:tema';
// Cor da barra do sistema (celular): o verde-floresta da marca nos dois temas, igual ao topo do app.
const COR_TOPO = { claro: '#1d5a3a', escuro: '#1d5a3a' } as const;

export function lerTema(armazenamento: Pick<Storage, 'getItem'> = window.localStorage): Tema {
  try {
    const v = armazenamento.getItem(CHAVE);
    return v === 'claro' || v === 'auto' ? v : 'escuro';
  } catch {
    return 'escuro';
  }
}

export function temaEfetivo(tema: Tema, sistemaEscuro: boolean): 'claro' | 'escuro' {
  if (tema === 'auto') return sistemaEscuro ? 'escuro' : 'claro';
  return tema;
}

function sistemaEscuro(): boolean {
  return typeof window.matchMedia === 'function' && window.matchMedia('(prefers-color-scheme: dark)').matches;
}

export function aplicarTema(tema: Tema): void {
  const efetivo = temaEfetivo(tema, sistemaEscuro());
  document.documentElement.dataset.tema = efetivo;
  document.querySelector('meta[name="theme-color"]')?.setAttribute('content', COR_TOPO[efetivo]);
}

export function salvarTema(tema: Tema): void {
  try {
    window.localStorage.setItem(CHAVE, tema);
  } catch {
    // armazenamento bloqueado: vale so ate fechar o app
  }
  aplicarTema(tema);
}

/** Reaplica quando o aparelho troca entre claro e escuro e o tema escolhido e "auto". */
export function acompanharSistema(): () => void {
  if (typeof window.matchMedia !== 'function') return () => {};
  const mq = window.matchMedia('(prefers-color-scheme: dark)');
  const aoMudar = () => { if (lerTema() === 'auto') aplicarTema('auto'); };
  mq.addEventListener?.('change', aoMudar);
  return () => mq.removeEventListener?.('change', aoMudar);
}
