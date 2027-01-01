import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';
import { VitePWA } from 'vite-plugin-pwa';

export default defineConfig({
  plugins: [
    react(),
    VitePWA({
      registerType: 'autoUpdate',
      includeAssets: ['icon.svg'],
      manifest: {
        id: '/',
        name: 'RuralManager',
        short_name: 'RuralManager',
        categories: ['business', 'productivity', 'finance'],
        description: 'Gestão de safras, gastos, colheitas e vendas para o produtor rural.',
        lang: 'pt-BR',
        start_url: '/',
        scope: '/',
        display: 'standalone',
        // 'any': no celular gira normal; no computador e no tablet a janela instalada nao fica travada em pe.
        orientation: 'any',
        background_color: '#111714',
        theme_color: '#1d5a3a',
        icons: [
          { src: 'icon-192.png', sizes: '192x192', type: 'image/png' },
          { src: 'icon-512.png', sizes: '512x512', type: 'image/png' },
          { src: 'icon-maskable-512.png', sizes: '512x512', type: 'image/png', purpose: 'maskable' },
        ],
        // Atalhos do icone instalado (toque e segure no celular, botao direito no computador).
        shortcuts: [
          { name: 'Lançar gasto', short_name: 'Gasto', url: '/gastos?novo=1', icons: [{ src: 'icon-192.png', sizes: '192x192' }] },
          { name: 'Registrar colheita', short_name: 'Colheita', url: '/colheitas?novo=1', icons: [{ src: 'icon-192.png', sizes: '192x192' }] },
          { name: 'Registrar venda', short_name: 'Venda', url: '/vendas?novo=1', icons: [{ src: 'icon-192.png', sizes: '192x192' }] },
        ],
      },
      workbox: {
        // O app em si funciona offline (abre e mostra a tela), mas os DADOS nunca ficam em cache:
        // dado financeiro desatualizado ou de outra conta e pior do que um aviso de "sem conexão".
        navigateFallbackDenylist: [/^\/api\//],
        runtimeCaching: [],
      },
    }),
  ],
  server: {
    port: 5173,
    // Em desenvolvimento a API roda em outra porta; o proxy evita CORS e mantem o front sem URL fixa.
    proxy: { '/api': 'http://localhost:8080' },
  },
  // css.include: o teste de contraste le o styles.css como texto (?raw).
  test: { environment: 'node', css: { include: [/styles\.css/] } },
});
