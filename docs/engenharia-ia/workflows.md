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
