import { describe, expect, it } from 'vitest';
import css from '../styles.css?raw';

/**
 * Confere o contraste das cores dos dois temas direto no styles.css, para uma troca de cor futura
 * nao deixar texto ilegivel no sol. Regras da WCAG 2.2 AA: texto comum 4,5:1; contorno de campo,
 * botao e icone 3:1.
 */

function bloco(seletor: string): Record<string, string> {
  const inicio = css.indexOf(`${seletor} {`);
  expect(inicio, `bloco ${seletor}`).toBeGreaterThanOrEqual(0);
  const corpo = css.slice(inicio, css.indexOf('\n}', inicio));
  const vars: Record<string, string> = {};
  for (const m of corpo.matchAll(/--([a-z-]+):\s*(#[0-9a-fA-F]{6})\b/g)) vars[m[1]] = m[2];
  return vars;
}

const escuro = bloco(':root');
const claro = { ...escuro, ...bloco(":root[data-tema='claro']") };

function luminancia(hex: string): number {
  const [r, g, b] = [1, 3, 5].map((i) => {
    const v = parseInt(hex.slice(i, i + 2), 16) / 255;
    return v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4;
  });
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

function contraste(a: string, b: string): number {
  const [x, y] = [luminancia(a), luminancia(b)].sort((p, q) => q - p);
  return (x + 0.05) / (y + 0.05);
}

const texto: [string, string][] = [
  ['texto', 'fundo'], ['texto', 'superficie'], ['texto', 'superficie-forte'],
  ['texto-suave', 'fundo'], ['texto-suave', 'superficie'], ['texto-suave', 'superficie-forte'],
  ['destaque-texto', 'fundo'], ['destaque-texto', 'superficie'], ['destaque-texto', 'verde-claro'],
  ['acao-texto', 'acao'], ['acao-texto', 'acao-hover'], ['marca-texto', 'marca'],
  ['perigo', 'superficie'], ['perigo', 'perigo-fundo'], ['texto', 'aviso-fundo'], ['texto', 'perigo-fundo'],
];
const contorno: [string, string][] = [
  ['borda-campo', 'superficie'], ['borda-campo', 'fundo'], ['verde', 'superficie'],
];

describe.each([['escuro', escuro], ['claro', claro]] as const)('tema %s', (_nome, t) => {
  it.each(texto)('%s sobre %s tem 4,5:1 ou mais', (a, b) => {
    expect(t[a], a).toBeDefined();
    expect(t[b], b).toBeDefined();
    expect(contraste(t[a], t[b])).toBeGreaterThanOrEqual(4.5);
  });
  it.each(contorno)('%s sobre %s tem 3:1 ou mais', (a, b) => {
    expect(contraste(t[a], t[b])).toBeGreaterThanOrEqual(3);
  });
  it('nao usa preto nem branco puros no fundo', () => {
    for (const k of ['fundo', 'superficie']) expect(['#000000', '#ffffff']).not.toContain(t[k].toLowerCase());
  });
});

describe('estilos', () => {
  it('nao usa gradiente nem efeito de vidro nos componentes', () => {
    const semImpressao = css.replace(/@media print \{[\s\S]*?\n\}/, '');
    expect(semImpressao).not.toMatch(/linear-gradient|radial-gradient|backdrop-filter/);
  });
});
