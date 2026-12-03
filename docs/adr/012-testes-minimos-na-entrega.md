# ADR 012: Testes reduzidos ao mínimo exigido pelo build na entrega de 03/12

* Status: aceito
* Data: 2026-12-03
* Relaciona: regra 9 do `CLAUDE.md` (teste de permissão por perfil em cada endpoint); `docs/testes.md`

## Contexto
O prazo da entrega acadêmica era 03/12 e as fases 2 a 9 foram implementadas no mesmo dia, em paralelo. O plano original (`docs/prompt-inicial.md`) pedia, em cada fase, testes de unidade, de integração, e2e com axe, concorrência e p95 medido. Fazer tudo isso no prazo não cabia. O dono decidiu manter só o que o build exige e o que protege dado de saúde.

## Decisão
Cada fase entrega, no mínimo:

1. `PermissoesIT` com os cinco perfis em cada endpoint novo, inclusive os negados (regra 9 do projeto).
2. `IsolamentoEntreClinicasIT`: uma clínica não vê nem altera dado de outra.
3. Um teste de integração do fluxo principal (`LembretesIT`, `ListaEsperaIT`, `DocumentosIT`, `PacoteNaAgendaIT`, `RegistrosImutaveisIT`, `NotificacoesIT`, `RelacionamentoIT`, `FinanceiroIT`, `PainelIT`), com Testcontainers reais.
4. O que o build já exige continua: `ModularidadeTest`, `ArquiteturaTest`, `EndpointsProtegidosTest`, JaCoCo 70% no backend e cobertura de 70% no frontend.

## O que ficou de fora
| Item | Situação |
|---|---|
| e2e das fases 4 a 7 (procedimentos, leads, mensagens, financeiro, painel) | Não escrito. Os e2e existentes cobrem acesso, agenda, pacientes, prontuário e início |
| Teste de carga com p95 medido (meta de 300 ms) | O script `infra/carga/carga.js` e o runbook existem; nenhuma execução registrada |
| Concorrência fora da agenda | Só a agenda tem teste de reservas simultâneas |
| Adaptadores reais do Asaas e do WhatsApp | Só os falsos são testados |
| Testes de componente do frontend para cada tela nova | Cobertura geral acima de 70%, sem exaustividade por tela |
| PDF do termo assinado | Não implementado; `TermoAssinado` já é publicado |

## Alternativas
* Adiar a entrega para escrever tudo: descartada, o prazo é fixo.
* Cortar funcionalidade para manter a bateria completa: descartada, o escopo funcional era a parte avaliada.
* Cortar os testes de permissão e de isolamento: descartada, protegem o dado de saúde e são o que o build quebra.

## Consequências
* **Risco:** regressão visual ou de fluxo nas telas das fases 4 a 7 só aparece em uso manual; defeito de desempenho pode estar escondido; trocar o gateway ou o canal de WhatsApp pelos reais pode revelar falhas que os falsos não mostram.
* **Mitigação:** o `PermissoesIT` e o `EndpointsProtegidosTest` seguram o risco de segurança, que é o mais caro. As auditorias de segurança por fase (`docs/seguranca/owasp-top10.md`) cobriram a lacuna de teste para os achados de maior gravidade.
* **Dívida:** a próxima onda deve escrever os e2e das fases 4 a 7, rodar o teste de carga e registrar o p95, e testar os adaptadores reais em homologação antes de qualquer uso com dado real.
