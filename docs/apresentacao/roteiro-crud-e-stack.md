# Roteiro do CRUD e guia da stack

Duas partes:
1. O roteiro para mostrar ao professor um CRUD completo, o de **pacientes**, em cerca de 6 minutos.
2. O que você precisa saber da stack: o que cada peça faz, por que foi escolhida e como uma requisição atravessa o sistema.

Todos os dados são fictícios, do seed da demo.

---

## Parte 1: roteiro do CRUD de pacientes

### Antes de começar (2 minutos, sem o professor)
* **Demo local:** rode `make up` e abra `http://localhost:5173`. A senha de todas as contas é `DermaDemo2026`.
* **Demo hospedada:** rode `make prod-up` com o túnel ligado e use a senha gerada pelo `gerar-segredos.sh`.
* **Contas:**
  * `recepcao@demo.dermacrm.local`: é o perfil que cadastra paciente no dia a dia e entra sem código de autenticador.
  * `avaliador@demo.dermacrm.local`: tem os cinco perfis, para o professor testar tudo depois.
* **CPF de teste:** deixe anotado um CPF válido e fictício, por exemplo `529.982.247-25`.

### Por que pacientes
É a entidade central do sistema e tem as quatro operações com regras de verdade:
* validação no navegador e no servidor;
* CPF cifrado;
* permissão por perfil;
* exclusão que não apaga, porque é dado de saúde.

### 1. Read: listar e buscar (1 min)
1. Entre como **Recepção**. No menu, clique em **Pacientes**.
2. Mostre a tabela: 40 pacientes, em páginas de 15 ("página 1 de 3").
3. Mostre o **CPF mascarado** (`***.***.000-**`).
4. Digite `Ana` no campo **Buscar paciente**. A lista filtra sozinha, com uma pequena espera enquanto você digita.
5. Busque por telefone também, por exemplo `99999-1000`.

**O que falar:**
* A busca e a paginação acontecem no servidor (`GET /api/v1/pacientes?busca=...&pagina=...`), não no navegador.
* O CPF nunca fica legível no banco. Ele é gravado cifrado com AES-256-GCM, mais um hash separado, e é o hash que permite buscar por CPF sem decifrar nada. Na tela ele aparece mascarado.

### 2. Create: cadastrar (2 min)
1. Clique em **Novo paciente**.
2. **Mostre a validação primeiro.** Clique em **Cadastrar paciente** com o formulário vazio: cada campo obrigatório mostra a sua mensagem.
3. Coloque uma data de nascimento no futuro: "A data precisa ser no passado".
4. No campo **CPF (opcional)**, digite `111.111.111-11`: "CPF inválido". O dígito verificador é conferido.
5. Preencha certo:
   * **Nome completo:** `Paciente Teste da Banca`
   * **Data de nascimento:** uma data passada
   * **Sexo:** qualquer um
   * **Telefone (WhatsApp):** `(61) 98888-0000`
   * **CPF:** `529.982.247-25`
   * **CEP:** `70390-000`. O endereço se preenche sozinho pela consulta de CEP. Se o serviço de CEP falhar, aparece "CEP não encontrado. Preencha o endereço à mão." e o cadastro continua.
   * **Fototipo de Fitzpatrick** e **Alergias**, por exemplo `Dipirona`, que são campos do domínio da dermatologia.
6. Clique em **Cadastrar paciente**. Aparece o aviso "Paciente cadastrado" e a ficha abre.
7. **Mostre a regra do servidor.** Volte em **Novo paciente** e cadastre outro com o **mesmo CPF**. O navegador aceita, mas o servidor recusa com 409, e o campo mostra "Já existe um paciente com este CPF".

**O que falar:**
* A validação existe duas vezes: Zod no navegador, para a resposta ser imediata, e Bean Validation com as regras do serviço no servidor. Nunca se confia no cliente.
* O erro volta no formato Problem Details (RFC 9457), com um código (`cpf-em-uso`) que a tela transforma numa mensagem no campo certo.

### 3. Read: a ficha (30 s)
1. Na ficha, mostre o título com a idade calculada e as abas: **Cadastro**, **Linha do tempo**, **Pacotes**, **Termos**, **Financeiro** e **Pedidos do titular**.
2. Explique que as abas mudam conforme o perfil. A Recepção não vê o prontuário, que é só da dermatologia e da enfermagem, com leitura limitada.

### 4. Update: editar (1 min)
1. Abra a aba **Cadastro**. É o mesmo formulário, já preenchido.
2. Troque o telefone e acrescente uma alergia.
3. Clique em **Salvar alterações**. Aparece o aviso "Cadastro atualizado".
4. Volte para a lista e mostre a alteração.

**O que falar:**
* `PUT /api/v1/pacientes/{id}`, com as mesmas validações da criação.
* A lista se atualiza sem recarregar a página, porque o TanStack Query invalida o cache da consulta depois de salvar.

### 5. Delete: inativar, nunca apagar (1 min)
1. Na aba **Cadastro**, desmarque **Cadastro ativo** e salve. A ficha passa a mostrar **Inativo**.
2. Na lista, o paciente some. Marque **Mostrar inativos** e ele volta, identificado.
3. Marque **Cadastro ativo** de novo para reativar.

**O que falar (é aqui que se ganha ponto):**
* Paciente e prontuário **não têm exclusão física**. É dado de saúde (LGPD, art. 11), e o prontuário médico precisa ser guardado por 20 anos (Resolução CFM 1.821/2007).
* Por isso o "delete" do CRUD é lógico: a inativação esconde o paciente da operação, mas preserva o histórico. Os triggers do banco impedem apagar evolução assinada.
* Os direitos do titular existem por outro caminho, com registro:
  * exportação dos dados em JSON;
  * pedido de correção;
  * anonimização automática de leads parados há 2 anos.
* **Contraste:** onde não há dado clínico, a exclusão é física. Em **Leads**, que são contatos de marketing, o lead pode ser excluído de verdade (`DELETE /api/v1/leads/{id}`), a não ser que já tenha virado paciente.

### 6. Segurança do CRUD (1 min, se houver tempo)
1. **Sair**. Entrar como `financeiro@demo.dermacrm.local`. Em Pacientes, o botão **Novo paciente** não aparece, porque o Financeiro só lê.
2. **Mostre que o servidor decide, não a tela.** Pelo Swagger, a mesma chamada de criação com o token do Financeiro responde **403**, e sem token responde **401**. O Swagger fica na porta da API: `http://localhost:8080/swagger-ui.html` na demo local (8081 se você subiu com `API_PORTA=8081`).
3. Entre como `admin@demo.dermacrm.local`. O administrador **não vê pacientes**: administra a clínica, não lê dado de saúde.
4. Cite o isolamento: cada consulta é filtrada pela clínica que vem do token (`@TenantId`). Na demo existe uma segunda clínica, e uma nunca vê dado da outra. Isso é testado em `IsolamentoEntreClinicasIT`.
5. Cite a matriz de permissões: `PermissoesIT` testa os 5 perfis em **todos** os endpoints, inclusive os casos negados. São 618 casos, e o build falha se algum endpoint novo ficar fora da matriz.

### Perguntas prováveis
* **Por que não apagar o paciente?**
  Por lei. Dado de saúde tem guarda obrigatória e trilha de acesso. A inativação resolve o uso do dia a dia sem perder o histórico.
* **E se o front for burlado?**
  Não muda nada: toda decisão é do backend. O `@PreAuthorize` fica em todo endpoint, a clínica vem do token e o servidor valida tudo de novo.
* **Como o CPF é buscado se está cifrado?**
  Pelo hash, que é determinístico. Ele permite comparar sem decifrar. A cifra é para ler, o hash é para buscar.
* **Onde está o teste disso?**
  * `PacientesIT`: o CRUD e as regras;
  * `PermissoesIT`: os perfis;
  * `IsolamentoEntreClinicasIT`: as clínicas;
  * o e2e `pacientes.spec.ts`, no Playwright com axe.

---

## Parte 2: a stack, o que faz e por que

### Visão de 30 segundos
É um **monolito modular**: um único backend Spring Boot dividido em módulos de domínio, com as fronteiras verificadas automaticamente, mais uma SPA React.

```
Navegador (React)
   │  HTTPS
Caddy (HTTPS automático, cabeçalhos de segurança)
   ├── arquivos da SPA
   └── /api ──► Spring Boot (Java 21)
                  módulos: pacientes, agenda, prontuario, procedimentos,
                  relacionamento, financeiro, administracao, notificacoes, lgpd
                  ├── PostgreSQL 17  (dados, JSONB, Flyway)
                  ├── Redis 8        (limite de requisições)
                  ├── RabbitMQ 4     (eventos para fora)
                  ├── S3 / RustFS    (fotos e PDFs, URL assinada)
                  └── Mailpit        (emails na demo)
```

**Por que monolito modular e não microsserviços (ADR 001):**
* A equipe tem duas pessoas, e o domínio de uma clínica é muito integrado: a agenda conversa com os pacotes, o prontuário e o financeiro.
* Microsserviço traria rede, deploy e consistência distribuída sem ganho nenhum aqui.
* O Spring Modulith dá a disciplina de microsserviço dentro de um processo só: um módulo só usa a API pública do outro ou eventos, e o teste `ModularidadeTest` reprova o build se alguém furar.
* Se um dia precisar, um módulo sai como serviço com fronteira já limpa.

### Uma requisição de ponta a ponta: "Cadastrar paciente"
1. **Formulário:** o React Hook Form junta os campos e o Zod valida no navegador.
2. **Chamada:** o cliente HTTP é **gerado** a partir do contrato OpenAPI. O front nunca escreve uma chamada à mão, então, se a API mudar, a tela quebra na compilação e não em produção.
3. **Token:** a requisição leva o token de acesso JWT, assinado com RS256.
4. **Caddy:** recebe em HTTPS e encaminha `/api` para o Spring Boot.
5. **Spring Security:** valida a assinatura do JWT. O `@PreAuthorize("hasAuthority('PACIENTE_EDITAR')")` decide se o perfil pode.
6. **Controller:** recebe o DTO validado com `@Valid`. O MapStruct converte DTO e entidade em código gerado na compilação, sem reflexão.
7. **Service:** aplica a regra de negócio, ou seja, confere o CPF, cifra, calcula o hash e checa duplicidade.
8. **JPA/Hibernate:** grava com o `clinica_id` do token (`@TenantId`). O cliente nunca informa a clínica.
9. **PostgreSQL:** o esquema é versionado pelo Flyway, e uma migration nunca é editada depois de ir para a `main`.
10. **Resposta:** volta o DTO. Se der erro, o tratador central responde em Problem Details. O TanStack Query atualiza o cache e a tela.

### Backend

| Peça | O que faz no DermaCRM | Por que esta |
|---|---|---|
| **Java 21** | Linguagem | LTS atual. Records, pattern matching e virtual threads disponíveis. |
| **Spring Boot 4.2** | Base da aplicação: injeção de dependência, web, perfis `local`, `demo` e `prod` | Padrão de mercado em backend corporativo, com ecossistema completo. |
| **Spring Modulith 2.2** | Fronteiras entre módulos testadas no build; registro de eventos que funciona como Outbox | Garante a arquitetura por teste, não por boa vontade. |
| **Outbox (Modulith)** | O evento (`AgendamentoCriado`, `LeadCriado`, `PagamentoConfirmado`) é gravado na mesma transação dos dados e publicado depois. Se o RabbitMQ cair, nada se perde. | Evita o problema clássico de gravar no banco e não conseguir avisar a fila. |
| **Spring Security** | JWT RS256 de curta duração; refresh token opaco no banco, com rotação e detecção de reuso; TOTP (segundo fator) para médicos e administradores; bloqueio após tentativas | Controle total sem depender de provedor externo. A decisão de acesso fica sempre no servidor. |
| **JPA/Hibernate + `@TenantId`** | Persistência; toda consulta filtrada pela clínica automaticamente | O isolamento multi clínica não depende de alguém lembrar de um `WHERE`. |
| **PostgreSQL 17 + Flyway** | Banco relacional, com JSONB para a anamnese (campos flexíveis); migrations versionadas | Dados relacionais fortes e flexibilidade onde o formulário clínico varia. |
| **MapStruct** | Converte entidade em DTO | Código gerado na compilação: rápido e com erro de mapeamento pego pelo compilador. |
| **Problem Details** | Formato padrão de erro (RFC 9457), com código para a tela | O front trata erro de forma uniforme. |
| **springdoc OpenAPI** | Gera o contrato `docs/api/openapi.json` e o Swagger | É a fonte do cliente gerado no frontend. |
| **RabbitMQ 4** | Recebe os eventos externalizados (notificações, integrações) | Desacopla o envio de WhatsApp e email da requisição do usuário. |
| **Redis 8 + Bucket4j** | Limite de requisições por IP no login (10 por minuto) e no webhook (30 por minuto) | Contra força bruta, com contador compartilhado entre instâncias. |
| **ShedLock** | Garante que tarefas agendadas rodem em uma instância só: lembretes de 24 h e 2 h, anonimização diária | Com duas instâncias, o paciente não recebe o lembrete duas vezes. |
| **Resilience4j** | Disjuntor e nova tentativa nos adaptadores externos: CEP, WhatsApp e gateway de pagamento | Se o serviço externo cair, o sistema degrada com elegância em vez de travar. |
| **S3 (RustFS no local)** | Fotos clínicas e PDFs em bucket privado, com URL assinada de 5 minutos; a foto é recodificada e perde o EXIF e o GPS | A foto nunca fica pública, e o RustFS fala a mesma API do S3 da AWS. |
| **OpenPDF** | Receita, atestado, laudo, termo e orçamento em PDF | Sem licença comercial. |
| **Micrometer, Prometheus e Grafana** | Métricas na porta de gestão 9090, separada da API | Observabilidade sem expor o Actuator ao público. |

### Frontend

| Peça | O que faz | Por que esta |
|---|---|---|
| **React 19 + TypeScript 6** | Interface | Ecossistema maduro. O TypeScript estrito transforma contrato quebrado em erro de compilação. |
| **Vite 8** | Servidor de desenvolvimento e build | Rápido. |
| **React Router** | Rotas, com `RotaProtegida` por permissão | Esconde telas que o perfil não pode ver (a segurança real continua no backend). |
| **TanStack Query** | Busca, cache e invalidação dos dados do servidor | Tira do código o "carregando, erro, recarregar" feito à mão. |
| **Zustand** | Estado local pequeno: sessão e permissões | Simples, sem o peso do Redux. |
| **React Hook Form + Zod** | Formulários e validação | Validação declarativa, com mensagens por campo. |
| **Cliente gerado (`@hey-api/openapi-ts`)** | Todas as chamadas à API | Front e back nunca divergem em silêncio. |
| **Tailwind 4 + shadcn/ui** | Visual e componentes acessíveis, com a paleta CEUB em tokens | Componentes que são código do projeto, não uma caixa-preta, e o tema troca num lugar só. |
| **FullCalendar 7** | Agenda semanal com arrastar e soltar | Resolve um componente difícil de fazer bem. |
| **Recharts** | Gráficos do painel | Simples e declarativo. |

### Infraestrutura e entrega

| Peça | O que faz |
|---|---|
| **Docker Compose (dev)** | Sobe tudo com `make up`: Postgres, Redis, RabbitMQ, RustFS, Mailpit, API e web. |
| **Compose de produção + Caddy** | Servidor único. O Caddy dá HTTPS automático e aplica os cabeçalhos de segurança: CSP, HSTS, nosniff e frame-ancestors. Banco, fila e armazenamento ficam sem porta pública. |
| **`gerar-segredos.sh`** | Gera chaves JWT, senhas, a chave de cifra do CPF e a senha da demo. Nada disso vai para o repositório. |
| **GitHub Actions (CI)** | 7 jobs:<br>• backend: lint, testes e cobertura;<br>• frontend: lint, tipos, testes, build e audit;<br>• OWASP Dependency Check;<br>• imagens Docker com Trivy;<br>• ponta a ponta com Playwright e axe;<br>• gitleaks, que procura segredo no código;<br>• SonarCloud. |
| **Terraform** | Alvo AWS descrito, mas nunca aplicado (fase 9). |

### Testes (a pirâmide)
* **Unidade:** regras puras, como a validação de CPF e o cálculo de idade.
* **Integração com Testcontainers:** Postgres, Redis, RabbitMQ e S3 **reais** em contêiner, sem mock de infraestrutura. São 834 testes no backend, com 93% de cobertura; o mínimo do build é 70%.
* **Arquitetura:** `ModularidadeTest` (fronteiras do Modulith) e `ArquiteturaTest` (camadas, com ArchUnit).
* **Permissão e isolamento:** `PermissoesIT` (5 perfis × todos os endpoints) e `IsolamentoEntreClinicasIT`.
* **Frontend:** 126 testes no Vitest com Testing Library, com 83% de cobertura.
* **Ponta a ponta:** 18 fluxos no Playwright, com **axe** checando acessibilidade em cada tela.

### Segurança (OWASP Top 10 em uma frase cada)
O detalhe completo está em `docs/seguranca/owasp-top10.md`.

| Risco | Como o DermaCRM trata |
|---|---|
| A01 Controle de acesso | `@PreAuthorize` em todo endpoint, clínica vinda do token e a matriz de 618 testes. |
| A02 Falhas criptográficas | CPF cifrado com hash de busca, JWT RS256, HTTPS com HSTS e senhas com hash forte. |
| A03 Injeção | Consultas por JPA parametrizadas e validação na entrada. |
| A04 Design inseguro | Negar por padrão, prontuário imutável e revisão de segurança em cada fase. |
| A05 Configuração | Actuator fora da porta pública, CSP restritiva e segredos fora do repositório. |
| A06 Componentes vulneráveis | OWASP Dependency Check, `npm audit` e Trivy no CI. |
| A07 Autenticação | TOTP, bloqueio, limite por IP e refresh com detecção de reuso. |
| A08 Integridade | Webhook com token comparado em tempo constante e idempotência por id do evento. |
| A09 Logs | `log_acesso` em todo acesso clínico, logs sem dado clínico e CPF e telefone mascarados. |
| A10 SSRF | O servidor só chama destinos fixos e configurados (CEP, gateway). |

### Engenharia com IA (o harness)
O sistema foi construído com o Claude Code sob regras explícitas, e o processo está registrado em `docs/engenharia-ia/`:
* **Skills do projeto:** 5, uma por assunto:
  * domínio;
  * backend Spring;
  * frontend React;
  * segurança e LGPD;
  * QA e testes.
* **Agentes revisores:** `revisor-seguranca` e `revisor-arquitetura`. Cada fase passou por auditoria, e todo achado alto foi corrigido com teste.
* **Hooks e guardas:**
  * bloqueiam push na `main`;
  * bloqueiam a edição de migration já publicada;
  * bloqueiam a escrita no documento de arquitetura aprovado;
  * bloqueiam a leitura de `.env`.
* **Métricas e diário:** o que cada sensor pegou (teste, revisor, CI), retrabalho e decisões, registrados durante o trabalho.

### Onde está cada coisa (para responder rápido)
* **Decisões:** `docs/adr/` (001 a 013).
* **Stack com versões:** `docs/stack.md`.
* **Estrutura de pastas:** `docs/estrutura.md`.
* **Testes:** `docs/testes.md`.
* **Segurança:** `docs/seguranca/owasp-top10.md`.
* **API:** `docs/api/index.html` e o Swagger.
* **Roteiro completo da demo, por perfil:** `docs/apresentacao/demo.md`.
