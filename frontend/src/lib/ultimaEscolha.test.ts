import { describe, expect, it } from 'vitest';
import { lembrarEscolhas, valoresSugeridos } from './ultimaEscolha';

function memoria() {
  const m = new Map<string, string>();
  return { getItem: (k: string) => m.get(k) ?? null, setItem: (k: string, v: string) => void m.set(k, v) };
}

describe('última escolha', () => {
  it('lembra a safra por usuário e sugere no próximo formulário que tiver o campo', () => {
    const arm = memoria();
    lembrarEscolhas(arm, 7, { safraId: '3', descricao: 'Diesel' });
    expect(valoresSugeridos(arm, 7, ['safraId', 'valor'])).toEqual({ safraId: '3' });
    expect(valoresSugeridos(arm, 8, ['safraId'])).toEqual({}); // outro usuario no mesmo aparelho
    expect(valoresSugeridos(arm, 7, ['colheitaId'])).toEqual({}); // formulario sem safra
  });

  it('lembra separado por propriedade', () => {
    const arm = memoria();
    lembrarEscolhas(arm, 7, { safraId: '3' }, 10);
    lembrarEscolhas(arm, 7, { safraId: '9' }, 20);
    expect(valoresSugeridos(arm, 7, ['safraId'], undefined, 10)).toEqual({ safraId: '3' });
    expect(valoresSugeridos(arm, 7, ['safraId'], undefined, 20)).toEqual({ safraId: '9' });
    expect(valoresSugeridos(arm, 7, ['safraId'], undefined, 30)).toEqual({});
  });

  it('o filtro da tela vence a lembrança', () => {
    const arm = memoria();
    lembrarEscolhas(arm, 1, { safraId: '3' });
    expect(valoresSugeridos(arm, 1, ['safraId'], { parametro: 'safraId', valor: '5' })).toEqual({ safraId: '5' });
    expect(valoresSugeridos(arm, 1, ['culturaId'], { parametro: 'culturaId', valor: '9' })).toEqual({ culturaId: '9' });
  });

  it('não quebra com armazenamento bloqueado', () => {
    const quebrado = { getItem: () => { throw new Error('x'); }, setItem: () => { throw new Error('x'); } };
    expect(() => lembrarEscolhas(quebrado, 1, { safraId: '1' })).not.toThrow();
    expect(valoresSugeridos(quebrado, 1, ['safraId'])).toEqual({});
  });
});
