# Como contribuir

1. Crie uma branch a partir da `main` (`git checkout -b minha-melhoria`).
2. Rode os testes antes de cada commit:
   ```bash
   mvn test                                   # precisa do Docker ligado
   cd frontend && npm run build && npm test
   ```
3. Abra um pull request explicando o antes e o depois. O CI roda os mesmos testes.

## Combinados do código

- Nomes de domínio em português (`Safra`, `Colheita`, `GastoServico`).
- O produtor vem **só do token JWT**; todo repositório filtra pelo dono; recurso de outro produtor responde 404.
- Regra de negócio que o banco não cobre fica na camada de serviço, com teste de integração.
- Relatórios são SQL agregado, sem laços com N+1.
- Migration nova = arquivo novo `V13__...sql`; nunca edite uma migration já aplicada.
- Nenhuma senha, chave ou dado real de produtor em commit.

Regras de negócio em [`docs/REGRAS.md`](docs/REGRAS.md); contexto e decisões em [`docs/CONTEXTO.md`](docs/CONTEXTO.md).
