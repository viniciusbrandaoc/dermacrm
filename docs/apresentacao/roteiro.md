# Roteiro da apresentação (15 a 20 minutos)

Números: todos de `docs/engenharia-ia/metricas.md`. Demo: `docs/apresentacao/demo.md`.

## Parte 1: como funciona (8 min)

### 1. O problema (1 min)
* **Mensagem:** clínicas de dermatologia misturam atendimento médico e estética recorrente, e ainda usam agenda em papel, prontuário genérico e fotos no celular do médico.
* **Mostrar:** a frase da seção 2.1 do documento de arquitetura.
* **Falar:** faltas, retornos esquecidos, fotos sem padrão e risco à privacidade (dado de saúde é dado sensível pela LGPD).

### 2. A solução (1 min)
* **Mensagem:** o DermaCRM centraliza o ciclo do paciente: captação, agenda, atendimento, procedimento, cobrança e retorno.
* **Mostrar:** a lista dos módulos (pacientes, agenda, prontuário, procedimentos, CRM, financeiro, administração, notificações).
* **Falar:** o que já está pronto hoje (acesso seguro, administração da clínica, cadastro de pacientes) e o que vem nas fases seguintes.

### 3. Arquitetura (2 min)
* **Mensagem:** monolito modular em Spring Boot 4 com SPA React 19; módulos com fronteiras verificadas no build.
* **Mostrar:** a Figura 1 do documento (`docs/arquitetura/media/image2.png`) e o diagrama de módulos gerado pelo Spring Modulith (`backend/target/spring-modulith-docs`).
* **Falar:** por que não microsserviços (ADR 001); eventos com Outbox (ADR 004); PostgreSQL, Redis, RabbitMQ e S3; tudo sobe com um `make up`.

### 4. Segurança e LGPD (2 min)
* **Mensagem:** a decisão de acesso é sempre do servidor e uma clínica nunca vê dado de outra.
* **Mostrar:** os 5 perfis e a matriz de permissões; o CPF cifrado no banco (consulta SQL na demo).
* **Falar:** JWT RS256 de 15 min, refresh com rotação e detecção de roubo, TOTP para médico e administrador, bloqueio após 5 tentativas, filtro por clínica pelo Hibernate negando por padrão, trilha de auditoria imutável.

### 5. Demonstração (2 a 3 min)
* Seguir `demo.md`: login com TOTP, menu por perfil, cadastro de paciente com CEP automático, busca por CPF, recepção sem acesso à administração.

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
  * Sensores: teste de módulos (Spring Modulith), regras de camada (ArchUnit), matriz perfil por endpoint, isolamento entre clínicas, Testcontainers, axe.
  * Guardas: hooks que formatam e checam cada arquivo editado em menos de 10 s; bloqueio de escrita no documento de arquitetura, em `.env` e em migration já publicada.
  * Revisores: subagentes de segurança e arquitetura que só leem.

### 9. Números reais (2 min)
| | Fase 0 | Fase 1 |
|---|---|---|
| Tempo estimado / real | 3 h / 1,1 h | 4 h / 1,2 h |
| Retrabalho (erros do agente pegos e refeitos) | 12 | 14 |
| Erros pegos por sensor | 17 | 13 |
| Achados do revisor de segurança | | 2 altos, 6 médios (todos corrigidos com teste) |

Testes ao fim da fase 1: 192 no backend (87% de cobertura) e 42 no frontend (93%). Com pacientes (fase 2): 230 no backend e 54 no frontend.

### 10. O que deu errado e como o harness mudou (1 min)
* A matriz de permissões achou um erro 500 real (nome de sala repetido); virou 409.
* O axe achou contraste abaixo do mínimo WCAG no aviso de sucesso.
* O revisor de segurança achou o que nenhum teste pegava: token vencido derrubando o refresh e o perfil demo podendo subir numa staging.
* O agente repetiu um erro (exceção verificada em teste): a regra é que erro repetido vira skill, hook ou teste, e virou armadilha na skill `qa-testes`.
* O MapStruct mascarou todos os campos do paciente por causa de um método auxiliar; o teste de integração pegou, e a armadilha entrou na skill `backend-spring`.

### 11. O papel humano (1 min)
* **Mensagem:** o humano planeja, revisa e aprova; o agente executa dentro de trilhos.
* **Falar:** o plano saiu do `/planejar`; toda divergência do documento virou ADR; o merge na `main` é sempre de um de nós; a guarda bloqueou o agente de fazer push na `main`.

### 12. Próximos passos (30 s)
* Lembretes da agenda, lista de espera, prontuário com mapa corporal e fotos, pacotes, CRM, financeiro, painel e operação na AWS.
