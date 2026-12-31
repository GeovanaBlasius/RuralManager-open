export interface Pagina<T> {
  itens: T[];
  pagina: number;
  tamanho: number;
  total: number;
  totalPaginas: number;
}

export interface AuthResponse {
  token: string;
  tipo: string;
  expiraEmSegundos: number;
  usuario: import('./sessao').Usuario;
}

export interface ProdutividadeSafra {
  safraId: number; safra: string; produto: string; areaHa: number; colhidoKg: number; produtividadeKgHa: number;
}

export interface CadastroResponse {
  email: string;
  verificacaoPendente: boolean;
  emailEnviado: boolean;
  sessao: AuthResponse | null;
}

export interface Item { id: number; nome: string }
export interface Unidade { id: number; nome: string; sigla: string; fatorKg: number | null }

export interface Safra { id: number; anoInicio: number; anoFim: number; nome: string | null; rotulo: string; descricao: string | null }
export interface Cultura {
  id: number; safraId: number; safraRotulo: string; produtoId: number; produtoNome: string;
  variedade: string; areaHa: number; dataPlantio: string;
}
export interface Colheita {
  id: number; culturaId: number; produtoNome: string; variedade: string; safraRotulo: string;
  unidadeMedidaId: number; unidadeSigla: string; quantidade: number; dataColheita: string;
  vendido: number; destinado: number; estoque: number;
}
export interface Gasto {
  id: number; safraId: number; safraRotulo: string; culturaId: number | null; culturaNome: string | null;
  colheitaId: number | null; categoriaGastoId: number; categoriaNome: string; descricao: string;
  valor: number; dataGasto: string;
}
export interface Saida {
  id: number; colheitaId: number; produtoNome: string; unidadeSigla: string; destinoId: number;
  destinoNome: string; quantidade: number; dataSaida: string; observacao: string | null;
}
export interface Cliente { id: number; nome: string; cpfCnpj: string; telefone: string | null; endereco: string | null }
export interface ItemVenda {
  id: number; colheitaId: number; produtoNome: string; variedade: string; unidadeSigla: string;
  quantidade: number; precoUnitario: number; subtotal: number;
}
export interface Venda { id: number; clienteId: number; clienteNome: string; dataCompra: string; total: number; itens: ItemVenda[] }
export interface UsuarioConta { id: number; nome: string; email: string; perfil: string; ativo: boolean; ultimoAcesso: string | null }
export interface Chamado {
  id: number; titulo: string; descricao: string; status: 'ABERTO' | 'RESOLVIDO';
  nomeUsuario: string; emailUsuario: string; criadoEm: string;
  /** Assunto de seguranca ou de dados pessoais: fica so no sistema, nunca vira issue. */
  sensivel: boolean;
  /** Issue publica no GitHub, quando ja criada. */
  issueUrl: string | null;
}

export interface ResumoSafra {
  safraId: number; rotulo: string; culturas: number; areaHa: number; custo: number; receita: number; lucro: number;
}
/** Ano oficial = ano da data da colheita. */
export interface AnoDaColheita { ano: number; colheitas: number; receita: number }
export interface Painel {
  totalSafras: number; custoTotal: number; receitaTotal: number; lucroTotal: number; safras: ResumoSafra[];
  porAnoDaColheita: AnoDaColheita[];
}
export interface DesempenhoCultura {
  culturaId: number; produto: string; variedade: string; areaHa: number; colhidoKg: number | null;
  possuiColheitaSemPeso: boolean; produtividadeKgHa: number | null; custo: number; custoPorHa: number;
  receita: number; receitaPorHa: number; lucro: number; roiPercentual: number | null;
}
export interface GastoPorCategoria { categoria: string; total: number; percentual: number }
export interface RelatorioSafra {
  safraId: number; rotulo: string; areaTotalHa: number; custoTotal: number; custoGeral: number;
  receitaTotal: number; lucro: number; margemPercentual: number;
  culturas: DesempenhoCultura[]; gastosPorCategoria: GastoPorCategoria[];
  /** Anos das datas de colheita desta safra (o ano oficial de cada colheita). */
  anosDaColheita: number[];
}
export interface EstoqueColheita {
  colheitaId: number; produto: string; variedade: string; safra: string; dataColheita: string; anoDaColheita: number;
  unidade: string; colhido: number; vendido: number; destinado: number; estoque: number;
}
export interface Propriedade {
  id: number;
  nome: string;
  municipio: string | null;
  uf: string | null;
  localidade: string | null;
  areaHa: number | null;
  observacoes: string | null;
  papel: 'TITULAR' | 'OPERADOR';
  padrao: boolean;
  podeLancar: boolean;
  podeEditar: boolean;
  podeVerValores: boolean;
}
/** Em quais propriedades uma pessoa da equipe entra, e o que pode fazer em cada uma. */
export interface AcessoDaEquipe {
  propriedadeId: number; nome: string; ativo: boolean; podeLancar: boolean; podeEditar: boolean; podeVerValores: boolean;
}
export interface PreviaExclusaoPropriedade {
  nome: string; safras: number; culturas: number; colheitas: number; gastos: number; saidas: number;
  clientes: number; vendas: number; pessoasComAcesso: number;
}
