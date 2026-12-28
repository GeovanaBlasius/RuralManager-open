# Histórico de mudanças

Tudo o que muda para quem usa ou para quem mantém o RuralManager fica registrado aqui, do mais novo
para o mais antigo. Quem abre um PR acrescenta uma linha na seção **Ainda não publicado** (veja o
[CONTRIBUTING](CONTRIBUTING.md#10-documentar-tudo-o-que-mudou)).

## Ainda não publicado

### React 19
- React e React DOM 18 → 19 (com os tipos), TanStack Query 5.59 → 5.109. Uma linha de código mudou (`useRef` com valor inicial, como o React 19 pede).

### Ferramentas do front atualizadas
- Vite 5 → 8, @vitejs/plugin-react 4 → 6, Vitest 2 → 5, vite-plugin-pwa 0.20 → 2, TypeScript 5.6 → 7. Precisa de Node 22.12 ou mais novo.
- `npm audit` das ferramentas caiu de 11 alertas (3 críticos) para 4 moderados, todos dentro do gerador do PWA usado só no build. O que vai para o navegador do usuário tem 0 alertas.
