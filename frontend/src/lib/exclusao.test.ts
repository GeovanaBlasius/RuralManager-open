import { describe, expect, it } from 'vitest';
import { oQueVaiJunto } from './exclusao';

describe('aviso antes de excluir', () => {
  it('lista só o que existe, no singular e no plural', () => {
    expect(oQueVaiJunto({ culturas: 1, colheitas: 2, gastos: 3, saidas: 0, itensDeVenda: 2, vendasApagadas: 1, vendasAlteradas: 0 }))
      .toEqual(['1 cultura', '2 colheitas', '3 gastos', '1 venda']);
  });

  it('avisa quando uma venda fica, sem o item desta safra', () => {
    expect(oQueVaiJunto({ culturas: 0, colheitas: 0, gastos: 0, saidas: 0, itensDeVenda: 1, vendasApagadas: 0, vendasAlteradas: 1 }))
      .toEqual(['o item desta safra em 1 venda (o resto da venda fica)']);
  });

  it('nada junto: lista vazia', () => {
    expect(oQueVaiJunto({ culturas: 0, colheitas: 0, gastos: 0, saidas: 0, itensDeVenda: 0, vendasApagadas: 0, vendasAlteradas: 0 })).toEqual([]);
  });
});
