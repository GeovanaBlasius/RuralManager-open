# Histórico de mudanças

Tudo o que muda para quem usa ou para quem mantém o RuralManager fica registrado aqui, do mais novo
para o mais antigo. Quem abre um PR acrescenta uma linha na seção **Ainda não publicado** (veja o
[CONTRIBUTING](CONTRIBUTING.md#10-documentar-tudo-o-que-mudou)).

## Ainda não publicado

### Política de privacidade
- O trecho "Armazenamento no seu aparelho" agora diz o que o app guarda de fato: fila e listas cifradas, apagadas ao enviar ou em 7 dias, resumo do PIN, e tudo apagado ao sair.

### React 19
- React e React DOM 18 → 19 (com os tipos), TanStack Query 5.59 → 5.109. Uma linha de código mudou (`useRef` com valor inicial, como o React 19 pede).

### Ferramentas do front atualizadas
- Vite 5 → 8, @vitejs/plugin-react 4 → 6, Vitest 2 → 5, vite-plugin-pwa 0.20 → 2, TypeScript 5.6 → 7. Precisa de Node 22.12 ou mais novo.
- `npm audit` das ferramentas caiu de 11 alertas (3 críticos) para 4 moderados, todos dentro do gerador do PWA usado só no build. O que vai para o navegador do usuário tem 0 alertas.

### Spring Boot 4
- Spring Boot 3.5 → 4.2.1 (Spring Framework 7, Hibernate 7, Jackson 3), springdoc 2.10 → 3.3.1.
- Flyway pelo `spring-boot-starter-flyway`, JSON com Jackson 3 (`tools.jackson`), testes com `@MockitoBean` e `TestRestTemplate` do `spring-boot-resttestclient`.
- Para quem usa, nada muda; as respostas de erro trazem os campos em ordem alfabética.

### Java 25 e imagens do Docker
- Java 21 → 25 (a versão LTS atual), no código, no Docker (`maven:3.9-eclipse-temurin-25` e `eclipse-temurin:25-jre`) e no CI.
- Front: `node:22-alpine` → `node:26-alpine` (LTS atual) no build e `nginx:1.27-alpine` → `nginx:1.31-alpine` no site.

### Atualizações pequenas e manutenção

- Dependabot abre só as atualizações pequenas, agrupadas num PR por tipo; as grandes são feitas à mão, uma por vez e testadas.
- GitHub Actions nas versões novas (checkout, setup-node, setup-java, upload-artifact e CodeQL v4).
- Spring Boot 3.3.5 → 3.5.16 e springdoc 2.6 → 2.10.3 (correções de segurança; a 3.3 já não recebia mais).
- Licença trocada de MIT para **GNU AGPL-3.0**: quem modificar e distribuir, ou publicar como site,
  precisa manter o código aberto.
- Guia de contribuição completo, modelos de issue e de PR, código de conduta, CODEOWNERS,
  Dependabot e CodeQL.

## 2026-12-28

- E-mails de código de cadastro e de nova senha pela API do Gmail, sem precisar de domínio próprio.
  O Resend continua como alternativa.
- Páginas públicas de **Política de privacidade** e **Termos de uso**, abertas sem login.
- LGPD: em **Mais > Seus dados**, o produtor baixa uma cópia de tudo e exclui a conta. Cadastros que
  nunca confirmaram o e-mail são apagados sozinhos depois de 7 dias. Aceite dos termos no cadastro.
- Banco: a V13 fecha o acesso público às tabelas pela API do provedor do banco.
- Perfil **Suporte**, que só atende chamados. Chamados comuns viram issues no GitHub sem dados
  pessoais (V14). Chamados sobre segurança ou dados pessoais ficam privados.

## 2026-12-27

- E-mail pelo Brevo (substituído pelo Gmail em 2026-12-28).
- Backup automático do banco só liga quando a variável `BACKUP_ATIVO` está ativa.
- Primeira versão aberta: safras, culturas, colheitas, gastos, saídas, clientes, vendas e
  relatórios; app instalável no celular (PWA); lançamentos guardados sem internet.
