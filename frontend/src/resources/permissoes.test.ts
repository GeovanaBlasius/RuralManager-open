import { describe, expect, it } from 'vitest';
import { clientes, colheitas, culturas, gastos, safras, saidas } from './definicoes';
import { podeExcluir, podeExcluirVendaOuSafra } from './permissoes';

describe('quem pode excluir', () => {
  it('o titular exclui tudo', () => {
    for (const r of [safras, culturas, colheitas, gastos, saidas, clientes]) expect(podeExcluir('PRODUTOR', r)).toBe(true);
    expect(podeExcluirVendaOuSafra('PRODUTOR')).toBe(true);
  });

  it('o operador não exclui safra, cultura, colheita, cliente nem venda', () => {
    for (const r of [safras, culturas, colheitas, clientes]) expect(podeExcluir('OPERADOR', r)).toBe(false);
    expect(podeExcluirVendaOuSafra('OPERADOR')).toBe(false);
  });

  it('o operador ainda apaga um gasto ou uma saída avulsa', () => {
    expect(podeExcluir('OPERADOR', gastos)).toBe(true);
    expect(podeExcluir('OPERADOR', saidas)).toBe(true);
  });
});
