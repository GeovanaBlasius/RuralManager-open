# Histórico de mudanças

Tudo o que muda para quem usa ou para quem mantém o RuralManager fica registrado aqui, do mais novo
para o mais antigo. Quem abre um PR acrescenta uma linha na seção **Ainda não publicado** (veja o
[CONTRIBUTING](CONTRIBUTING.md#10-documentar-tudo-o-que-mudou)).

## Ainda não publicado

### Java 25 e imagens do Docker
- Java 21 → 25 (a versão LTS atual), no código, no Docker (`maven:3.9-eclipse-temurin-25` e `eclipse-temurin:25-jre`) e no CI.
- Front: `node:22-alpine` → `node:26-alpine` (LTS atual) no build e `nginx:1.27-alpine` → `nginx:1.31-alpine` no site.
