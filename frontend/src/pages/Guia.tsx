import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { Icones } from '../ui/componentes';

/**
 * Guia de uso para consultar no campo. Faz parte do app, entao abre sem internet depois da primeira
 * visita. Segue a ordem do dia a dia: safra, cultura, gasto, colheita e venda.
 */
interface Secao { id: string; titulo: string; icone: ReactNode; para?: string; itens: [string, string][] }

const SECOES: Secao[] = [
  {
    id: 'safra', titulo: '1. Safra', icone: Icones.safra, para: '/safras?novo=1',
    itens: [
      ['Quando', 'Uma vez por safra, antes de tudo.'],
      ['Anos', 'Um ano só (2026) ou dois, quando atravessa o ano (2026 e 2027), como a cebola.'],
      ['Nome', 'Opcional. O jeito que vocês chamam, ex.: Cebola 26/27.'],
      ['Ano oficial', 'É o ano em que cada colheita foi feita.'],
    ],
  },
  {
    id: 'cultura', titulo: '2. Cultura', icone: Icones.cultura, para: '/lavouras?novo=1',
    itens: [
      ['Quando', 'Depois do plantio, uma vez por cultura.'],
      ['Cultura', 'Escolha na lista, ex.: Cebola.'],
      ['Variedade', 'Escreva, ex.: Crioula ou Bola Precoce.'],
      ['Área', 'Em hectares, ex.: 2,5.'],
      ['Data do plantio', 'O dia do transplante ou da semeadura.'],
    ],
  },
  {
    id: 'gasto', titulo: '3. Gasto', icone: Icones.gasto, para: '/gastos?novo=1',
    itens: [
      ['Quando', 'Sempre que gastar: adubo, diesel, diária, semente.'],
      ['Mínimo', 'Categoria e valor. A safra e a data já vêm preenchidas.'],
      ['Descrição', 'Opcional. Em branco, fica o nome da categoria.'],
      ['Cultura', 'Só se o gasto for de uma cultura. Em branco, vale para a safra toda.'],
      ['Diarista', 'Categoria Mão de obra.'],
    ],
  },
  {
    id: 'colheita', titulo: '4. Colheita', icone: Icones.colheita, para: '/colheitas?novo=1',
    itens: [
      ['Quando', 'A cada dia ou lote colhido.'],
      ['Unidade', 'Caixa, saca ou quilo. O app lembra a última usada.'],
      ['Quantidade', 'Quanto saiu da roça nesse dia.'],
    ],
  },
  {
    id: 'venda', titulo: '5. Venda', icone: Icones.venda, para: '/vendas?novo=1',
    itens: [
      ['Quando', 'Depois de colher, a cada venda.'],
      ['Cliente', 'Quem comprou. Dá para cadastrar ali mesmo.'],
      ['Itens', 'De qual colheita, quanto e o preço por unidade.'],
    ],
  },
  {
    id: 'outros', titulo: 'Outras coisas', icone: Icones.mais,
    itens: [
      ['Outras saídas', 'O que não foi vendido: consumo, semente guardada, perda, doação.'],
      ['Estoque', 'Quanto ainda tem de cada colheita.'],
      ['Lucro da safra', 'No Início, toque na safra: lá aparece tudo o que é dela.'],
      ['Excluir', 'Excluir a safra apaga junto culturas, colheitas, gastos, saídas e vendas dela. Antes, o app mostra o que vai junto. Os clientes ficam.'],
      ['Sem internet', 'Gasto e colheita ficam guardados no aparelho, cifrados, e vão sozinhos quando o sinal voltar. Abra o app com internet pelo menos uma vez antes de ir para a roça.'],
      ['Instalado ou no navegador', 'Funciona nos dois. Instalado é mais garantido: no iPhone, o Safari apaga os dados de sites não instalados depois de uns dias sem uso.'],
      ['Instalar no Android', 'No Chrome: menu ⋮, depois Instalar app.'],
      ['Instalar no iPhone', 'No Safari: botão Compartilhar, depois Adicionar à Tela de Início.'],
      ['Não saia com pendente', 'Sair da conta apaga o que ainda não foi enviado. O app avisa antes.'],
      ['PIN do app', 'Mais > PIN do app. Pede os números ao abrir. Bom para celular emprestado.'],
      ['Dúvida ou erro', 'Mais > Suporte.'],
    ],
  },
  {
    id: 'propriedades', titulo: 'Propriedades', icone: Icones.local, para: '/propriedades',
    itens: [
      ['O que é', 'Cada propriedade tem as próprias safras, culturas, gastos, colheitas, clientes e vendas.'],
      ['Qual está em uso', 'Aparece no alto de todas as telas. Com mais de uma, troque ali mesmo.'],
      ['Padrão', 'A que abre primeiro. Cada pessoa escolhe a sua em Mais > Propriedades.'],
      ['Sem internet', 'O lançamento vai para a propriedade em que você estava, mesmo se trocar depois.'],
      ['Excluir', 'Só o titular, com a senha. Antes, o app mostra tudo o que vai junto.'],
      ['Equipe', 'Em Equipe, o titular escolhe em quais propriedades cada pessoa entra e se ela pode lançar, corrigir e ver valores.'],
    ],
  },
];

export function Guia() {
  return (
    <>
      <div className="cabecalho-pagina"><h1>Guia de uso</h1></div>
      <nav className="guia-indice" aria-label="Partes do guia">
        {SECOES.map((s) => <a key={s.id} href={`#guia-${s.id}`}>{s.icone}<span>{s.titulo.replace(/^\d\. /, '')}</span></a>)}
      </nav>
      {SECOES.map((s) => (
        <section key={s.id} id={`guia-${s.id}`} className="cartao guia-secao">
          <h2>{s.icone}{s.titulo}</h2>
          <dl>
            {s.itens.map(([t, d]) => (
              <div key={t}><dt>{t}</dt><dd>{d}</dd></div>
            ))}
          </dl>
          {s.para && <Link className="btn secundario pequeno" to={s.para}>Abrir</Link>}
        </section>
      ))}
    </>
  );
}
