<!-- Escreva para quem nunca viu o código. Sem dados reais de produtor, senhas, chaves ou endereços internos. -->

**Antes:** o que acontecia.

**Depois:** o que muda para quem usa.

**Como:** as partes principais da mudança.

**Issue relacionada:** #

### Testes
- [ ] `mvn test` passou (com o Docker ligado)
- [ ] `cd frontend && npm run build && npm test` passou
- [ ] Correção de bug tem um teste que falhava antes

### Documentação (obrigatória quando o código muda)
- [ ] `CHANGELOG.md` atualizado na seção **Ainda não publicado**
- [ ] README ou `docs/` atualizados com o que mudou (regra, variável, instalação, operação)
- [ ] `docs/REGRAS.md` atualizado, se mexeu numa regra de negócio
- [ ] `.env.example` e `render.yaml` atualizados, se surgiu variável nova
- [ ] Comentário explicando o porquê nas partes difíceis do código

### Segurança e dados
- [ ] Toda consulta nova filtra pelo produtor do token
- [ ] Migration nova em arquivo novo (`V<próximo>__...sql`); nenhuma migration publicada foi editada
- [ ] Nenhuma senha, chave, token, `.env` ou dado pessoal real no código, nos testes ou nos prints
- [ ] Se o sistema passa a guardar um dado pessoal novo, a política de privacidade e o "Baixar meus dados" foram atualizados
