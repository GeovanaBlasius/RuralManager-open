import type { Recurso } from './tipos';

type Perfil = 'ADMIN' | 'PRODUTOR' | 'OPERADOR' | 'SUPORTE' | undefined;

/**
 * Exclusoes que levam outros dados junto (safra, cultura, colheita) e as de cadastros (clientes) sao so do
 * titular. O operador lanca e corrige, e pode apagar um gasto ou uma saida avulsa. O servidor confere de novo.
 */
export function podeExcluir(perfil: Perfil, recurso: Pick<Recurso<{ id: number }>, 'exclusaoEmCascata' | 'soTitularExclui'>): boolean {
  if (perfil !== 'OPERADOR') return true;
  return !(recurso.exclusaoEmCascata || recurso.soTitularExclui);
}

/** Vendas e a safra inteira (pelo relatorio) tambem so o titular exclui. */
export function podeExcluirVendaOuSafra(perfil: Perfil): boolean {
  return perfil !== 'OPERADOR';
}
