# Como contribuir

Toda ajuda é bem-vinda: código, texto, teste no celular ou uma ideia que vem do dia a dia na lavoura.

## Antes de começar

- **Ideia ou problema:** abra uma issue pelos modelos (Problema ou Ideia). Não coloque dados pessoais nem prints com dados de produtores.
- **Falha de segurança:** nunca em issue pública. Siga o [SECURITY.md](SECURITY.md).
- Leia o [código de conduta](CODE_OF_CONDUCT.md).

## Rodando e testando

1. Crie uma branch a partir da `main` (`git checkout -b minha-melhoria`).
2. Copie `.env.example` para `.env` e preencha (veja o README, seção *Executando pelo Código-Fonte*).
3. Rode os testes antes de cada commit:
   ```bash
   mvn test                                   # precisa do Docker ligado (Testcontainers)
   cd frontend && npm run build && npm test
   ```
4. Abra um pull request seguindo o modelo (antes, depois, como e a checagem). O CI roda os mesmos testes e o CodeQL.

## Combinados do código

- Nomes de domínio em português (`Safra`, `Colheita`, `GastoServico`).
- O produtor vem **só do token JWT**; todo repositório filtra pelo dono; recurso de outro produtor responde 404.
- Regra de negócio que o banco não cobre fica na camada de serviço, com teste de integração.
- Relatórios são SQL agregado, sem laços com N+1.
- Migration nova = arquivo novo com o próximo número (`V15__...sql`, `V16__...sql`); nunca edite uma migration já aplicada, porque o Flyway confere o checksum.
- Nada sai do sistema com dado pessoal: e-mails passam o nome escapado, issues passam pelo `Anonimizador`.
- Nenhuma senha, chave, token ou dado real de produtor em commit, teste ou print.

## Onde está cada coisa

- Regras de negócio, da regra até o teste: [`docs/REGRAS.md`](docs/REGRAS.md)
- Contexto e decisões: [`docs/CONTEXTO.md`](docs/CONTEXTO.md)
- Índice da documentação: [`docs/README.md`](docs/README.md)
