# ADR 001: Monolito modular com Spring Boot

* Status: aceito (documento de arquitetura v1, seção 10)
* Fonte: `docs/arquitetura/documento-arquitetura-v1.md`, ADR-001

**Contexto:** dois desenvolvedores, prazo de um semestre, domínio coeso com transações que cruzam módulos (agendar procedimento consome sessão de pacote e gera lançamento financeiro), custo baixo.

**Decisão:** uma aplicação Spring Boot dividida em módulos por domínio (pacientes, agenda, prontuario, procedimentos, relacionamento, financeiro, administracao, notificacoes), fronteiras verificadas pelo Spring Modulith, comunicação por interfaces de serviço e eventos. Frontend separado.

**Consequências:** deploy, depuração e testes simples, ACID sem complexidade distribuída. Escala como bloco único e corre risco de acoplamento, mitigado pelo `ModularidadeTest` em todo build. Eventos permitem extrair notificações no futuro.

**Na implementação:** além dos oito módulos existe `compartilhado` (infraestrutura transversal sem regra de negócio), que expõe só subpacotes com `@NamedInterface`.
