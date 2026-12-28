import type { ReactNode } from 'react';
import type { Fonte, Opcao } from '../lib/fontes';

export type TipoCampo = 'texto' | 'textarea' | 'numero' | 'dinheiro' | 'data' | 'selecao' | 'documento' | 'telefone';
export type Valores = Record<string, string>;

export interface Campo {
  nome: string;
  rotulo: string;
  tipo: TipoCampo;
  obrigatorio?: boolean;
  dica?: string;
  maxLength?: number;
  /** Para tipo 'selecao': de onde vem a lista. */
  fonte?: Fonte;
  /** Restringe as opcoes conforme o que ja foi preenchido (ex.: lavouras da safra escolhida). */
  filtrar?: (opcao: Opcao, valores: Valores) => boolean;
  /**
   * Para fontes com busca no servidor (colheitas, clientes): filtros extras da listagem a partir do que
   * ja foi preenchido. Devolver null deixa o campo bloqueado ate o campo anterior ser preenchido.
   */
  parametrosBusca?: (valores: Valores) => Record<string, string> | null;
  /** So na criacao: depois de salvo o campo fica travado (o servidor tambem recusa mudar). */
  travadoAoEditar?: boolean;
  /** Campos que devem ser esvaziados quando este muda (ex.: trocar a safra invalida a lavoura escolhida). */
  limpa?: string[];
  /**
   * Para tipo 'selecao' obrigatorio: o que aparece quando ainda nao existe nenhuma opcao (ex.: lancar gasto sem
   * ter safra). Explica o passo que vem antes e leva para ele, em vez de cadastrar a safra no meio do gasto.
   */
  antes?: { texto: string; botao: string; para: string };
}

export interface Linha {
  titulo: string;
  subtitulo?: string;
  destaque?: string;
  detalhes?: string[];
}

export interface Recurso<T extends { id: number }> {
  chave: string;
  titulo: string;
  singular: string;
  caminho: string;
  paginado: boolean;
  textoVazio: string;
  campos: Campo[];
  linha: (r: T) => Linha;
  paraFormulario: (r: T | undefined) => Valores;
  paraPayload: (v: Valores) => unknown;
  /** Icone da tela, repetido em cada linha da lista e no cartao de lista vazia. */
  icone?: ReactNode;
  /** Excluir leva junto o que depende do registro: antes de confirmar, o app mostra o que vai junto. */
  exclusaoEmCascata?: boolean;
  /** So o titular exclui (o operador lanca e corrige, mas nao apaga cadastros). Cascata ja implica isto. */
  soTitularExclui?: boolean;
  /** Filtro de listagem por um select no topo (ex.: so gastos de uma safra). */
  filtro?: { fonte: Fonte; parametro: string; rotulo: string };
  /** A API aceita ?busca= nesta listagem: mostra um campo de busca no topo. */
  busca?: { rotulo: string; dica: string };
  /** Genero da palavra, para "Novo gasto" / "Nova safra" sem o "(a)". */
  feminino?: boolean;
}
