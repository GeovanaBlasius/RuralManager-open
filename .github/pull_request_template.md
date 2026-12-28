<!-- Escreva para quem nunca viu o código. Sem dados reais de produtor, senhas ou chaves. -->

**Antes:** o que acontecia.

**Depois:** o que muda para quem usa.

**Como:** as partes principais da mudança.

**Checagem**
- [ ] `mvn test` e `cd frontend && npm run build && npm test` passaram
- [ ] Migration nova em arquivo novo (`V<próximo>__...sql`); nenhuma migration aplicada foi editada
- [ ] Toda consulta nova filtra pelo produtor do token
- [ ] Nenhuma senha, chave, token ou dado pessoal real no código, nos testes ou nos prints
- [ ] Docs e `.env.example` atualizados se surgiu variável nova
