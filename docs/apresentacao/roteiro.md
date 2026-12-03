# Roteiro da apresentação (15 a 20 minutos)

Números: todos de `docs/engenharia-ia/metricas.md`. Demo: `docs/apresentacao/demo.md` (roteiro curto marcado com **[curto]**). Capturas e vídeo para o plano B: `docs/manual/capturas/` e `docs/apresentacao/videos/`.

## Parte 1: como funciona (8 min)

### 1. O problema (1 min)
* **Mensagem:** clínicas de dermatologia misturam atendimento médico e estética recorrente, e ainda usam agenda em papel, prontuário genérico e fotos no celular do médico.
* **Mostrar:** a frase da seção 2.1 do documento de arquitetura.
* **Falar:** faltas, retornos esquecidos, fotos sem padrão e risco à privacidade (dado de saúde é dado sensível pela LGPD, art. 11).

### 2. A solução (1 min)
* **Mensagem:** o DermaCRM centraliza o ciclo do paciente: captação, agenda, atendimento, procedimento, cobrança e retorno.
* **Mostrar:** a lista dos módulos (pacientes, agenda, prontuário, procedimentos, relacionamento, financeiro, administração, notificações).
* **Falar:** as fases 0 a 10 estão entregues:
  * acesso seguro com TOTP, administração da clínica e cadastro de pacientes;
  * agenda com lembretes de 24 h e 2 h, lista de espera e linha do tempo;
  * prontuário com mapa corporal, fotos comparáveis, evoluções assinadas, receita, atestado e laudo em PDF;
  * procedimentos, pacotes com saldo, termos assinados e agendamento por pacote;
  * leads, mensagens, campanhas de retorno e NPS;
  * orçamento, cobrança com webhook e relatórios financeiros, painel por perfil;
  * LGPD (exportação, relatório do DPO, pedidos do titular), hospedagem com Caddy e HTTPS, manual por perfil.

### 3. Arquitetura (2 min)
* **Mensagem:** monolito modular em Spring Boot 4 com SPA React 19; módulos com fronteiras verificadas no build.
* **Mostrar:** a Figura 1 do documento (`docs/arquitetura/media/image2.png`), o diagrama de módulos gerado pelo Spring Modulith (`backend/target/spring-modulith-docs`) e os diagramas C4 de `docs/arquitetura-c4/`.
* **Falar:** por que não microsserviços (ADR 001); eventos com Outbox (ADR 004); PostgreSQL, Redis, RabbitMQ e S3; tudo sobe com um `make up`; hospedagem em servidor único com Caddy (ADR 011); 12 ADRs registram cada divergência do documento.

### 4. Segurança e LGPD (2 min)
* **Mensagem:** a decisão de acesso é sempre do servidor e uma clínica nunca vê dado de outra.
* **Mostrar:** os 5 perfis e a matriz de permissões; o CPF cifrado no banco (consulta SQL na demo); a trilha de auditoria.
* **Falar:** JWT RS256 de 15 min, refresh com rotação e detecção de roubo, TOTP para médico e administrador, bloqueio após 5 tentativas, filtro por clínica pelo Hibernate negando por padrão, trilha de auditoria imutável, fotos em bucket privado com URL assinada de 5 minutos e sem EXIF, prontuário nunca apagado fisicamente.

### 5. Demonstração (2 a 3 min)
* Seguir os passos **[curto]** de `demo.md`, nesta ordem:
  1. menu por perfil e recepção sem acesso à administração;
  2. agendar a partir de um pacote (o saldo diminui; zerado, o sistema recusa);
  3. mensagem gerada e **Simular: paciente confirmou** mudando o status na agenda;
  4. prontuário com mapa, comparação de fotos, receita e atestado em PDF;
  5. orçamento, cobrança e **Simular pagamento** (o webhook marca o pacote como pago);
  6. LGPD (exportação e relatório do DPO) e a trilha de auditoria;
  7. recepção recebendo "Sem permissão" no prontuário.
* Se a demo ao vivo falhar, siga o plano B de `demo.md` (capturas e vídeo).

## Parte 2: como foi feito (8 min)

### 6. Engenharia de IA e Harness Engineering (1 min)
* **Mensagem:** antes de escrever código, montamos o ambiente que faz o agente acertar sozinho: contexto, regras que se verificam, e retorno rápido.
* **Mostrar:** a pasta `.claude/` e o `CLAUDE.md`.

### 7. O Cerebro como memória (1 min)
* **Mostrar:** a nota do projeto no Obsidian (status por fase, decisões, lições).
* **Falar:** o repositório guarda o código; o Cerebro guarda contexto e histórico entre sessões.

### 8. O harness (2 min)
* **Mostrar:** a tabela de `docs/engenharia-ia/harness.md`.
* **Falar:**
  * Contexto: `CLAUDE.md` curto, 5 skills carregadas só quando o assunto aparece.
  * Sensores: teste de módulos (Spring Modulith), regras de camada (ArchUnit), matriz perfil por endpoint (`PermissoesIT.todoEndpointDaApiEstaNaMatriz` obriga uma linha para cada endpoint novo), isolamento entre clínicas, Testcontainers, axe, Trivy no CI.
  * Guardas: hooks que formatam e checam cada arquivo editado em menos de 10 s; bloqueio de escrita no documento de arquitetura, em `.env` e em migration já publicada.
  * Revisores e auditores: subagentes de segurança e arquitetura que só leem.

### 9. Números reais (2 min)
| | Fase 0 | Fase 1 | Dia 03/12 (fases 2 a 9) |
|---|---|---|---|
| Tempo estimado / real | 3 h / 1,1 h | 4 h / 1,2 h | cerca de 1,5 h de relógio, com 5 frentes em paralelo |
| Retrabalho (erros do agente pegos e refeitos) | 12 | 14 | achados de auditoria corrigidos, por PR (ver `metricas.md`) |
| Erros pegos por sensor | 17 | 13 | 10 achados de auditor, CI e testes |
| Achados do revisor de segurança | n/a | 2 altos, 6 médios (10 corrigidos com teste) | 2 altos (financeiro e hospedagem), médios e baixos, todos corrigidos antes do PR |

* **Testes:** 192 no backend (87% de cobertura) e 42 no frontend (93%) ao fim da fase 1; 338 e 72 ao fim do prontuário; **719 execuções no backend e 118 no frontend** ao fim do dia 03/12. Os e2e com axe rodam em desktop e tablet.
* **PRs:** #1 a #11, um por fase ou frente.

### 10. O que o harness segurou em 03/12 (2 min)
* **Paralelismo:** cinco implementadores em worktrees separadas (fases 2, 3, 4, 5 a 7 e 9), cada um com auditor de segurança no fim e um integrador para juntar as branches. Funcionou porque contrato OpenAPI e número de migration tinham dono; o que mais custou foi integrar. Tudo registrado em `workflows.md`.
* **Auditorias:** cada fase achou algo.
  * **Alto na fase do financeiro:** cobrança de orçamento aceitava valor diferente do total, o estorno deixava o pacote como pago e o token de demonstração era previsível. Corrigido com teste em `FinanceiroIT`.
  * **Alto na hospedagem:** a demo pública teria senha conhecida com o segundo fator desligado. Agora a senha é gerada por instalação e a API em produção recusa a senha padrão.
  * **Médios e baixos:** linha do tempo que devolvia o prontuário inteiro, IP do termo vindo do cliente, simulação de pagamento aberta a qualquer perfil. Todos com teste.
* **Guardas que barraram o agente:**
  * a guarda global do dono bloqueou push forçado, merge na `main` e escrita em `.env`;
  * o classificador de permissões bloqueou a tentativa de afrouxar o Trivy no CI para passar a esteira;
  * `proteger.py` bloqueou a edição de migration já publicada e do documento de arquitetura, e as mudanças viraram migrations novas e ADR.
* **Erros dos sensores nas fases 0 e 1** (um exemplo basta): a matriz de permissões achou um erro 500 real (nome de sala repetido, virou 409), o axe achou contraste abaixo do mínimo WCAG, e o MapStruct mascarou todos os campos do paciente por causa de um método auxiliar (o teste de integração pegou e a armadilha entrou na skill `backend-spring`).
* **Lição que virou regra:** erro repetido vira skill, hook ou teste; com paralelismo, cada frente tem um dono por arquivo de contrato e por número de migration.

### 11. O papel humano (1 min)
* **Mensagem:** o humano planeja, revisa e aprova; o agente executa dentro de trilhos.
* **Falar:** o plano saiu do `/planejar`; toda divergência do documento virou ADR (são 12); a redução de testes ao mínimo do build foi decisão do dono, registrada no ADR 012; o merge na `main` é sempre de um de nós; a guarda bloqueou o agente de fazer push na `main`.

### 12. Próximos passos (30 s)
* Webhook real do WhatsApp (Meta) no lugar do simulado, fila morta própria no RabbitMQ, horário de disponibilidade das salas para a ocupação da agenda e operação na AWS (Terraform, sem aplicar).
