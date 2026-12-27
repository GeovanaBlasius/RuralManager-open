# Contexto do projeto RuralManager

## Origem
Projeto de **Geovana Blasius**, que começou como trabalho de **Banco de Dados I** (Instituto Federal Catarinense, Rio do Sul). Cenário: pequenos e médios produtores controlam safras, gastos e vendas em cadernos/planilhas; o RuralManager centraliza isso.

## Fases
1. **Modelagem** — enunciado, regras de negócio e DER da disciplina (material acadêmico, fora deste repositório).
2. **Implementação em MySQL** — script e consultas SQL da disciplina (também fora deste repositório).
3. **Protótipo** em Java + MySQL (POO I) — fora deste repositório.
4. **Aplicação real** (este repositório) — Spring Boot + Postgres/Supabase + PWA.

## Entidades (13 + usuário)
Produtor (CPF único, validado), Usuario (login; ADMIN sem produtor, demais vinculados a um produtor), Safra (ano início ≥ 1900; ano fim = início ou início+1), Produto, Cultura (produto + variedade únicos por safra; área > 0; plantio não futuro e dentro da safra), Colheita, UnidadeMedida, Gasto, CategoriaGasto, Saida, Destino, Cliente (CPF/CNPJ), Fatura + ItemFatura.

## Regras centrais
- Plantio: obrigatório, não futuro, dentro do período da safra.
- Colheita ≥ plantio; saída e venda ≥ colheita.
- Vendido + destinado ≤ colhido (estoque nunca negativo, protegido por trava de linha).
- Divisão por zero nos relatórios devolve 0 (regra do projeto original).
- Relatórios: lucro, margem, custo/ha, receita/ha, produtividade kg/ha, ROI por cultura; painel; estoque por colheita.

## Decisões da conversa de desenvolvimento
- Backend **Spring Boot** (ela testa na IDE); frontend **PWA** (site responsivo instalável; app nativo pode reaproveitar a API JWT depois).
- Produtor = identidade do usuário (multi-tenant); produtor sempre vem do token.
- Banco migrado de MySQL para **Supabase/Postgres**; migrations versionadas pelo Flyway.

## Diferenças entre o schema acadêmico (MySQL) e o da aplicação (Postgres)
- Tabela `usuario` e `produtor_id` em todas as tabelas de dono; IDENTITY/NUMERIC no lugar de AUTO_INCREMENT/DECIMAL; CHECKs com regex `~`; colunas de auditoria; RLS ligado.
- Regras que triggers faziam no MySQL passaram para a camada de serviço Java onde o banco não consegue expressá-las.

