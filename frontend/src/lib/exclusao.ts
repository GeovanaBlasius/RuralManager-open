/** O que vai junto quando uma safra, cultura ou colheita e excluida (GET .../{id}/exclusao). */
export interface PreviaExclusao {
  culturas: number;
  colheitas: number;
  gastos: number;
  saidas: number;
  itensDeVenda: number;
  vendasApagadas: number;
  vendasAlteradas: number;
}

const plural = (n: number, um: string, varios: string) => `${n} ${n === 1 ? um : varios}`;

/** Lista curta do que vai junto, so com o que existe. Ex.: ["1 cultura", "2 gastos", "1 venda"]. */
export function oQueVaiJunto(p: PreviaExclusao): string[] {
  const r: string[] = [];
  if (p.culturas) r.push(plural(p.culturas, 'cultura', 'culturas'));
  if (p.colheitas) r.push(plural(p.colheitas, 'colheita', 'colheitas'));
  if (p.gastos) r.push(plural(p.gastos, 'gasto', 'gastos'));
  if (p.saidas) r.push(plural(p.saidas, 'saída', 'saídas'));
  if (p.vendasApagadas) r.push(plural(p.vendasApagadas, 'venda', 'vendas'));
  if (p.vendasAlteradas) {
    r.push(`${p.vendasAlteradas === 1 ? 'o item desta safra em 1 venda' : `os itens desta safra em ${p.vendasAlteradas} vendas`} (o resto da venda fica)`);
  }
  return r;
}
