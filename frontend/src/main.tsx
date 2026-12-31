import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import { ApiError } from './api/client';
import { App } from './App';
import { AuthProvider } from './auth';
import { ProvedorPropriedade } from './propriedade';
import { acompanharSistema, aplicarTema, lerTema } from './lib/tema';
import { ProvedorAvisos } from './ui/Toast';
import './styles.css';

aplicarTema(lerTema());
acompanharSistema();

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 15_000,
      refetchOnWindowFocus: false,
      // Erro de regra (4xx) nao melhora tentando de novo; so repete falha de rede ou de servidor.
      retry: (tentativas, erro) => !(erro instanceof ApiError && erro.status >= 400 && erro.status < 500) && tentativas < 2,
    },
  },
});

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <AuthProvider>
          <ProvedorPropriedade>
            <ProvedorAvisos>
              <App />
            </ProvedorAvisos>
          </ProvedorPropriedade>
        </AuthProvider>
      </BrowserRouter>
    </QueryClientProvider>
  </StrictMode>,
);
