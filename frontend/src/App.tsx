import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { useAuth } from './auth';
import { AdminSuporte } from './pages/AdminSuporte';
import { Cadastros } from './pages/Cadastros';
import { Entrar } from './pages/Entrar';
import { Equipe } from './pages/Equipe';
import { Estoque } from './pages/Estoque';
import { Guia } from './pages/Guia';
import { ConfigurarPin } from './pages/ConfigurarPin';
import { Mais } from './pages/Mais';
import { Painel } from './pages/Painel';
import { Privacidade, Termos } from './pages/Legal';
import { Propriedades } from './pages/Propriedades';
import { RelatorioSafra } from './pages/RelatorioSafra';
import { Vendas } from './pages/Vendas';
import { CrudPagina } from './resources/CrudPagina';
import { clientes, colheitas, culturas, gastos, safras, saidas, suporte } from './resources/definicoes';
import { Layout } from './ui/Layout';

export function App() {
  const { sessao } = useAuth();
  const { pathname } = useLocation();
  // Paginas publicas: abrem com ou sem login (o Google pede os links na tela de consentimento).
  if (pathname === '/privacidade') return <Privacidade />;
  if (pathname === '/termos') return <Termos />;
  if (!sessao) return <Entrar />;
  const atendeChamados = sessao.usuario.perfil === 'ADMIN' || sessao.usuario.perfil === 'SUPORTE';

  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={atendeChamados ? <AdminSuporte /> : <Painel />} />
        <Route path="admin/suporte" element={<AdminSuporte />} />
        <Route path="safras" element={<CrudPagina recurso={safras} />} />
        <Route path="safras/:id/relatorio" element={<RelatorioSafra />} />
        <Route path="lavouras" element={<CrudPagina recurso={culturas} />} />
        <Route path="colheitas" element={<CrudPagina recurso={colheitas} />} />
        <Route path="gastos" element={<CrudPagina recurso={gastos} />} />
        <Route path="saidas" element={<CrudPagina recurso={saidas} />} />
        <Route path="clientes" element={<CrudPagina recurso={clientes} />} />
        <Route path="vendas" element={<Vendas />} />
        <Route path="estoque" element={<Estoque />} />
        <Route path="cadastros" element={<Cadastros />} />
        <Route path="equipe" element={<Equipe />} />
        <Route path="propriedades" element={<Propriedades />} />
        <Route path="suporte" element={<CrudPagina recurso={suporte} />} />
        <Route path="mais" element={<Mais />} />
        <Route path="guia" element={<Guia />} />
        <Route path="pin" element={<ConfigurarPin />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  );
}
