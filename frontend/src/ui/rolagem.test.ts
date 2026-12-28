import { describe, expect, it } from 'vitest';
import { liberarRolagem, travarRolagem } from './componentes';

// Sem navegador: um body falso basta para conferir a regra.
(globalThis as unknown as { document: unknown }).document = { body: { style: { overflow: '' } } };

describe('rolagem com folhas abertas', () => {
  it('uma folha dentro da outra: a página só volta a rolar quando a última fecha', () => {
    travarRolagem(); // formulário de venda
    travarRolagem(); // cadastro de cliente aberto dentro dele
    liberarRolagem();
    expect(document.body.style.overflow).toBe('hidden');
    liberarRolagem();
    expect(document.body.style.overflow).toBe('');
  });
  it('fechar a mais não deixa a página travada', () => {
    liberarRolagem();
    travarRolagem();
    liberarRolagem();
    expect(document.body.style.overflow).toBe('');
  });
});
