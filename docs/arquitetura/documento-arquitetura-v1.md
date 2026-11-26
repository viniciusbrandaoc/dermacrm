**Projeto:** CRM Médico para Clínicas Dermatológicas (DermaCRM)

**Versão:** 1.0

**Data:** 29/10/2026

**Responsável:** João Pedro Souza Passos, Vinicius Brandão de Carvalho

**Status:** Em andamento

## 1. Visão Geral

### 1.1 Objetivo do Documento

Este documento descreve a arquitetura técnica do sistema web DermaCRM (CRM médico para clínicas dermatológicas), definindo os componentes, integrações, padrões e decisões de design que guiam o desenvolvimento e a manutenção da solução.

### 1.2 Escopo

Esta arquitetura cobre a versão 1.0 do DermaCRM, uma aplicação web para gestão do relacionamento com pacientes e da operação de clínicas dermatológicas de pequeno e médio porte, com uma ou mais unidades. O sistema atende tanto a dermatologia clínica e cirúrgica quanto a dermatologia estética. Estão no escopo os seguintes módulos:

- **Pacientes:** cadastro completo, contatos, convênio, consentimentos LGPD e linha do tempo do relacionamento com a clínica.

- **Agenda:** marcação de consultas, retornos e procedimentos por profissional, sala e equipamento (ex: laser), confirmação automática, lista de espera e controle de faltas.

- **Prontuário Eletrônico Dermatológico:** anamnese dermatológica (fototipo de Fitzpatrick, alergias, exposição solar, histórico familiar de câncer de pele), exame físico, hipótese diagnóstica com CID 10, prescrições, mapa corporal de lesões, fotos clínicas e dermatoscópicas comparativas e anexos de laudos (ex: anatomopatológico de biópsia).

- **Procedimentos e Pacotes:** catálogo de procedimentos clínicos, cirúrgicos e estéticos (toxina botulínica, preenchimento, peelings, laser, criocirurgia), venda de pacotes de sessões, controle de sessões realizadas e registro de produto e lote aplicados.

- **Relacionamento (CRM):** funil de captação de novos pacientes, lembretes de consulta, campanhas de retorno programado (ex: reaplicação de toxina, revisão anual de pintas), aniversariantes e pesquisa de satisfação (NPS).

- **Financeiro básico:** orçamentos, recebimentos por Pix, cartão e boleto, repasse por profissional e relatório de faturamento.

- **Administração:** usuários, perfis de acesso, unidades, salas, equipamentos e parâmetros da clínica.

- **Relatórios e painel gerencial:** ocupação da agenda, taxa de faltas, conversão de leads, receita por procedimento e retenção de pacientes.

**Fora do escopo da versão 1.0:** faturamento TISS completo com operadoras de saúde, telemedicina com vídeo próprio, aplicativo móvel nativo, portal de autoatendimento do paciente, controle completo de estoque e emissão de nota fiscal. Esses itens ficam registrados como evoluções futuras, e a arquitetura modular permite incorporar cada um deles sem reestruturar o sistema.

**Fronteiras:** o frontend conversa somente com a API REST do backend. Toda integração com serviços de terceiros passa pelo backend. A única exceção é o envio e a visualização de fotos clínicas, feitos diretamente com o Amazon S3 por meio de URLs assinadas e temporárias geradas pela API.

### 1.3 Público-Alvo

Este documento é destinado a desenvolvedores, arquitetos de software, DevOps, gerentes de projeto e demais stakeholders técnicos envolvidos no ciclo de vida do sistema.

## 2. Descrição do Sistema

### 2.1 Contexto e Propósito

Clínicas dermatológicas combinam atendimento médico (doenças de pele, acompanhamento de pintas, cirurgias dermatológicas) com procedimentos estéticos recorrentes e de alto valor. Na prática, muitas ainda usam agenda em papel ou planilha, prontuário em sistemas genéricos, fotos clínicas guardadas no celular do profissional e WhatsApp pessoal para confirmar horários. O resultado são faltas frequentes, retornos esquecidos, fotos sem padronização que dificultam comparar a evolução das lesões, risco à privacidade dos pacientes e pouca visão sobre o desempenho da clínica.

O DermaCRM centraliza o ciclo completo do paciente: captação, agendamento, atendimento, procedimento, cobrança e retorno. Os usuários principais são dermatologistas, equipe de enfermagem e técnica, recepção, financeiro e gestão da clínica. O paciente não acessa o sistema na versão 1.0; ele interage por mensagens de WhatsApp e email.

O valor entregue está em reduzir faltas com confirmação automática, aumentar a recorrência com campanhas de retorno baseadas no procedimento realizado, oferecer um prontuário com fotos organizadas por lesão para comparação ao longo do tempo, garantir conformidade com a LGPD e com as normas de prontuário eletrônico e dar à gestão indicadores confiáveis para decisão.

### 2.2 Principais Funcionalidades

- Cadastrar e buscar pacientes por nome, CPF ou telefone, com preenchimento automático de endereço pelo CEP.

- Agendar, remarcar e cancelar consultas e procedimentos, com visão diária, semanal e por profissional, sala ou equipamento.

- Enviar confirmação e lembrete automáticos por WhatsApp e email, com a resposta do paciente atualizando a agenda.

- Registrar o atendimento no prontuário: anamnese, exame dermatológico, hipótese diagnóstica, conduta e prescrição.

- Marcar lesões em um mapa corporal interativo e associar a cada lesão fotos clínicas e dermatoscópicas, comparando a evolução lado a lado.

- Coletar assinatura eletrônica de termos de consentimento para procedimentos e para uso de imagem.

- Vender pacotes de procedimentos e controlar sessões realizadas e saldo restante.

- Registrar produto, lote, validade e quantidade aplicada em cada procedimento estético.

- Gerenciar o funil de leads: novo contato, avaliação agendada, orçamento enviado, convertido ou perdido.

- Disparar campanhas de retorno conforme regras por procedimento (ex: 4 meses após aplicação de toxina botulínica).

- Emitir orçamentos, registrar pagamentos e gerar cobranças Pix.

- Consultar um painel com os indicadores da clínica.

- Manter trilha de auditoria de todo acesso e alteração no prontuário.

### 2.3 Requisitos Não Funcionais

| Requisito | Descrição | Meta |
|----|----|----|
| Disponibilidade | Uptime esperado do sistema | 99,9% |
| Performance | Tempo de resposta médio para requisições | \< 300ms |
| Escalabilidade | Capacidade de crescimento horizontal | Sim |
| Segurança | Padrões e conformidades aplicáveis | LGPD, OWASP |
| Manutenibilidade | Facilidade de atualização e evolução | Alta |
| Auditabilidade | Registro de quem acessou ou alterou dados clínicos, quando e de onde | 100% dos acessos ao prontuário |
| Usabilidade | Interface responsiva e acessível, uso em computador e tablet | WCAG 2.1 nível AA |
| Retenção de dados | Guarda do prontuário eletrônico | Mínimo de 20 anos (Lei 13.787/2018) |
| Upload de imagens | Envio de fotos clínicas pela rede da clínica | Até 20 MB por foto, envio em até 5 s |

## 3. Arquitetura Geral

### 3.1 Estilo Arquitetural

O sistema adota um **monolito modular** no backend e uma **SPA** separada no frontend. A API é uma única aplicação Spring Boot, implantada como um só artefato, mas dividida internamente em módulos por domínio de negócio (pacientes, agenda, prontuário, procedimentos, relacionamento, financeiro, administração e notificações). Cada módulo expõe apenas uma interface pública de serviços e eventos, e as fronteiras são verificadas por testes de arquitetura com Spring Modulith.

Dentro de cada módulo, o código segue camadas bem definidas: **controller** (entrada HTTP e DTOs), **service** (regras de negócio e transações), **repository** (acesso a dados com Spring Data JPA) e **domain** (entidades e regras invariantes).

**Justificativa:** a equipe é pequena e o prazo é acadêmico; o domínio é coeso e exige transações que cruzam módulos (agendar um procedimento consome uma sessão de pacote e gera um lançamento financeiro); e um único deploy reduz custo e complexidade operacional. Microsserviços trariam rede, consistência eventual e infraestrutura extra sem ganho real nesta escala. Como os módulos já se comunicam por eventos, partes como notificações podem ser extraídas para serviços próprios no futuro sem reescrever o núcleo.

### 3.2 Visão de Alto Nível

A Figura 1 apresenta a visão de alto nível. Os usuários acessam a SPA servida pela CDN; a SPA chama a API por HTTPS, passando pelo balanceador de carga; a API persiste dados no PostgreSQL, usa o Redis como cache, guarda arquivos no S3 e publica eventos no RabbitMQ, que alimentam o módulo de notificações responsável por WhatsApp e email.

<img src="./media/image2.png" style="width:5.79615in;height:6.84259in" />

*Figura 1. Visão de alto nível da arquitetura do DermaCRM*

### 3.3 Camadas da Arquitetura

**Camada de Apresentação (Frontend)**\
Responsável pela interface do usuário e experiência de navegação. Comunica-se com o backend exclusivamente via API REST ou GraphQL. No DermaCRM, a interface é uma SPA em React com TypeScript, publicada no Amazon S3 e distribuída pelo Amazon CloudFront, que consome apenas a API REST do backend.

**Camada de Aplicação (Backend / API)**\
Centraliza as regras de negócio, orquestração de serviços e controle de acesso. Expõe endpoints consumidos pelo frontend e por integrações externas. Implementada em Java 21 com Spring Boot 4, organizada em módulos por domínio: pacientes, agenda, prontuário, procedimentos, relacionamento, financeiro, administração e notificações.

**Camada de Dados**\
Gerencia a persistência, recuperação e integridade das informações do sistema, incluindo bancos relacionais, não relacionais e sistemas de cache. O PostgreSQL é o banco principal, o Redis atende cache e controle de tokens e o Amazon S3 guarda fotos clínicas, laudos e termos assinados.

**Camada de Infraestrutura**\
Engloba os serviços de hospedagem, orquestração de contêineres, redes, balanceamento de carga e monitoramento. O sistema roda na AWS, região São Paulo, com contêineres Docker no Amazon ECS Fargate, Application Load Balancer, pipeline no GitHub Actions e observabilidade com Prometheus, Grafana e CloudWatch.

## 4. Componentes e Tecnologias

### 4.1 Frontend

| Item | Tecnologia / Decisão |
|----|----|
| Framework | React 19 com TypeScript |
| Gerenciamento de estado | TanStack Query para dados vindos da API (cache, revalidação) e Zustand para estado da interface (sessão, filtros, preferências) |
| Estilização | Tailwind CSS |
| Build tool | Vite |
| Biblioteca CSS | Tailwind CSS com componentes shadcn/ui (baseados em Radix UI, acessíveis e personalizáveis) |
| Testes | Vitest e Testing Library (unidade e componentes); Playwright (testes de ponta a ponta) |
| Roteamento | React Router, com rotas protegidas por perfil |
| Formulários e validação | React Hook Form com esquemas Zod |
| Cliente HTTP | Axios com interceptador para envio do JWT e renovação automática do token; tipos gerados a partir do contrato OpenAPI da API |
| Agenda | FullCalendar (visões por dia, semana e profissional, arrastar para remarcar) |
| Mapa corporal e fotos | Componente SVG próprio do corpo humano para marcar lesões e visualizador de fotos com comparação lado a lado |
| Gráficos do painel | Recharts |
| Qualidade de código | ESLint e Prettier |

**Por que esta stack:** React com TypeScript tem o maior ecossistema de componentes prontos para o que o DermaCRM precisa (calendário, gráficos, formulários complexos, upload de imagens) e tipagem estática que reduz erros na integração com a API Java. O TanStack Query elimina boa parte do código manual de carregamento e cache, e o Tailwind com shadcn/ui permite uma interface limpa e consistente sem depender de um tema pronto difícil de customizar.

**Alternativas avaliadas:**

- **Angular:** framework completo e muito usado com backends Java em empresas, com estrutura mais opinativa. Boa opção se a equipe preferir convenções rígidas, porém com curva de aprendizado maior.

- **Vue 3 com Vuetify ou PrimeVue:** sintaxe simples e componentes prontos, indicado se a equipe tiver pouca experiência com React.

- **Bootstrap ou Materialize:** mais rápidos para começar, mas geram uma aparência genérica e são menos flexíveis que o Tailwind para um produto com identidade própria.

### 4.2 Backend

| Item | Tecnologia / Decisão |
|----|----|
| Linguagem | Java 21 (LTS) |
| Framework | Spring Boot 4 (Spring Web, Spring Data JPA, Spring Security, Bean Validation, Actuator) |
| Protocolo de API | REST com JSON, versionada em /api/v1 e documentada em OpenAPI 3 (springdoc e Swagger UI); erros no padrão Problem Details (RFC 7807) |
| Autenticação | JWT assinado com RS256: token de acesso de 15 min e refresh token de 7 dias em cookie HttpOnly; senhas com BCrypt; segundo fator TOTP para médicos e administradores |
| Testes | JUnit 5, Mockito, Spring Boot Test, Testcontainers (PostgreSQL e RabbitMQ reais nos testes de integração) e Spring Modulith para testes de arquitetura |
| Build e dependências | Maven |
| Persistência | Spring Data JPA com Hibernate e pool de conexões HikariCP |
| Mapeamento de DTOs | MapStruct |
| Auditoria | Hibernate Envers (histórico de alterações) e tabela própria de log de acesso ao prontuário |
| Tarefas agendadas | Spring Scheduler com ShedLock, evitando execução duplicada quando há várias instâncias |
| Resiliência | Resilience4j (timeout, retentativa e circuit breaker nas integrações externas) |
| Geração de documentos | OpenPDF para receitas, atestados, orçamentos e termos de consentimento |

### 4.3 Banco de Dados

| Item | Tecnologia / Decisão |
|----|----|
| Banco relacional | PostgreSQL 17 (Amazon RDS) |
| Banco não relacional | Redis (chave e valor) para cache, tokens revogados e limite de requisições; Amazon S3 como armazenamento de objetos para fotos e documentos |
| Cache | Redis (Amazon ElastiCache) integrado ao Spring Cache |
| Migrations | Flyway (scripts SQL versionados no repositório) |
| Armazenamento de arquivos | Amazon S3 em produção e MinIO no ambiente local (mesma API) |
| Dados flexíveis | Colunas JSONB do PostgreSQL para formulários de anamnese configuráveis |

**Principais entidades do modelo de dados:**

- **Clinica, Unidade, Sala e Equipamento:** estrutura física e parâmetros de cada clínica.

- **Usuario, Perfil e Profissional:** acesso ao sistema; o profissional guarda CRM, RQE e especialidade.

- **Paciente:** dados pessoais e de contato, fototipo, alergias, convênio e consentimentos.

- **Agendamento:** paciente, profissional, sala, tipo (consulta, retorno, procedimento) e status (agendado, confirmado, em atendimento, realizado, faltou, cancelado).

- **Atendimento e Evolucao:** registros do prontuário vinculados ao agendamento.

- **Lesao e FotoClinica:** posição da lesão no mapa corporal, descrição e fotos associadas (data, tipo clínica ou dermatoscópica, chave do arquivo no S3).

- **Procedimento, Pacote, SessaoPacote e AplicacaoProduto:** catálogo, pacotes vendidos, sessões consumidas e produto, lote, validade e quantidade aplicados.

- **TermoConsentimento:** modelo, versão, data, IP e assinatura do paciente.

- **Lead, Campanha e MensagemEnviada:** funil de captação, regras de retorno e histórico de comunicações.

- **Orcamento e Pagamento:** valores, forma de pagamento, status e identificador da cobrança no gateway.

- **LogAcesso:** registro de cada leitura ou alteração de dados clínicos.

**Convenções:** chaves primárias UUID; colunas de criação e atualização em todas as tabelas; exclusão lógica para dados clínicos (o prontuário nunca é apagado fisicamente); índices em CPF, telefone, nome e data do agendamento; CPF e outros dados sensíveis criptografados na aplicação, com um hash separado para permitir busca; arquivos binários nunca ficam no banco, apenas seus metadados.

### 4.4 Infraestrutura e DevOps

| Item | Tecnologia / Decisão |
|----|----|
| Cloud provider | AWS, região São Paulo (dados mantidos no Brasil): ECS Fargate, RDS, ElastiCache, S3, Amazon MQ, CloudFront |
| Contêineres | Docker (imagem da API) e Docker Compose no ambiente local; orquestração pelo Amazon ECS Fargate. Kubernetes não é necessário na versão 1.0 por custo e complexidade |
| CI/CD | GitHub Actions, com imagens publicadas no Amazon ECR |
| Monitoramento | Spring Boot Actuator e Micrometer, Prometheus e Grafana (painéis e alertas) |
| Logs | Logback em formato JSON com identificador de correlação por requisição, centralizados no Amazon CloudWatch Logs |
| CDN | Amazon CloudFront servindo o frontend hospedado no S3 |
| Mensageria | RabbitMQ (Amazon MQ em produção) |
| Infraestrutura como código | Terraform |
| DNS e certificados | Amazon Route 53 e AWS Certificate Manager |
| Qualidade e segurança no pipeline | SonarCloud, Dependabot, OWASP Dependency Check, Trivy (imagens) e gitleaks (segredos no código) |

**Etapas do pipeline de CI/CD:**

1.  **Pull request:** lint, testes unitários e de integração com Testcontainers, cobertura mínima de 70% e análise no SonarCloud. O merge só é liberado com todas as verificações aprovadas e revisão de outro integrante.

2.  **Merge na branch main:** build da imagem Docker, varredura com Trivy, publicação no ECR e deploy automático em homologação. As migrações Flyway rodam na subida da aplicação.

3.  **Frontend:** build com Vite, envio dos arquivos para o S3 e invalidação do cache do CloudFront.

4.  **Tag de versão:** deploy em produção após aprovação manual, com atualização gradual das tarefas do ECS e rollback automático para a versão anterior se os health checks falharem.

**Observação para o contexto acadêmico:** para a apresentação do trabalho, toda a solução pode rodar em uma única máquina virtual com Docker Compose (API, PostgreSQL, Redis, RabbitMQ e MinIO), mantendo o mesmo desenho lógico com custo próximo de zero. A arquitetura em AWS descrita aqui representa o alvo de produção.

## 5. Fluxo de Dados e Integrações

### 5.1 Fluxo Principal de Requisição

O fluxo abaixo descreve o agendamento de um procedimento estético a partir de um pacote, que é a operação mais representativa do sistema:

1.  Na tela de agenda (React), a recepcionista seleciona paciente, procedimento, profissional, sala e horário. O formulário é validado no navegador com React Hook Form e Zod.

2.  O frontend envia POST /api/v1/agendamentos por HTTPS, com o token JWT no cabeçalho Authorization.

3.  O Application Load Balancer termina o TLS e encaminha a requisição para uma das instâncias saudáveis da API.

4.  O filtro do Spring Security valida assinatura e expiração do token, carrega o perfil do usuário e verifica a permissão exigida pelo endpoint.

5.  O controller valida o DTO com Bean Validation e chama o serviço de agenda.

6.  O serviço aplica as regras de negócio: disponibilidade do profissional, da sala e do equipamento, ausência de conflito de horário e saldo de sessões no pacote. Tudo ocorre em uma única transação no PostgreSQL; o controle de versão otimista impede que duas pessoas reservem o mesmo horário ao mesmo tempo.

7.  Na mesma transação é gravado o evento AgendamentoCriado na tabela de saída (padrão Outbox), que depois é publicado no RabbitMQ.

8.  A API responde 201 Created com os dados do agendamento. O TanStack Query invalida o cache da agenda e a tela é atualizada.

9.  De forma assíncrona, o módulo de notificações consome o evento e envia a confirmação por WhatsApp. Quando o paciente responde, a Meta chama o webhook da API e o status passa para confirmado.

Em caso de erro, a API devolve o código HTTP adequado (400, 401, 403, 404, 409 ou 422) no formato Problem Details, e o frontend exibe uma mensagem compreensível ao usuário. Toda requisição recebe um identificador de correlação que aparece nos logs, facilitando o rastreamento.

### 5.2 Integrações Externas

| Serviço | Finalidade | Protocolo | Responsável |
|----|----|----|----|
| WhatsApp Business Cloud API (Meta) | Confirmações, lembretes, campanhas de retorno e recebimento das respostas dos pacientes | REST e Webhook | Meta (fornecedor); módulo de notificações |
| Amazon SES | Emails transacionais: lembretes, recuperação de senha, envio de termos assinados | SDK AWS | AWS; módulo de notificações |
| ViaCEP | Preenchimento automático de endereço a partir do CEP | REST | ViaCEP (serviço público); módulo de pacientes |
| Asaas | Cobranças por Pix, boleto e cartão e confirmação de pagamento | REST e Webhook | Asaas (fornecedor); módulo financeiro |
| Amazon S3 | Armazenamento de fotos clínicas, laudos e termos assinados | SDK AWS com URLs assinadas | AWS; módulo de prontuário |
| Memed (opcional) | Prescrição digital com assinatura por certificado ICP Brasil | SDK JavaScript e REST | Memed (fornecedor); módulo de prontuário |
| Google Calendar API (opcional) | Sincronizar a agenda do profissional com o calendário pessoal | REST com OAuth 2.0 | Google; módulo de agenda |

Cada integração fica atrás de uma interface própria (adaptador), de modo que trocar de fornecedor, por exemplo do Asaas para outro gateway, não afeta as regras de negócio. Todas as chamadas têm timeout, retentativa com espera crescente e circuit breaker (Resilience4j). Webhooks recebidos são validados por token ou assinatura do fornecedor e processados de forma idempotente, para que uma notificação repetida não gere efeito duplicado.

### 5.3 Eventos e Mensageria

O DermaCRM usa **RabbitMQ** (Amazon MQ em produção) para tudo que não precisa acontecer durante a requisição do usuário. Os módulos publicam eventos de domínio em uma exchange do tipo topic, e cada consumidor tem sua própria fila. Os principais eventos são:

- **AgendamentoCriado, AgendamentoRemarcado e AgendamentoCancelado:** envio de confirmação ao paciente e atualização da lista de espera.

- **LembreteDevido:** gerado por uma tarefa agendada 24 horas e 2 horas antes de cada atendimento.

- **ProcedimentoRealizado:** baixa da sessão do pacote, envio de orientações de cuidados e agendamento automático da campanha de retorno.

- **PagamentoConfirmado:** recebido por webhook do gateway, atualiza o financeiro e libera o pacote.

- **TermoAssinado:** gera o PDF do termo, guarda no S3 e envia uma cópia ao paciente por email.

- **FotoEnviada:** gera miniaturas e remove metadados de localização da imagem.

- **LeadCriado:** avisa a recepção sobre um novo contato a ser atendido.

A publicação usa o padrão Outbox, garantindo que nenhum evento se perca se a aplicação cair logo após o commit. Os consumidores são idempotentes (controlam o identificador de cada evento), fazem até 3 retentativas com espera crescente e, se ainda falharem, enviam a mensagem para uma fila de mensagens mortas (DLQ), que gera alerta para análise.

## 6. Segurança

### 6.1 Autenticação e Autorização

A autenticação usa email e senha (armazenada com BCrypt). Após o login, a API emite um **token de acesso JWT** de 15 minutos, assinado com RS256, e um **refresh token** de 7 dias, enviado em cookie HttpOnly, Secure e SameSite Strict. Cada renovação troca o refresh token por um novo (rotação), e tokens revogados ficam registrados no Redis até expirarem. Médicos e administradores usam segundo fator de autenticação (TOTP), e a conta é bloqueada temporariamente após 5 tentativas de login sem sucesso.

A autorização segue o modelo **RBAC** (controle de acesso por perfil), com permissões granulares:

- **Administrador:** usuários, perfis, unidades, configurações e relatórios gerenciais. Não acessa o conteúdo clínico, a menos que também seja profissional de saúde.

- **Dermatologista:** prontuário completo, fotos, prescrições, procedimentos e agenda própria.

- **Enfermagem e equipe técnica:** registro de procedimentos, produtos aplicados e fotos; leitura limitada do prontuário.

- **Recepção:** cadastro de pacientes, agenda, leads e confirmações. Não acessa o prontuário.

- **Financeiro:** orçamentos, pagamentos e repasses. Não acessa o prontuário.

Na API, cada endpoint declara a permissão exigida com @PreAuthorize, e todas as consultas são filtradas pela clínica do usuário, impedindo que uma clínica veja dados de outra. No frontend, rotas e botões são exibidos conforme as permissões do usuário apenas para melhorar a experiência; a decisão de acesso é sempre do backend.

### 6.2 Proteção de Dados

Dados de saúde são **dados pessoais sensíveis** segundo a LGPD (art. 5º, II, e art. 11), e fotos clínicas exigem cuidado redobrado. As medidas adotadas são:

- **Em trânsito:** HTTPS obrigatório com TLS 1.2 ou superior em todas as conexões, HSTS habilitado e conexões internas com banco, cache e fila também criptografadas.

- **Em repouso:** criptografia AES 256 gerenciada pelo AWS KMS no RDS, no S3, nos snapshots e nos backups. CPF e outros identificadores são criptografados também na aplicação.

- **Fotos clínicas:** bucket privado e sem acesso público, URLs assinadas válidas por 5 minutos, remoção de metadados EXIF (inclusive localização) e uso em divulgação somente com termo de autorização de imagem assinado.

- **Consentimento e direitos do titular:** registro do consentimento com versão do termo, data e IP; exportação dos dados do paciente sob solicitação e correção de dados cadastrais.

- **Retenção:** o prontuário é guardado por no mínimo 20 anos a partir do último registro (Lei 13.787/2018) e não é eliminado a pedido do titular, por se tratar de obrigação legal; dados de leads não convertidos são anonimizados após 2 anos.

- **Minimização:** logs não registram dados clínicos nem documentos completos (CPF e telefone aparecem mascarados), e o ambiente de homologação usa apenas dados anonimizados.

- **Governança:** cada clínica indica seu encarregado de dados (DPO), e a trilha de auditoria permite responder quem acessou cada prontuário e quando.

### 6.3 Gestão de Segredos

Nenhum segredo fica no código ou no repositório. Em produção, credenciais do banco (com rotação automática), chaves de assinatura do JWT e tokens de WhatsApp, Asaas e demais integrações ficam no **AWS Secrets Manager** e são injetados nas tarefas do ECS como variáveis de ambiente. Configurações não sensíveis ficam no AWS Systems Manager Parameter Store.

No ambiente local, cada desenvolvedor usa um arquivo .env ignorado pelo Git, a partir de um .env.example versionado sem valores reais. O GitHub Actions acessa a AWS por OIDC, assumindo um papel IAM temporário, sem chaves de acesso permanentes. Todos os papéis IAM seguem o princípio do menor privilégio, e o gitleaks bloqueia commits que contenham segredos.

### 6.4 Práticas de Segurança Aplicadas

As principais práticas adotadas incluem validação e sanitização de entradas, proteção contra SQL Injection e XSS, rate limiting, CORS configurado por ambiente e análise estática de vulnerabilidades no pipeline de CI/CD.

No DermaCRM, essas práticas se concretizam em:

- Validação de toda entrada com Bean Validation no backend e Zod no frontend.

- Consultas sempre parametrizadas via JPA, sem concatenação de SQL.

- Escape automático do React, sem uso de HTML injetado diretamente, e política de segurança de conteúdo (CSP) restritiva.

- Limite de requisições com Bucket4j e Redis, mais rígido nas rotas de login e recuperação de senha.

- CORS liberado apenas para o domínio do frontend de cada ambiente.

- Validação de uploads pelo tipo real do arquivo e tamanho máximo, aceitando apenas JPEG, PNG, HEIC e PDF.

- Cabeçalhos de segurança do Spring Security (HSTS, proteção contra clickjacking e contra detecção indevida de tipo de conteúdo).

- Referência ao OWASP Top 10 nas revisões de código e varredura de dependências e imagens a cada build.

## 7. Escalabilidade e Performance

### 7.1 Estratégia de Escalabilidade

O sistema escala **horizontalmente**. A API é stateless: não guarda sessão em memória, pois a autenticação é feita por JWT e todo estado fica no PostgreSQL, no Redis ou no S3. Assim, qualquer instância atende qualquer requisição. Em produção rodam no mínimo 2 tarefas no ECS, com escalonamento automático até 6 quando a CPU média passa de 70% ou o volume de requisições por tarefa ultrapassa o limite definido.

Os componentes stateful são serviços gerenciados: o PostgreSQL escala verticalmente (instância maior) e, se os relatórios pesarem, ganha uma réplica de leitura dedicada a eles; Redis e RabbitMQ são gerenciados pela AWS; o S3 escala sem limite prático. O frontend é estático e servido pela CDN. Tarefas pesadas, como gerar PDFs e miniaturas de fotos, rodam de forma assíncrona pelas filas, sem ocupar o tempo de resposta da API.

### 7.2 Estratégia de Cache

O cache é aplicado em três níveis:

- **Frontend:** arquivos estáticos com nome versionado por hash ficam em cache no CloudFront e no navegador por 1 ano, enquanto o index.html não é cacheado, garantindo que novas versões cheguem na hora. O TanStack Query mantém em memória os dados já carregados e revalida em segundo plano.

- **API:** o Redis, via Spring Cache, guarda dados lidos com frequência e pouco alterados, como catálogo de procedimentos, profissionais, salas e convênios (TTL de 10 minutos, invalidado quando há alteração), além da disponibilidade da agenda (TTL de 60 segundos).

- **Banco de dados:** índices adequados às consultas mais comuns e cache interno do próprio PostgreSQL.

Por segurança, dados do prontuário e fotos clínicas **não** são guardados em cache compartilhado; são sempre lidos da fonte com verificação de permissão.

### 7.3 Balanceamento de Carga

O tráfego da API passa por um **AWS Application Load Balancer**, que distribui as requisições entre as tarefas do ECS em duas zonas de disponibilidade usando o algoritmo round robin. O ALB termina o TLS com certificado do AWS Certificate Manager e redireciona HTTP para HTTPS.

A cada 30 segundos o balanceador consulta /actuator/health/readiness em cada instância; uma instância que falha é retirada do pool até se recuperar. Como a API não guarda sessão, não há necessidade de sessão fixa (sticky session). Durante deploys, o ALB deixa as requisições em andamento terminarem antes de desligar uma instância antiga. O frontend é distribuído pelos pontos de presença do CloudFront.

## 8. Disponibilidade e Recuperação

### 8.1 Estratégia de Backup

- **Banco de dados:** backup automático diário do RDS com retenção de 35 dias e recuperação para qualquer ponto no tempo (PITR), com granularidade de cerca de 5 minutos. Um snapshot semanal é copiado pelo AWS Backup para um cofre isolado em outra conta AWS, protegendo contra exclusão acidental ou ataque.

- **Arquivos (fotos, laudos e termos):** versionamento ativado no S3, o que permite recuperar arquivos apagados ou sobrescritos, e movimentação automática de fotos com mais de 1 ano para uma classe de armazenamento mais barata.

- **Redis e filas:** não precisam de backup, pois o cache é reconstruído a partir do banco e os eventos pendentes ficam na tabela Outbox.

- **Infraestrutura:** descrita em Terraform no repositório, podendo ser recriada a partir do código.

- **Teste de restauração:** uma vez por mês, um backup é restaurado em homologação para comprovar que funciona e medir o tempo gasto.

### 8.2 Plano de Recuperação de Desastres (DR)

Os objetivos definidos são **RTO de 4 horas** (tempo máximo para o sistema voltar) e **RPO de 15 minutos** (perda máxima de dados aceitável). Os cenários previstos são:

- **Falha de uma instância da API:** o ECS substitui a tarefa automaticamente em poucos minutos, sem ação manual.

- **Falha de uma zona de disponibilidade:** o RDS opera com réplica em espera em outra zona e faz failover automático em 1 a 2 minutos; as tarefas da API já estão distribuídas entre as duas zonas.

- **Exclusão ou corrupção de dados:** restauração do banco para o momento anterior ao incidente via PITR, em uma nova instância, seguida de validação e troca da conexão.

- **Perda da conta ou do ambiente:** recriação da infraestrutura com Terraform e restauração a partir das cópias no cofre isolado.

Em qualquer cenário, o procedimento segue: identificar e classificar o incidente, comunicar as clínicas, executar o roteiro de recuperação documentado, validar a integridade dos dados e registrar uma análise do ocorrido com ações para evitar a repetição.

### 8.3 Health Checks e Alertas

A API expõe, pelo Spring Boot Actuator, os endpoints /actuator/health/liveness (a aplicação está viva) e /actuator/health/readiness (está pronta para receber tráfego, verificando PostgreSQL, Redis e RabbitMQ), além de /actuator/prometheus com as métricas para o Prometheus. Esses endpoints não ficam expostos publicamente, exceto os de saúde usados pelo balanceador. A disponibilidade do frontend e da API é verificada externamente a cada minuto pelo CloudWatch Synthetics.

Os alertas são configurados no Grafana e enviados por email e por um canal da equipe (Discord ou Slack):

- Taxa de erros 5xx acima de 2% por 5 minutos.

- Tempo de resposta p95 acima de 800 ms por 10 minutos.

- CPU ou memória das tarefas acima de 80% por 10 minutos.

- Uso do pool de conexões do banco acima de 80%.

- Qualquer mensagem na fila de mensagens mortas ou mais de 500 mensagens acumuladas.

- Falha em mais de 10% dos envios de WhatsApp em 15 minutos.

- Backup não concluído ou certificado TLS vencendo em menos de 15 dias.

## 9. Ambientes

| Ambiente | Finalidade | URL / Endereço | Observações |
|----|----|----|----|
| Desenvolvimento | Desenvolvimento local | localhost:5173 (frontend) e localhost:8080 (API) | Docker Compose com PostgreSQL, Redis, RabbitMQ, MinIO e Mailpit; dados fictícios |
| Homologação | Testes e validação | hml.dermacrm.com.br (sugestão, domínio a definir) | Espelho da produção em escala reduzida; dados anonimizados; deploy automático a cada merge na main |
| Produção | Uso pelos usuários finais | app.dermacrm.com.br (sugestão, domínio a definir) | Alta disponibilidade em duas zonas; deploy com aprovação manual |

## 10. Decisões Arquiteturais

### ADR-001: Monolito modular com Spring Boot

**Contexto:** A equipe tem dois desenvolvedores e o prazo de um semestre. O domínio é coeso e tem operações que atravessam vários módulos na mesma transação (agendar um procedimento consome sessão de pacote e gera lançamento financeiro). O custo de infraestrutura precisa ser baixo.

**Decisão:** Construir o backend como uma única aplicação Spring Boot dividida em módulos por domínio, com fronteiras verificadas pelo Spring Modulith e comunicação entre módulos por interfaces de serviço e eventos. O frontend é uma aplicação separada.

**Consequências:** Positivas: deploy, depuração e testes mais simples, transações ACID sem complexidade distribuída e custo operacional menor. Negativas: a aplicação escala como um bloco único, e existe risco de acoplamento se as fronteiras dos módulos não forem respeitadas. O uso de eventos facilita extrair módulos, como o de notificações, para serviços próprios no futuro.

### ADR-002: React com TypeScript no frontend

**Contexto:** O sistema tem telas ricas em interação (agenda com arrastar e soltar, mapa corporal, comparação de fotos, formulários longos de prontuário) e precisa de integração confiável com uma API Java. Foram avaliados React, Angular e Vue.

**Decisão:** Adotar React 19 com TypeScript e Vite, TanStack Query para dados do servidor, Zustand para estado local, Tailwind CSS com shadcn/ui para a interface e tipos gerados a partir do contrato OpenAPI do backend.

**Consequências:** Positivas: maior ecossistema de bibliotecas prontas (FullCalendar, Recharts, React Hook Form), tipagem ponta a ponta com a API e ampla oferta de material de estudo. Negativas: o React não é um framework completo, então a equipe precisa definir padrões de pastas, estado e chamadas à API; o Angular entregaria essas convenções prontas, ao custo de uma curva de aprendizado maior.

### ADR-003: PostgreSQL para dados e Amazon S3 para fotos clínicas

**Contexto:** Os dados do sistema são fortemente relacionais e transacionais (pacientes, agenda, pacotes, pagamentos), mas a anamnese precisa de formulários configuráveis. As fotos clínicas são volumosas e crescem continuamente.

**Decisão:** Usar PostgreSQL como banco principal, com colunas JSONB para os formulários flexíveis e migrações versionadas com Flyway. Guardar as imagens e documentos no Amazon S3, mantendo no banco apenas os metadados e a chave de cada arquivo.

**Consequências:** Positivas: integridade referencial, consultas e relatórios em SQL, backups do banco menores e rápidos e armazenamento de imagens barato e durável. Negativas: banco e arquivos ficam em locais diferentes, exigindo uma rotina periódica para identificar arquivos sem registro correspondente.

## 11. Glossário

| Termo | Definição |
|----|----|
| ADR | Architecture Decision Record: registro de uma decisão de arquitetura e seus motivos |
| ALB | Application Load Balancer, balanceador de carga da AWS |
| API | Interface de Programação de Aplicações |
| CDN | Rede de Distribuição de Conteúdo |
| CI/CD | Integração e Entrega Contínua |
| CID 10 | Classificação Internacional de Doenças, 10ª revisão |
| CRM | Customer Relationship Management: gestão do relacionamento com o cliente (neste documento, o paciente). Não confundir com o registro do médico no Conselho Regional de Medicina |
| Dermatoscopia | Exame da pele com aparelho de aumento e iluminação próprios (dermatoscópio), usado para avaliar pintas e lesões |
| DLQ | Dead Letter Queue: fila que recebe mensagens que falharam após todas as tentativas |
| Fototipo de Fitzpatrick | Classificação da pele em seis tipos conforme a reação ao sol, usada para indicar procedimentos e tratamentos |
| JPA | Jakarta Persistence API, especificação Java de mapeamento objeto relacional |
| JWT | JSON Web Token |
| LGPD | Lei Geral de Proteção de Dados Pessoais (Lei 13.709/2018) |
| NPS | Net Promoter Score: indicador de satisfação e recomendação |
| Outbox | Padrão que grava eventos na mesma transação dos dados e permite publicar esses eventos depois com segurança |
| PEP | Prontuário Eletrônico do Paciente |
| PITR | Point in Time Recovery: restauração do banco para um momento específico |
| RBAC | Role Based Access Control: controle de acesso por perfil |
| RPO | Recovery Point Objective: quantidade máxima de dados que se aceita perder, medida em tempo |
| RQE | Registro de Qualificação de Especialista, emitido pelo Conselho Regional de Medicina |
| RTO | Recovery Time Objective: tempo máximo para restabelecer o sistema após uma falha |
| SPA | Single Page Application: aplicação web carregada uma vez e atualizada dinamicamente no navegador |
| TLS | Transport Layer Security, protocolo de criptografia das conexões HTTPS |
| TTL | Time to Live: tempo de validade de um item em cache |
| Webhook | Chamada HTTP que um serviço externo faz ao sistema para avisar sobre um evento |

## 12. Histórico de Revisões

| Versão | Data | Autor | Descrição das Alterações |
|----|----|----|----|
| 1.0 | 29/10/2026 | João Pedro Souza Passos e Vinicius Brandão de Carvalho | Criação do documento e definição inicial da arquitetura |
|  |  |  |  |
