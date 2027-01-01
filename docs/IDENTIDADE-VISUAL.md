# Identidade visual

Como o RuralManager se parece e de onde vem cada cor. Tudo fica em variáveis CSS no começo de
[`frontend/src/styles.css`](../frontend/src/styles.css): os componentes usam só as variáveis, nunca uma
cor escrita direto.

## Princípios

- **Verde-floresta** como cor da marca (topo do celular, logo, barra do sistema).
- **Verde natural** nas ações (botão principal, item ativo, ícones, barras dos gráficos).
- **Neutros esverdeados** no fundo e nas superfícies.
- Tema escuro sem preto puro; tema claro sem branco puro.
- Sem gradiente, sem brilho e sem efeito de vidro. Bordas discretas, sombras suaves, cantos arredondados sem exagero.
- Fonte do próprio aparelho (`system-ui`): não baixa nada e funciona sem internet.

## Temas

| | Escuro (padrão) | Claro |
|---|---|---|
| Fundo | `#111714` | `#eef2ed` |
| Superfície (cartões, campos) | `#182019` | `#f8faf7` |
| Texto | `#e7ece8` | `#16211a` |
| Texto secundário | `#a0aea5` | `#4d5b52` |
| Destaque (ícones, links) | `#6cc894` | `#1c6b42` |
| Botão principal | `#2a8052` | `#1f6e45` |
| Marca (topo) | `#1d5a3a` | `#1d5a3a` |
| Perigo | `#f2857a` | `#b3261e` |

"Automático" segue o tema do aparelho (Mais > Aparência).

## Variáveis principais

- `--marca`, `--marca-texto`: topo do celular e logo.
- `--acao`, `--acao-hover`, `--acao-texto`: botão principal e botões grandes do Início.
- `--verde`, `--destaque-texto`, `--verde-claro`: ícones, links, item ativo e seu fundo suave.
- `--fundo`, `--superficie`, `--superficie-forte`, `--borda`, `--borda-campo`: fundos e linhas.
- `--texto`, `--texto-suave`, `--perigo`, `--perigo-fundo`, `--aviso-fundo`: texto e estados.
- `--raio` (cartões), `--raio-controle` (botões e campos), `--sombra`, `--sombra-alta`, `--anel` (foco).

`--verde-escuro`, `--grad-a` e `--grad-b` continuam existindo com o mesmo valor de `--verde` e `--acao`,
para nada antigo quebrar.

## Contraste

O teste [`frontend/src/lib/contraste.test.ts`](../frontend/src/lib/contraste.test.ts) lê o `styles.css` e
confere, nos dois temas, a regra da WCAG 2.2 AA: texto com 4,5:1 ou mais sobre fundo e superfícies, e
contorno de campos e botões com 3:1 ou mais. Ele também falha se um componente voltar a usar gradiente ou
efeito de vidro. Ao trocar uma cor, rode `npm test`.

## Exceção

O cartão branco do primeiro passo no Início (`.passo-antes.grande`) continua branco nos dois temas, por
escolha da dona do projeto. As cores dele ficam em `--aviso-forte-*`.
