import { describe, expect, it } from 'vitest';
import { conferirPin, definirPin, lerPin, pinValido, removerPin, TENTATIVAS } from './pin';

function memoria() {
  const dados = new Map<string, string>();
  return { dados, getItem: (k: string) => dados.get(k) ?? null, setItem: (k: string, v: string) => void dados.set(k, v), removeItem: (k: string) => void dados.delete(k) };
}

describe('PIN do app', () => {
  it('só aceita de 4 a 6 números', () => {
    expect(pinValido('1234')).toBe(true);
    expect(pinValido('123456')).toBe(true);
    expect(pinValido('123')).toBe(false);
    expect(pinValido('12a4')).toBe(false);
  });

  it('nunca guarda o PIN, só um resumo, e confere certo e errado', async () => {
    const s = memoria();
    await definirPin(s, 1, '4821');
    expect([...s.dados.values()].join('')).not.toContain('4821');
    expect(await conferirPin(s, 1, '4821')).toEqual({ certo: true });
    expect(await conferirPin(s, 1, '0000')).toEqual({ certo: false, restam: TENTATIVAS - 1 });
  });

  it('conta os erros seguidos e zera ao acertar', async () => {
    const s = memoria();
    await definirPin(s, 1, '4821');
    for (let i = 0; i < 3; i++) await conferirPin(s, 1, '1111');
    expect(lerPin(s, 1)?.erros).toBe(3);
    await conferirPin(s, 1, '4821');
    expect(lerPin(s, 1)?.erros).toBe(0);
    for (let i = 0; i < TENTATIVAS - 1; i++) await conferirPin(s, 1, '1111');
    expect(await conferirPin(s, 1, '1111')).toEqual({ certo: false, restam: 0 });
  });

  it('é de uma conta só e pode ser tirado', async () => {
    const s = memoria();
    await definirPin(s, 1, '4821');
    expect(lerPin(s, 2)).toBeNull();
    removerPin(s);
    expect(lerPin(s, 1)).toBeNull();
  });
});
