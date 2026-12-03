# ADR 013: Divergências do documento de arquitetura na entrega de 03/12

* Status: aceito
* Data: 2026-12-03
* Relaciona: documento de arquitetura v1 (seções 5.3, 6.1, 7.2); ADR 004, 011 e 012
* Origem: ressalvas dos agentes `revisor-seguranca` e `revisor-arquitetura` ao revisar a `main` final

## Contexto
A implementação seguiu o documento de arquitetura, mas o prazo e a escala real do projeto levaram a escolhas diferentes em alguns pontos. Este ADR reúne todas elas num lugar só, com a consequência de cada uma, para que a banca e a próxima onda de trabalho saibam o que é divergência assumida e o que é lacuna.

## Decisões

### 1. Sem cache `@Cacheable` com Redis (seção 7.2)
* Contexto: o documento prevê cache de leituras frequentes no Redis.
* Decisão: adiado. O Redis segue para tokens revogados e limite de requisições.
* Consequência: toda leitura vai ao PostgreSQL. Na escala de uma clínica isso é aceitável; se o p95 medido ficar acima da meta (ver ADR 012), o cache entra na próxima onda.

### 2. Fila morta do RabbitMQ substituída por 3 tentativas e status FALHA (seção 5.3)
* Contexto: o documento pede consumidores em filas próprias, com 3 retentativas e fila morta.
* Decisão: os consumidores rodam em processo, pelo registro de publicações do Spring Modulith, com `republish-outstanding-events-on-restart`. A mensagem tem 3 tentativas e, esgotadas, fica com status FALHA, visível na tela de mensagens. Os eventos `@Externalized` saem para a exchange `dermacrm.eventos` (roteamento por tópico) para consumidores futuros. O ADR 004 recebe uma linha no topo apontando para este.
* Consequência: não há fila morta para reprocessar em lote; a pessoa da recepção vê a falha e reenvia pela tela. Um consumidor externo precisa criar a própria fila ligada à exchange. Perder o processo não perde evento, porque a publicação fica gravada no banco até ser concluída.

### 3. Eventos sem consumidor
Três eventos são publicados e ainda não têm consumidor:
* `PagamentoConfirmado`: o efeito principal acontece de forma síncrona no `WebhookDePagamentoService`, que marca os pacotes do orçamento como pagos pela `ProcedimentosApi`, na mesma transação da confirmação.
* `TermoAssinado`: o PDF do termo é gerado sob demanda a partir do registro assinado. O que fica para consumidor futuro é o envio do termo por email ao paciente.
* `AgendamentoRemarcado`: a lista de espera é tratada de forma síncrona no `AgendaService`, que usa o `ListaEsperaService` ao liberar o horário.
* Consequência: os eventos já servem de contrato para integrações futuras, mas hoje ninguém reage a eles de forma assíncrona; quem altera o efeito síncrono precisa conhecer esse acoplamento dentro do módulo.

### 4. MapStruct só em `pacientes` e `administracao`
* Contexto: o documento e o ADR 006 adotam MapStruct para conversão entre entidade e DTO.
* Decisão: nos demais módulos a conversão é manual, em métodos estáticos dos records, por prazo.
* Consequência: dois estilos de conversão convivem. Não há risco de segurança, mas há mais código repetitivo e risco de campo esquecido, que os testes de integração cobrem em parte. Migrar para MapStruct é refatoração isolada, sem mudança de contrato.

### 5. Módulos `painel` e `lgpd` além dos oito do documento
* Decisão: `painel` (indicadores) e `lgpd` (exportação e administração de dados do titular) são módulos próprios, só de leitura e agregação, no topo do grafo de dependências: dependem das APIs públicas dos outros e nenhum depende deles. Sem ciclo; o `ModularidadeTest` verifica.
* Consequência: dez módulos de domínio em vez de oito. Mudar uma API pública que eles usam exige atualizar os dois.

### 6. Ocupação do painel = realizados sobre agendados
* Contexto: ocupação deveria ser horas ocupadas sobre horas disponíveis.
* Decisão: as salas não têm horário de disponibilidade no modelo, então a ocupação é a razão entre agendamentos realizados e agendados no período.
* Consequência: o indicador mede aproveitamento da agenda, não uso da sala. Para a medida original é preciso cadastrar disponibilidade por sala, o que muda o modelo.

### 7. Administrador com leitura do financeiro como relatório gerencial
* Contexto: a seção 6.1 diz que o administrador cuida de usuários, configuração e relatórios gerenciais. A primeira implementação dava a ele também criar e editar orçamentos e cobranças, o que a revisão de segurança apontou como acúmulo de função.
* Decisão: o administrador perdeu `FINANCEIRO_EDITAR`, `ORCAMENTO_EDITAR` e `COBRANCA_CRIAR`. Mantém `FINANCEIRO_LER`, `ORCAMENTO_LER`, `COBRANCA_LER` e `PAINEL_RECEITA`, como relatório gerencial. O `PermissoesIT` cobre os dois lados e a tela já esconde criar e editar por permissão.
* Consequência: quem decide orçamento, cancela cobrança ou altera repasse é o perfil financeiro. Se a clínica não tiver esse perfil, o administrador precisa criar um usuário financeiro.

### 8. `PacienteDto` com alergias, fototipo e convênio para quem lê paciente
* Contexto: recepção e financeiro têm `PACIENTE_LER` e recebem o mesmo DTO, com alergias, fototipo e convênio. O plano da fase 3 manteve fototipo e alergias no cadastro por segurança do paciente no atendimento.
* Decisão: manter assim na entrega.
* Risco: dado de saúde exposto a perfis que não precisam dele (minimização, LGPD art. 6, III e art. 11).
* Próximo passo: DTO enxuto por perfil, sem alergias e fototipo para financeiro e recepção, com teste de permissão que confira os campos.

### 9. TOTP desligado na hospedagem de demonstração
Já decidido no ADR 011; nada novo aqui.

## Alternativas
* Reabrir o documento de arquitetura: descartado, ele é só leitura e a regra do projeto manda registrar divergência em ADR.
* Cumprir todos os pontos antes da entrega: descartado pelo prazo (ver ADR 012).

## Consequências gerais
As divergências 1, 2, 4, 6 e 8 são dívida técnica a tratar na próxima onda, nessa ordem de prioridade: 8 (privacidade), 2, 1, 6, 4. As demais são decisões estáveis.
