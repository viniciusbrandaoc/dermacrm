# Prompt para montar a apresentação do DermaCRM

Cole o bloco abaixo inteiro na ferramenta de slides (Claude, Gamma ou outra). Ele já traz o conteúdo; a ferramenta só organiza, desenha e escreve as notas do apresentador. Números conferidos no repositório em 03/12/2026 (`docs/engenharia-ia/metricas.md`). Atualize a seção "Estado" se mais fases fecharem antes do dia.

```text
Monte uma apresentação de 16 a 18 slides, em português do Brasil, para um trabalho acadêmico de Engenharia de Software. Duração de 15 a 20 minutos, dois apresentadores (João Pedro e Vinicius Brandão de Carvalho). Público: professores e colegas de computação, que conhecem programação mas não necessariamente Spring, React ou agentes de IA.

Regras de forma:
* Cada slide com no máximo 5 tópicos curtos e uma nota do apresentador de 60 a 120 palavras, que explica o conceito com palavras simples antes de usar o termo técnico.
* Não use travessão nem hífen como pontuação no texto. Use ponto, vírgula ou dois pontos.
* Visual limpo, clínico, sóbrio (tons de verde petróleo e cinza azulado sobre fundo claro). Nada de emoji.
* Diagramas desenhados como caixas e setas, com os rótulos exatamente como descritos aqui.
* Separe sempre o que já está pronto do que está planejado. Nunca apresente o alvo na AWS como se estivesse no ar.

Título: "DermaCRM: um CRM clínico construído com Harness Engineering"
Subtítulo: "Monolito modular, LGPD desde a primeira linha e um agente de IA trabalhando dentro de trilhos"

ESTRUTURA E CONTEÚDO

Parte 1. O produto

Slide 1. Capa.

Slide 2. O problema.
Clínicas de dermatologia misturam atendimento médico e estética recorrente. Agenda em papel ou planilha, prontuário genérico, fotos clínicas no celular do médico, retornos esquecidos e faltas. Dado de saúde é dado pessoal sensível pela LGPD (art. 11), então improviso aqui vira risco jurídico.

Slide 3. A solução.
O DermaCRM cobre o ciclo do paciente: cadastro, agenda, prontuário com mapa corporal e fotos comparativas, procedimentos e pacotes, CRM de retorno, financeiro, painel e notificações por WhatsApp e email. Cinco perfis: dermatologista, enfermagem, recepção, financeiro e administrador. Várias clínicas no mesmo sistema, e uma nunca vê dado da outra.

Slide 4. Estado do projeto (linha do tempo de 11 fases).
* Prontas: fase 0 (harness e base técnica), fase 1 (acesso e segurança), fase 2 (pacientes e agenda; lembretes, lista de espera e linha do tempo do paciente em fechamento), fase 3 (prontuário com mapa corporal e fotos; receitas, atestados e laudos em PDF a fazer).
* Planejadas: 4 procedimentos e pacotes, 5 CRM e notificações, 6 financeiro, 7 painel, 8 LGPD e direitos do titular, 9 operação e alvo na AWS, 10 entrega.
* Cada fase é uma branch e um pull request com testes verdes no CI.

Parte 2. Conceitos técnicos, explicados

Slide 5. Monolito modular.
Conceito: um único sistema implantado de uma vez, mas dividido por dentro em módulos de negócio com fronteiras rígidas. Fica entre o monolito bagunçado e os microsserviços.
No DermaCRM: 8 módulos (pacientes, agenda, prontuario, procedimentos, relacionamento, financeiro, administracao, notificacoes) mais "compartilhado" (segurança, erros, auditoria, outbox). Um módulo só fala com outro pela API pública dele ou por eventos. O Spring Modulith verifica isso a cada build: se alguém atravessar a fronteira, o build falha.
Por que não microsserviços (ADR 001): equipe pequena, domínio coeso, transações que cruzam módulos. Microsserviços trariam rede, consistência eventual e custo sem ganho nesta escala.

Slide 6. Camadas e contrato.
Dentro de cada módulo: controller (HTTP e DTO), service (regra de negócio e transação), repository (banco) e domain (entidades e invariantes). O ArchUnit reprova controller que acessa repository direto.
API REST versionada em /api/v1, descrita em OpenAPI. O frontend não escreve chamada HTTP à mão: o cliente TypeScript é gerado do contrato. Se a API muda e o front não acompanha, vira erro de compilação. Erros seguem o padrão Problem Details (RFC 7807).

Slide 7. Eventos e Outbox.
Conceito: o que não precisa acontecer na hora (enviar WhatsApp, gerar PDF, lembrar o paciente) vira evento processado depois. O risco é gravar no banco e perder o evento se a aplicação cair no meio.
Outbox: o evento é gravado na mesma transação do dado, numa tabela do banco, e só depois é publicado no RabbitMQ. Ou acontecem os dois, ou nenhum (ADR 004, usando o registro de eventos do Spring Modulith).
Eventos: AgendamentoCriado, AgendamentoRemarcado, AgendamentoCancelado, LembreteDevido (24 h e 2 h antes, por tarefa agendada com ShedLock, que impede duas instâncias de disparar o mesmo lembrete), e nas próximas fases ProcedimentoRealizado, PagamentoConfirmado, TermoAssinado.

Slide 8. Concorrência na agenda.
Problema: duas recepcionistas marcando o mesmo horário ao mesmo tempo.
Solução em duas camadas: constraint de exclusão no PostgreSQL com intervalos de tempo (tstzrange) por profissional, sala e equipamento, então o próprio banco recusa sobreposição; e versão otimista para remarcação, que devolve 409 se outra pessoa mexeu antes. Teste prova: quatro reservas simultâneas no mesmo horário resultam em uma só.

Slide 9. Segurança e LGPD.
* O servidor decide sempre: @PreAuthorize em todo endpoint, um teste reprova o build se algum ficar sem. O front só esconde botões.
* Isolamento por clínica: o identificador da clínica vem do token, nunca do cliente, e o Hibernate filtra toda consulta (@TenantId). Sem clínica no contexto, não enxerga nada. Recurso de outra clínica devolve 404.
* Login com BCrypt, segundo fator TOTP para médico e administrador, bloqueio após 5 falhas, token de acesso curto e refresh em cookie HttpOnly com rotação e detecção de reuso.
* CPF cifrado (AES GCM) com hash HMAC para busca. Logs sem dado clínico, CPF e telefone mascarados.
* Prontuário nunca é apagado: triggers no banco recusam DELETE e TRUNCATE; evolução assinada fica imutável. Toda leitura de dado clínico grava log_acesso, que também é imutável.
* Fotos: o servidor recodifica a imagem e descarta EXIF e GPS antes de guardar (ADR 008); bucket privado e link assinado que expira em 5 minutos.

Slide 10. Demonstração (roteiro).
Login com TOTP da dermatologista, agenda da semana com cores por status, arrastar para remarcar, lista de espera sugerindo quem pode ocupar um horário cancelado, prontuário com mapa corporal e comparação de fotos, e o mesmo prontuário aberto pela recepção devolvendo acesso negado. Só dados fictícios do seed.

Parte 3. Stack completa e como fica montada

Slide 11. Stack.
Frontend: React 19, TypeScript 6, Vite 8, Tailwind CSS 4 com shadcn/ui, React Router, TanStack Query (dados da API) e Zustand (estado de tela), React Hook Form com Zod, FullCalendar 7, mapa corporal em SVG próprio, cliente gerado com @hey-api/openapi-ts. Testes: Vitest, Testing Library, Playwright com axe (acessibilidade WCAG AA).
Backend: Java 21, Spring Boot 4.2 (Web, Data JPA, Security, Validation, Actuator), Spring Modulith 2.2, Hibernate com Envers, MapStruct, Flyway, springdoc OpenAPI, Bucket4j (limite de requisições), ShedLock, Resilience4j, OpenPDF. Testes: JUnit 5, Testcontainers com Postgres, Redis, RabbitMQ e S3 reais, ArchUnit, JaCoCo com mínimo de 70%.
Dados e mensageria: PostgreSQL 17 (JSONB na anamnese), Redis 8 (cache, tokens revogados, limite de login), RabbitMQ 4, armazenamento S3.
Integrações: ViaCEP (pronta), WhatsApp Cloud API, Amazon SES, Asaas (Pix, boleto, cartão), cada uma atrás de um adaptador com timeout, retentativa e circuit breaker.
Qualidade: ESLint, Prettier, Spotless, npm audit, OWASP Dependency Check, gitleaks, GitHub Actions.

Slide 12. Diagrama: ambiente local (como roda hoje).
Desenhe uma máquina com Docker Compose contendo: "web (React, porta 5173)" seta para "api (Spring Boot, porta 8080)"; a api ligada a "PostgreSQL 17", "Redis 8", "RabbitMQ 4", "RustFS (S3 local)" e "Mailpit (email de teste)". Nota: "make up sobe tudo; o RustFS substituiu o MinIO, cujas imagens deixaram de ser publicadas (ADR 005)".

Slide 13. Diagrama: alvo de produção na AWS, região São Paulo (planejado na fase 9, descrito em Terraform, não aplicado).
Desenhe da esquerda para a direita:
"Usuário" seta para "Route 53 + Certificate Manager".
Ramo 1: "CloudFront" seta para "S3 (SPA React)".
Ramo 2: "Application Load Balancer (TLS)" seta para "ECS Fargate: API Spring Boot, 2 a 6 tarefas em 2 zonas de disponibilidade".
A API ligada a: "RDS PostgreSQL 17 Multi AZ", "ElastiCache Redis", "Amazon MQ (RabbitMQ)", "S3 privado para fotos e laudos (versionado)".
Amazon MQ seta para "módulo de notificações" que sai para "WhatsApp Cloud API" e "Amazon SES".
"Asaas" com seta de webhook entrando na API.
Embaixo, faixa de operação: "GitHub Actions seta para ECR seta para ECS", "Prometheus + Grafana", "CloudWatch Logs e Synthetics", "Terraform".
Números ao lado: RTO 4 h, RPO 15 min, backup diário com recuperação para qualquer ponto em 35 dias, alerta se o p95 passar de 800 ms.

Parte 4. Harness Engineering

Slide 14. O que é Harness Engineering.
Conceito: em vez de pedir código a uma IA e torcer, monta-se antes o ambiente que faz o agente acertar sozinho. Quatro peças:
* Contexto: o agente sabe o que precisa, só quando precisa (CLAUDE.md curto na raiz, um por lado, 5 skills carregadas por assunto, documento de arquitetura em Markdown, ADRs).
* Sensores: retorno rápido e automático quando ele erra (Spring Modulith, ArchUnit, matriz de permissões perfil por endpoint, teste de isolamento entre clínicas, Testcontainers, axe, cobertura mínima, contrato OpenAPI).
* Guardas: o que ele não pode fazer, nem por engano (hooks que bloqueiam edição do documento de arquitetura, de .env e de migration já publicada; formatação e lint em cada arquivo editado em menos de 10 s; proibição de push na main).
* Revisores: subagentes que só leem e apontam (segurança em todo PR que toca autenticação, prontuário, fotos ou pagamentos; arquitetura no fim de cada fase).
Frase para o slide: "Erro repetido não vira bronca: vira teste, hook ou regra."

Slide 15. Arquitetura de IA (diagrama principal desta parte).
Desenhe em camadas, de cima para baixo:
1. "Humano (dono)": define o pedido, aprova o plano, aprova o PR. O merge na main é sempre humano ou autorizado por ele.
2. "Memória": "Cerebro (vault Obsidian)" com plano, decisões, lições e log; um hook injeta o resumo do projeto no início de cada sessão. Ao lado, "Linear" com as fases e issues.
3. "Orquestração": seta "pedido" para "/triagem", que escolhe a esteira mais leve que resolve: "rápida" (o agente principal sozinho), "padrão" (plano enxuto e um implementador), "completa" (frentes em paralelo). Em seguida "/planejar" grava o plano no Cerebro com uma seção "Contexto para a esteira", lida uma vez só.
4. "Agentes e modelos": "Opus: planeja, audita e decide risco alto", "Sonnet: implementa e revisa", "Haiku: busca e registra". Subagentes do projeto: implementador (numa worktree git própria), revisor, auditor de segurança, revisor de arquitetura, pesquisa.
5. "Trilhos": guardas (hooks e permissões) e sensores (testes), envolvendo o implementador.
6. "Saída": pull request, CI verde no GitHub Actions, merge, registro no Cerebro e nas métricas.
Fluxo numerado à direita: pedido, triagem, plano aprovado, implementação em worktree, sensores, revisão, auditoria se tocar zona sensível, verificação completa, PR, CI, merge, registro.
Nota do apresentador: o modelo mais barato que passa nos critérios faz cada trabalho; o caro só entra com motivo escrito. Subagente custa contexto, então o padrão é um agente só e paralelismo só para trabalho realmente independente. Toda exceção fica registrada em docs/engenharia-ia/workflows.md.

Slide 16. Números reais (tabela).
| Fase | Estimado | Real | Retrabalho pego pelos sensores |
| 0 Harness e base | 3,0 h | 1,1 h | 12 |
| 1 Acesso | 4,0 h | 1,2 h | 14 |
| 2 Pacientes e agenda (primeira parte) | 3,0 h | 2,0 h | 15 |
| 3 Prontuário (primeira parte) | 3,0 h | 1,5 h | 2 |
Abaixo: na fase 1 o revisor de segurança achou 2 problemas altos e 6 médios que nenhum teste pegava, todos corrigidos com teste. Mais de 230 testes no backend e mais de 50 no frontend; cobertura de 87% no backend e 93% no frontend ao fim da fase 1.
Nota: retrabalho é a quantidade de vezes que um sensor pegou erro do agente; é o harness funcionando, não falha escondida.

Slide 17. O que deu errado e como o harness mudou.
* A matriz de permissões achou um erro 500 real (nome de sala repetido), que virou 409.
* O axe achou contraste abaixo do mínimo e um falso positivo por animação; o verificador passou a esperar as animações.
* A biblioteca de formatação Java quebrou num JDK novo: trocada e registrada em ADR 006.
* O MapStruct mascarou todos os campos do paciente; o teste de integração pegou e a armadilha virou regra na skill do backend.
* A guarda bloqueou o agente de fazer push direto na main.

Slide 18. Papel humano e próximos passos.
O humano planeja, decide e aprova; o agente executa dentro de trilhos e deixa rastro (plano, ADR, métricas, PR). Próximos passos: PDFs do prontuário, procedimentos e pacotes, CRM com WhatsApp, financeiro com Asaas, painel, direitos do titular pela LGPD e o alvo na AWS em Terraform.

Ao final, gere também um resumo de uma página para os apresentadores lerem antes, com a divisão sugerida: João Pedro nas partes 1, 2 e 3; Vinicius na parte 4 e na demonstração.
```

## Resumo para falar (versão curta, 2 minutos)

O DermaCRM é um CRM para clínicas de dermatologia: agenda, prontuário com mapa corporal e fotos, pacotes, retorno, financeiro e notificações. Por lidar com dado de saúde, a segurança é do servidor: cada endpoint declara quem pode, cada clínica só enxerga o que é dela, o prontuário nunca é apagado e toda leitura fica registrada.

A arquitetura é um monolito modular em Spring Boot 4 com SPA em React 19. Oito módulos de negócio com fronteiras que o build verifica; o que é assíncrono sai por eventos com Outbox para o RabbitMQ. Hoje tudo roda com Docker Compose; o alvo de produção é a AWS em São Paulo, com ECS Fargate, RDS, ElastiCache, Amazon MQ, S3 e CloudFront, descrito em Terraform.

O desenvolvimento usou Harness Engineering: antes do código, montamos o contexto, os sensores, as guardas e os revisores que fazem o agente acertar sozinho. A arquitetura de IA tem o humano no topo, a memória no Cerebro, uma triagem que escolhe a esteira mais leve, modelos escolhidos pelo custo (Opus planeja, Sonnet implementa, Haiku busca) e cada entrega saindo como pull request com CI verde. Os números mostram fases entregues em menos da metade do tempo estimado, com cada erro do agente pego por um sensor e transformado em regra.
