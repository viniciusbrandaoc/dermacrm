# ADR 007: Autenticação, isolamento por clínica e auditoria na fase 1

* Status: aceito
* Data: 2026-11-26
* Relaciona: seções 6.1, 6.2 e 6.4 do documento (detalha, não diverge)

## Contexto
O documento fixa o quê (JWT RS256 de 15 min, refresh de 7 dias em cookie HttpOnly com rotação, revogação no Redis, BCrypt, TOTP para médicos e administradores, bloqueio após 5 tentativas, filtro por clínica em toda consulta, Envers e log de acesso) mas não o como. Estas escolhas valem para todos os módulos seguintes.

## Decisões

1. **Filtro por clínica pelo multitenancy do Hibernate (`@TenantId`).** Toda entidade da clínica estende `EntidadeDaClinica`, cujo `clinica_id` é o tenant. O Hibernate filtra consultas e buscas por id e preenche o valor ao gravar; não depende de o desenvolvedor lembrar de um `where`. O tenant vem do token. Sem usuário e sem contexto explícito, o tenant é `NINGUEM` e não enxerga linha nenhuma (negar por padrão). Operações de sistema (login, email único entre clínicas, seed) pedem acesso amplo de forma explícita por `OperacaoDeSistema`. Recurso de outra clínica devolve 404, sem revelar que existe.
   * Alternativas: `@Filter` do Hibernate (não vale para busca por id) e `where clinica_id = ?` em cada repositório (fácil de esquecer).
   * Cuidado: SQL nativo não é filtrado. Regra: não usar SQL nativo em tabela de clínica sem `clinica_id` explícito.

2. **Refresh token opaco no PostgreSQL, só o hash.** 256 bits aleatórios no cookie `dermacrm_refresh` (HttpOnly, Secure, SameSite=Strict, Path=/api/v1/auth); o banco guarda o SHA-256. Cada uso gera outro da mesma família. Reapresentar um refresh já trocado revoga a família inteira (detecção de roubo). O Redis guarda o `jti` dos tokens de acesso revogados no logout, até expirarem, como manda o documento.
   * Por que não no Redis: a detecção de reuso precisa do histórico da família, e o PostgreSQL já tem backup e PITR.

3. **Login em duas etapas com desafio no Redis.** Senha certa de quem exige TOTP devolve um desafio de 5 minutos (hash no Redis), nunca um token. Primeiro login sem TOTP devolve o QR code para configurar. Cada passo de 30 s do TOTP vale uma vez só. Falhas de senha e de código somam para o bloqueio de 15 minutos na quinta. Resposta de credencial errada é a mesma exista ou não o email, com o mesmo custo de BCrypt.

4. **TOTP implementado no projeto (RFC 6238), sem biblioteca.** A biblioteca mais usada (`dev.samstevens.totp`) está parada desde 2020 e traz dependências que não usamos. São 100 linhas testadas com os vetores oficiais da RFC. O segredo do TOTP fica cifrado com AES-256-GCM (`Cifrador`), a mesma cifra que vai proteger o CPF na fase 2.

5. **Permissões granulares calculadas no servidor.** O token carrega só os perfis; as permissões (`Permissao`) saem de `Permissoes` a cada requisição. Mudar a matriz vale na hora, sem reemitir token. Todo endpoint tem `@PreAuthorize("hasAuthority('X')")`; `EndpointsProtegidosTest` falha o build se faltar, e `PermissoesIT` obriga cada endpoint novo a entrar na matriz perfil por endpoint.

6. **Convite em vez de senha inicial.** O administrador cria o usuário sem senha; o sistema envia um link de uso único (7 dias) e o próprio usuário define a senha. O administrador nunca conhece senha alheia.

7. **Limite de requisições com Bucket4j e Redis dentro da cadeia de segurança.** 10 por minuto por IP em login e TOTP, 5 a cada 15 minutos em recuperação de senha, 300 por minuto por usuário no resto da API.

8. **Auditoria.** Envers em `Clinica` e `Usuario` (sem senha nem segredo de TOTP), com a revisão guardando quem alterou. `log_acesso` imutável e `RegistroDeAcesso` (transação própria) prontos para o prontuário; a trilha é exposta só com metadados para quem tem `AUDITORIA_LER`.

## Consequências
* Isolamento entre clínicas coberto por teste (`IsolamentoEntreClinicasIT`) e por construção.
* Chaves do JWT e da cifra são obrigatórias fora dos perfis `local`, `demo` e `test`: a aplicação não sobe sem elas. Nos três perfis as chaves de teste ficam no repositório e servem só para dados fictícios.
* Cache de salas e profissionais (seção 7.2) fica para a fase 2, sobre DTOs da API pública do módulo, porque entidade JPA não deve ir para o Redis.
