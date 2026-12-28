import { describe, expect, it } from 'vitest';
import { lerTema, temaEfetivo } from './tema';

const guarda = (valor: string | null) => ({ getItem: () => valor });

describe('tema', () => {
  it('lê a escolha salva e cai no escuro (o visual de sempre) quando não há nada ou o valor é estranho', () => {
    expect(lerTema(guarda('claro'))).toBe('claro');
    expect(lerTema(guarda('auto'))).toBe('auto');
    expect(lerTema(guarda(null))).toBe('escuro');
    expect(lerTema(guarda('roxo'))).toBe('escuro');
  });

  it('não quebra se o armazenamento estiver bloqueado', () => {
    expect(lerTema({ getItem: () => { throw new Error('bloqueado'); } })).toBe('escuro');
  });

  it('auto segue o aparelho; escolha fixa ignora o aparelho', () => {
    expect(temaEfetivo('auto', true)).toBe('escuro');
    expect(temaEfetivo('auto', false)).toBe('claro');
    expect(temaEfetivo('claro', true)).toBe('claro');
    expect(temaEfetivo('escuro', false)).toBe('escuro');
  });
});
