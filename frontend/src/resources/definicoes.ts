import type { Chamado, Cliente, Colheita, Cultura, Gasto, Item, Safra, Saida, Unidade } from '../api/types';
import { dataBr, formatarCpfCnpj, hojeIso, lerDecimal, moeda, numero } from '../lib/formato';
import { Icones } from '../ui/componentes';
import type { Recurso, Valores } from './tipos';

/** Numero do servidor -> texto do campo, com virgula decimal. */
const txt = (n: number | null | undefined): string => (n === null || n === undefined ? '' : String(n).replace('.', ','));
const num = (v: string): number | null => lerDecimal(v);
const id = (v: string): number | null => (v ? Number(v) : null);
const vazioParaNulo = (v: string): string | null => (v.trim() ? v.trim() : null);

export const safras: Recurso<Safra> = {
  chave: 'safras', icone: Icones.safra, exclusaoEmCascata: true, titulo: 'Safras', singular: 'safra', caminho: '/api/safras', paginado: false, feminino: true,
  textoVazio: 'Nenhuma safra ainda.',
  campos: [
    { nome: 'anoInicio', rotulo: 'Ano de início', tipo: 'numero', obrigatorio: true, maxLength: 4 },
    { nome: 'anoFim', rotulo: 'Ano de fim', tipo: 'numero', obrigatorio: true, dica: 'Igual ao início, se a safra for de um ano só.', maxLength: 4 },
    { nome: 'nome', rotulo: 'Nome', tipo: 'texto', maxLength: 40, dica: 'Ex.: Cebola 26/27' },
    { nome: 'descricao', rotulo: 'Descrição', tipo: 'texto', maxLength: 255 },
  ],
  linha: (s) => ({
    titulo: `Safra ${s.rotulo}`,
    // Com nome livre, mostra os anos de verdade logo abaixo.
    subtitulo: s.nome ? `Anos: ${s.anoInicio === s.anoFim ? s.anoInicio : `${s.anoInicio} e ${s.anoFim}`}` : s.descricao ?? undefined,
  }),
  paraFormulario: (s): Valores => ({
    anoInicio: s ? String(s.anoInicio) : String(new Date().getFullYear()),
    anoFim: s ? String(s.anoFim) : String(new Date().getFullYear() + 1),
    nome: s?.nome ?? '',
    descricao: s?.descricao ?? '',
  }),
  paraPayload: (v) => ({
    anoInicio: num(v.anoInicio), anoFim: num(v.anoFim),
    nome: vazioParaNulo(v.nome ?? ''), descricao: vazioParaNulo(v.descricao ?? ''),
  }),
};

export const culturas: Recurso<Cultura> = {
  chave: 'culturas', icone: Icones.cultura, exclusaoEmCascata: true, titulo: 'Culturas', singular: 'cultura', caminho: '/api/culturas', paginado: false, feminino: true,
  textoVazio: 'Nenhuma cultura ainda.',
  filtro: { fonte: 'safras', parametro: 'safraId', rotulo: 'Safra' },
  campos: [
    { nome: 'safraId', rotulo: 'Safra', tipo: 'selecao', fonte: 'safras', obrigatorio: true, travadoAoEditar: true,
      antes: { texto: 'Cadastre a safra antes.', botao: 'Cadastrar safra', para: '/safras?novo=1' } },
    // Primeiro escolhe a cultura na lista (Cebola, Milho...) e depois escreve a variedade.
    { nome: 'produtoId', rotulo: 'Cultura', tipo: 'selecao', fonte: 'produtos', obrigatorio: true },
    { nome: 'variedade', rotulo: 'Variedade', tipo: 'texto', obrigatorio: true, maxLength: 60,
      dica: 'Ex.: Crioula, Bola Precoce' },
    { nome: 'areaHa', rotulo: 'Área (hectares)', tipo: 'numero', obrigatorio: true },
    { nome: 'dataPlantio', rotulo: 'Data do plantio', tipo: 'data', obrigatorio: true },
  ],
  linha: (c) => ({
    titulo: `${c.produtoNome} · ${c.variedade}`, subtitulo: `Safra ${c.safraRotulo}`,
    destaque: `${numero(c.areaHa)} ha`, detalhes: [`Plantio ${dataBr(c.dataPlantio)}`],
  }),
  paraFormulario: (c): Valores => ({
    safraId: c ? String(c.safraId) : '', produtoId: c ? String(c.produtoId) : '', variedade: c?.variedade ?? '',
    areaHa: txt(c?.areaHa), dataPlantio: c?.dataPlantio ?? hojeIso(),
  }),
  paraPayload: (v) => ({
    safraId: id(v.safraId), produtoId: id(v.produtoId), variedade: v.variedade, areaHa: num(v.areaHa), dataPlantio: v.dataPlantio,
  }),
};

export const colheitas: Recurso<Colheita> = {
  chave: 'colheitas', icone: Icones.colheita, exclusaoEmCascata: true, titulo: 'Colheitas', singular: 'colheita', caminho: '/api/colheitas', paginado: true, feminino: true,
  busca: { rotulo: 'Buscar', dica: 'Produto ou variedade' },
  textoVazio: 'Nenhuma colheita ainda.',
  filtro: { fonte: 'culturas', parametro: 'culturaId', rotulo: 'Cultura' },
  campos: [
    { nome: 'culturaId', rotulo: 'Cultura', tipo: 'selecao', fonte: 'culturas', obrigatorio: true, travadoAoEditar: true,
      antes: { texto: 'Cadastre a cultura antes.', botao: 'Cadastrar cultura', para: '/lavouras?novo=1' } },
    { nome: 'unidadeMedidaId', rotulo: 'Unidade de medida', tipo: 'selecao', fonte: 'unidades', obrigatorio: true },
    { nome: 'quantidade', rotulo: 'Quantidade colhida', tipo: 'numero', obrigatorio: true },
    { nome: 'dataColheita', rotulo: 'Data da colheita', tipo: 'data', obrigatorio: true },
  ],
  linha: (c) => ({
    titulo: `${c.produtoNome} · ${c.variedade}`, subtitulo: `Safra ${c.safraRotulo} · ${dataBr(c.dataColheita)}`,
    destaque: `${numero(c.quantidade)} ${c.unidadeSigla}`,
    // So o que ja saiu aparece; o que importa no dia a dia e quanto ainda tem.
    detalhes: [
      `Em estoque ${numero(c.estoque)} ${c.unidadeSigla}`,
      ...(c.vendido > 0 ? [`Vendido ${numero(c.vendido)}`] : []),
      ...(c.destinado > 0 ? [`Outras saídas ${numero(c.destinado)}`] : []),
    ],
  }),
  paraFormulario: (c): Valores => ({
    culturaId: c ? String(c.culturaId) : '', unidadeMedidaId: c ? String(c.unidadeMedidaId) : '',
    quantidade: txt(c?.quantidade), dataColheita: c?.dataColheita ?? hojeIso(),
  }),
  paraPayload: (v) => ({
    culturaId: id(v.culturaId), unidadeMedidaId: id(v.unidadeMedidaId), quantidade: num(v.quantidade), dataColheita: v.dataColheita,
  }),
};

export const gastos: Recurso<Gasto> = {
  chave: 'gastos', icone: Icones.gasto, titulo: 'Gastos', singular: 'gasto', caminho: '/api/gastos', paginado: true,
  textoVazio: 'Nenhum gasto ainda.',
  filtro: { fonte: 'safras', parametro: 'safraId', rotulo: 'Safra' },
  campos: [
    // Primeiro o que todo gasto tem; a cultura e a colheita vem por ultimo e so quando o gasto for delas.
    { nome: 'safraId', rotulo: 'Safra', tipo: 'selecao', fonte: 'safras', obrigatorio: true, travadoAoEditar: true,
      limpa: ['culturaId', 'colheitaId'],
      antes: { texto: 'Cadastre a safra antes.', botao: 'Cadastrar safra', para: '/safras?novo=1' } },
    { nome: 'categoriaGastoId', rotulo: 'Categoria', tipo: 'selecao', fonte: 'categorias', obrigatorio: true },
    { nome: 'descricao', rotulo: 'Descrição', tipo: 'texto', maxLength: 160, dica: 'Em branco: usa o nome da categoria.' },
    { nome: 'valor', rotulo: 'Valor (R$)', tipo: 'dinheiro', obrigatorio: true },
    { nome: 'dataGasto', rotulo: 'Data', tipo: 'data', obrigatorio: true },
    { nome: 'culturaId', rotulo: 'Cultura', tipo: 'selecao', fonte: 'culturas', limpa: ['colheitaId'],
      dica: 'Em branco: gasto geral da safra.',
      filtrar: (o, v) => !!v.safraId && o.dados?.safraId === v.safraId },
    { nome: 'colheitaId', rotulo: 'Colheita', tipo: 'selecao', fonte: 'colheitas',
      parametrosBusca: (v) => (v.culturaId ? { culturaId: v.culturaId } : null) },
  ],
  linha: (g) => ({
    // Sem descricao, o gasto leva o nome da categoria: nao repete a mesma palavra duas vezes.
    titulo: g.descricao,
    subtitulo: [g.descricao === g.categoriaNome ? null : g.categoriaNome, g.culturaNome ?? 'Gasto geral da safra']
      .filter(Boolean).join(' · '),
    destaque: moeda(g.valor), detalhes: [dataBr(g.dataGasto), `Safra ${g.safraRotulo}`],
  }),
  paraFormulario: (g): Valores => ({
    safraId: g ? String(g.safraId) : '', culturaId: g?.culturaId ? String(g.culturaId) : '',
    colheitaId: g?.colheitaId ? String(g.colheitaId) : '', categoriaGastoId: g ? String(g.categoriaGastoId) : '',
    descricao: g?.descricao ?? '', valor: txt(g?.valor), dataGasto: g?.dataGasto ?? hojeIso(),
  }),
  paraPayload: (v) => ({
    safraId: id(v.safraId), culturaId: id(v.culturaId), colheitaId: id(v.colheitaId),
    categoriaGastoId: id(v.categoriaGastoId), descricao: v.descricao, valor: num(v.valor), dataGasto: v.dataGasto,
  }),
};

export const saidas: Recurso<Saida> = {
  chave: 'saidas', icone: Icones.saida, titulo: 'Outras saídas', singular: 'saída', caminho: '/api/saidas', paginado: true, feminino: true,
  textoVazio: 'Nenhuma saída ainda. Consumo, semente guardada, perda ou doação entram aqui.',
  campos: [
    { nome: 'colheitaId', rotulo: 'Colheita', tipo: 'selecao', fonte: 'colheitas', obrigatorio: true, travadoAoEditar: true },
    { nome: 'destinoId', rotulo: 'Destino', tipo: 'selecao', fonte: 'destinos', obrigatorio: true },
    { nome: 'quantidade', rotulo: 'Quantidade', tipo: 'numero', obrigatorio: true, dica: 'Na mesma unidade da colheita.' },
    { nome: 'dataSaida', rotulo: 'Data', tipo: 'data', obrigatorio: true },
    { nome: 'observacao', rotulo: 'Observação', tipo: 'texto', maxLength: 160 },
  ],
  linha: (s) => ({
    titulo: `${s.produtoNome} → ${s.destinoNome}`, subtitulo: dataBr(s.dataSaida),
    destaque: `${numero(s.quantidade)} ${s.unidadeSigla}`, detalhes: s.observacao ? [s.observacao] : undefined,
  }),
  paraFormulario: (s): Valores => ({
    colheitaId: s ? String(s.colheitaId) : '', destinoId: s ? String(s.destinoId) : '',
    quantidade: txt(s?.quantidade), dataSaida: s?.dataSaida ?? hojeIso(), observacao: s?.observacao ?? '',
  }),
  paraPayload: (v) => ({
    colheitaId: id(v.colheitaId), destinoId: id(v.destinoId), quantidade: num(v.quantidade),
    dataSaida: v.dataSaida, observacao: vazioParaNulo(v.observacao ?? ''),
  }),
};

export const clientes: Recurso<Cliente> = {
  chave: 'clientes', soTitularExclui: true, icone: Icones.pessoas, titulo: 'Clientes', singular: 'cliente', caminho: '/api/clientes', paginado: true,
  busca: { rotulo: 'Buscar cliente', dica: 'Nome do cliente' },
  textoVazio: 'Nenhum cliente ainda.',
  campos: [
    { nome: 'nome', rotulo: 'Nome ou razão social', tipo: 'texto', obrigatorio: true, maxLength: 120 },
    { nome: 'cpfCnpj', rotulo: 'CPF ou CNPJ', tipo: 'documento', obrigatorio: true, maxLength: 18, dica: 'Só os números ou com pontuação.' },
    { nome: 'telefone', rotulo: 'Telefone', tipo: 'telefone', maxLength: 20 },
    { nome: 'endereco', rotulo: 'Endereço', tipo: 'texto', maxLength: 160 },
  ],
  linha: (c) => ({ titulo: c.nome, subtitulo: formatarCpfCnpj(c.cpfCnpj), detalhes: c.telefone ? [c.telefone] : undefined }),
  paraFormulario: (c): Valores => ({
    nome: c?.nome ?? '', cpfCnpj: c ? formatarCpfCnpj(c.cpfCnpj) : '', telefone: c?.telefone ?? '', endereco: c?.endereco ?? '',
  }),
  paraPayload: (v) => ({
    nome: v.nome, cpfCnpj: v.cpfCnpj, telefone: vazioParaNulo(v.telefone ?? ''), endereco: vazioParaNulo(v.endereco ?? ''),
  }),
};

export const suporte: Recurso<Chamado> = {
  chave: 'suporte', titulo: 'Suporte', singular: 'chamado', caminho: '/api/suporte', paginado: false,
  textoVazio: 'Nenhum chamado ainda. Relate um problema para a gente melhorar o sistema.',
  campos: [
    { nome: 'titulo', rotulo: 'Título', tipo: 'texto', obrigatorio: true, maxLength: 120,
      dica: 'Resuma o problema em poucas palavras.' },
    { nome: 'descricao', rotulo: 'Descrição', tipo: 'textarea', obrigatorio: true, maxLength: 2000,
      dica: 'Conte o que esperava e o que deu errado. Sem senha nem dados de outras pessoas: o texto, '
        + 'sem nome, e-mail, telefone e documentos, pode virar uma tarefa pública no GitHub do projeto. '
        + 'Assuntos de segurança ficam só com a equipe.' },
  ],
  linha: (c) => ({
    titulo: c.titulo,
    subtitulo: `${c.status === 'RESOLVIDO' ? 'Resolvido' : 'Aberto'} · ${dataBr(c.criadoEm)}`
      + (c.sensivel ? ' · só com a equipe' : c.issueUrl ? ' · no GitHub' : ''),
    detalhes: [c.descricao],
  }),
  paraFormulario: (c): Valores => ({ titulo: c?.titulo ?? '', descricao: c?.descricao ?? '' }),
  paraPayload: (v) => ({ titulo: v.titulo, descricao: v.descricao }),
};

// ---------------------- catalogos compartilhados ----------------------

function catalogo(chave: string, titulo: string, singular: string, caminho: string): Recurso<Item> {
  return {
    chave, titulo, singular, caminho, paginado: false, textoVazio: `Nenhum item em ${titulo.toLowerCase()}.`,
    feminino: singular === 'categoria',
    campos: [{ nome: 'nome', rotulo: 'Nome', tipo: 'texto', obrigatorio: true, maxLength: 60 }],
    linha: (i) => ({ titulo: i.nome }),
    paraFormulario: (i): Valores => ({ nome: i?.nome ?? '' }),
    paraPayload: (v) => ({ nome: v.nome }),
  };
}

export const catalogoProdutos = catalogo('cat-produtos', 'Produtos', 'produto', '/api/produtos');
export const catalogoCategorias = catalogo('cat-categorias', 'Categorias de gasto', 'categoria', '/api/categorias-gasto');
export const catalogoDestinos = catalogo('cat-destinos', 'Destinos', 'destino', '/api/destinos');

export const catalogoUnidades: Recurso<Unidade> = {
  chave: 'cat-unidades', titulo: 'Unidades de medida', singular: 'unidade', caminho: '/api/unidades', paginado: false, feminino: true,
  textoVazio: 'Nenhuma unidade.',
  campos: [
    { nome: 'nome', rotulo: 'Nome', tipo: 'texto', obrigatorio: true, maxLength: 40 },
    { nome: 'sigla', rotulo: 'Sigla', tipo: 'texto', obrigatorio: true, maxLength: 10 },
    { nome: 'fatorKg', rotulo: 'Quanto pesa, em quilos', tipo: 'numero',
      dica: 'Ex.: saca de 60 kg → 60. Deixe vazio para unidade sem peso (unidade, dúzia).' },
  ],
  linha: (u) => ({ titulo: u.nome, subtitulo: u.sigla, destaque: u.fatorKg ? `${numero(u.fatorKg, 0)} kg` : 'sem peso' }),
  paraFormulario: (u): Valores => ({ nome: u?.nome ?? '', sigla: u?.sigla ?? '', fatorKg: txt(u?.fatorKg) }),
  paraPayload: (v) => ({ nome: v.nome, sigla: v.sigla, fatorKg: num(v.fatorKg ?? '') }),
};
