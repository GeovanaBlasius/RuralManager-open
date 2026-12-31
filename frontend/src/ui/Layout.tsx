import type { ReactNode } from 'react';
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../auth';
import { AvisosDeConexao } from './AvisosDeConexao';
import { Icones } from './componentes';
import { useOpcoes } from '../lib/fontes';
import { BloqueioPin } from './BloqueioPin';
import { BotaoSair } from './BotaoSair';
import { SeletorPropriedade } from './SeletorPropriedade';
import { usePropriedade } from '../propriedade';

const PRINCIPAIS: { para: string; rotulo: string; icone: ReactNode; fim?: boolean }[] = [
  { para: '/', rotulo: 'Início', icone: Icones.inicio, fim: true },
  { para: '/gastos', rotulo: 'Gastos', icone: Icones.gasto },
  { para: '/colheitas', rotulo: 'Colheitas', icone: Icones.colheita },
  { para: '/vendas', rotulo: 'Vendas', icone: Icones.venda },
  { para: '/mais', rotulo: 'Mais', icone: Icones.mais },
];

const SECUNDARIOS: { para: string; rotulo: string; icone: ReactNode; grupo: string }[] = [
  { para: '/safras', rotulo: 'Safras', icone: Icones.safra, grupo: 'Cadastros' },
  { para: '/lavouras', rotulo: 'Culturas', icone: Icones.cultura, grupo: 'Cadastros' },
  { para: '/clientes', rotulo: 'Clientes', icone: Icones.pessoas, grupo: 'Cadastros' },
  { para: '/cadastros', rotulo: 'Catálogos', icone: Icones.lista, grupo: 'Cadastros' },
  { para: '/saidas', rotulo: 'Outras saídas', icone: Icones.saida, grupo: 'Operação' },
  { para: '/estoque', rotulo: 'Estoque', icone: Icones.estoque, grupo: 'Operação' },
  { para: '/guia', rotulo: 'Guia de uso', icone: Icones.guia, grupo: 'Conta' },
  { para: '/pin', rotulo: 'PIN do app', icone: Icones.cadeado, grupo: 'Conta' },
  { para: '/suporte', rotulo: 'Suporte', icone: Icones.suporte, grupo: 'Conta' },
];

export const LINKS_SECUNDARIOS = SECUNDARIOS;

const ADMIN_LINKS: { para: string; rotulo: string; icone: ReactNode; fim?: boolean }[] = [
  { para: '/', rotulo: 'Painel de suporte', icone: Icones.suporte, fim: true },
  { para: '/suporte', rotulo: 'Meus chamados', icone: Icones.suporte },
];

const RELATORIO = /^\/safras\/\d+\/relatorio/;

/** Para onde o botao "voltar" do topo leva nas telas que nao estao na barra de baixo. */
export function destinoVoltar(pathname: string): { para: string; rotulo: string } | null {
  if (RELATORIO.test(pathname)) return { para: '/', rotulo: 'Início' };
  if (pathname === '/equipe' || pathname === '/propriedades' || SECUNDARIOS.some((l) => pathname.startsWith(l.para))) return { para: '/mais', rotulo: 'Mais' };
  return null;
}

/**
 * Busca as listas de escolha ao abrir o app com internet. Assim, se o sinal cair na roca, o formulario de
 * gasto e de colheita ainda abre com as safras, culturas, categorias e unidades (guardadas cifradas).
 */
function PreCarregarListas() {
  useOpcoes('safras'); useOpcoes('culturas'); useOpcoes('categorias'); useOpcoes('unidades'); useOpcoes('destinos');
  return null;
}

export function Layout() {
  const { sessao } = useAuth();
  const { semNenhuma } = usePropriedade();
  const { pathname } = useLocation();
  const ehProdutor = sessao?.usuario.perfil === 'PRODUTOR';
  const ehProdutorOuOperador = ehProdutor || sessao?.usuario.perfil === 'OPERADOR';
  // ADMIN e SUPORTE atendem os chamados e nao tem produtor: so o painel de suporte no menu.
  const ehAdmin = sessao?.usuario.perfil === 'ADMIN' || sessao?.usuario.perfil === 'SUPORTE';
  const principais = ehAdmin ? ADMIN_LINKS : PRINCIPAIS;
  const secundarios = ehAdmin ? [] : SECUNDARIOS;
  const voltar = ehAdmin ? null : destinoVoltar(pathname);
  const primeiroNome = sessao?.usuario.nome.split(' ')[0] ?? '';

  const classe = ({ isActive }: { isActive: boolean }) => (isActive ? 'ativo' : undefined);
  const grupos = ['Cadastros', 'Operação', 'Conta'];

  return (
    <BloqueioPin>
    <div className="app">
      <a href="#conteudo" className="pular-para-conteudo">Pular para o conteúdo</a>
      <nav className="nav-lateral" aria-label="Menu">
        <div className="marca">RuralManager</div>
        {principais.filter((l) => l.para !== '/mais').map((l) => (
          <NavLink key={l.para} to={l.para} end={l.fim} className={classe}>{l.icone}{l.rotulo}</NavLink>
        ))}
        {grupos.map((g) => {
          const links = secundarios.filter((l) => l.grupo === g);
          if (links.length === 0) return null;
          return (
            <div key={g} role="group" aria-label={g} style={{ display: 'grid', gap: 4 }}>
              <div className="grupo">{g}</div>
              {links.map((l) => (
                <NavLink key={l.para} to={l.para} className={classe}>{l.icone}{l.rotulo}</NavLink>
              ))}
              {g === 'Conta' && ehProdutor && <NavLink to="/equipe" className={classe}>{Icones.pessoas}Equipe</NavLink>}
              {g === 'Conta' && <NavLink to="/mais" className={classe}>{Icones.engrenagem}Aparência e app</NavLink>}
            </div>
          );
        })}
        <div className="rodape-nav">
          <div className="quem" title={sessao?.usuario.email}>{sessao?.usuario.nome}</div>
          <BotaoSair className="btn secundario" />
        </div>
      </nav>

      <div className="principal">
        <header className="topo">
          {voltar && (
            <Link to={voltar.para} className="voltar" aria-label={`Voltar para ${voltar.rotulo}`}>{Icones.voltar}</Link>
          )}
          {/* O titulo da tela ja aparece grande logo abaixo (h1 da pagina); aqui fica so a marca. */}
          <div className="titulo-topo"><span className="marca">RuralManager</span></div>
          {primeiroNome && <span className="usuario">{primeiroNome}</span>}
        </header>
        <main className="conteudo" id="conteudo" tabIndex={-1}>
          {ehProdutorOuOperador && <SeletorPropriedade />}
          {ehProdutorOuOperador && semNenhuma && (
            <div className="aviso erro" role="alert">
              O titular da conta ainda não liberou nenhuma propriedade para você. Quem libera é o titular, na tela Equipe.
            </div>
          )}
          <AvisosDeConexao />
          {ehProdutorOuOperador && <PreCarregarListas />}
          <Outlet />
        </main>
      </div>

      <nav className="nav-inferior" aria-label="Principal" style={{ gridTemplateColumns: `repeat(${principais.length}, minmax(0, 1fr))` }}>
        {principais.map((l) => (
          <NavLink key={l.para} to={l.para} end={l.fim} className={classe}>{l.icone}{l.rotulo}</NavLink>
        ))}
      </nav>
    </div>
    </BloqueioPin>
  );
}
