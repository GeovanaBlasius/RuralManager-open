# Histórico de mudanças

Tudo o que muda para quem usa ou para quem mantém o RuralManager fica registrado aqui, do mais novo
para o mais antigo. Quem abre um PR acrescenta uma linha na seção **Ainda não publicado** (veja o
[CONTRIBUTING](CONTRIBUTING.md#10-documentar-tudo-o-que-mudou)).

## Ainda não publicado

### Spring Boot 4
- Spring Boot 3.5 → 4.2.1 (Spring Framework 7, Hibernate 7, Jackson 3), springdoc 2.10 → 3.3.1.
- Flyway pelo `spring-boot-starter-flyway`, JSON com Jackson 3 (`tools.jackson`), testes com `@MockitoBean` e `TestRestTemplate` do `spring-boot-resttestclient`.
- Para quem usa, nada muda; as respostas de erro trazem os campos em ordem alfabética.
