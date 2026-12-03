# Quando usar cada tipo de workflow

## A regra
O padrão é **um agente só**, trabalhando em sequência, com os testes como retorno. Subagentes só nestes casos, definidos em `.claude/agents/`:

* `revisor-seguranca`: diff de todo PR que toque autenticação, prontuário, fotos, pagamentos ou webhooks. Só lê e aponta.
* `revisor-arquitetura`: fronteiras de módulo, eventos e aderência ao documento no fim de cada fase. Só lê e aponta.
* `pesquisa`: dúvida de biblioteca ou API externa que exige ler muita documentação; devolve só a conclusão.
* Tarefas paralelas só quando forem realmente independentes (ex.: frontend de uma tela enquanto o backend de outro módulo já está pronto e com contrato fechado).

Por quê: num monolito modular pequeno, o custo de passar contexto para outro agente (e de ler o resumo dele) é maior que o ganho de paralelismo. Os sensores rápidos (Modulith, ArchUnit, Testcontainers) dão o retorno que um segundo agente daria, mais barato e sem perda de contexto.

## Exceções registradas

| Data | Fase | O que fugiu da regra | Motivo |
|---|---|---|---|
| 2026-11-26 | Planejamento | Um subagente Explore (Haiku) leu o Cerebro e devolveu uma síntese de 30 linhas | Pedido explícito do prompt ("leia as notas de forma de trabalho, da Orquestra e os padrões do UPick") e regra da skill `/planejar` do dono; manteve 8 notas fora do contexto principal |
| 2026-11-26 | Esteira | A esteira global do dono (`/orquestrar`, com implementadores em paralelo e worktrees) não foi usada | O prompt do projeto pede um agente só (5.3); prevalece a regra específica do projeto |
| 2026-11-26 | 0 | Um subagente Haiku criou 11 issues e 68 subissues no Linear | Trabalho mecânico de 80 chamadas, independente do código; regra global do dono ("Haiku registra") |
| 2026-11-26 | 1 | `revisor-seguranca` e `revisor-arquitetura` rodaram em paralelo, como agentes de uso geral seguindo `.claude/agents/*.md` | São independentes e só leem; os agentes do projeto ainda não estavam carregados na sessão (criados depois do início) |
| 2026-12-03 | 2 a 9 | Até 5 implementadores em paralelo, cada um numa worktree própria (`claude/fase-N-...`), com um revisor e auditores de segurança rodando em paralelo e um integrador que juntou as branches e resolveu migrations e o contrato OpenAPI | Pedido do dono por causa do prazo da entrega de 03/12. As frentes eram independentes (contrato fechado, migrations numeradas na ordem de merge) e os auditores só leem. O custo apareceu: contrato OpenAPI regenerado a cada rebase, migration V9 antes da V10, e as dependências entre PRs (#8 depende do #6; #9 do #8) |
| 2026-12-03 | 2 a 9 | As revisões de segurança de cada fase foram feitas pelo agente global `auditor-seguranca` do dono (Orquestra) no lugar do `revisor-seguranca` do projeto, e o `revisor-arquitetura` não rodou fase a fase. No fechamento, `revisor-seguranca` e `revisor-arquitetura` do projeto rodaram sobre a main final e aprovaram com ressalvas, tratadas pelo ADR 013 e pelo ajuste de permissões do administrador | Prazo e paralelismo pedido pelo dono |
