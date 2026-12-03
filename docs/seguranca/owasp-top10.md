# Segurança: OWASP Top 10 (2021) e LGPD

Cada item lista os controles reais do DermaCRM, o arquivo que os implementa e o teste que os prova. Caminhos de código são relativos a `backend/src/main/java/br/com/dermacrm/` e de teste a `backend/src/test/java/br/com/dermacrm/`. Princípios: negar por padrão, o servidor decide, nunca confiar no cliente, segredo fora do repositório.

## A01 Controle de acesso quebrado

| Controle | Onde | Prova |
|---|---|---|
| RBAC com cinco perfis; `Permissoes` é o único lugar que define o que cada um pode, calculado no servidor a cada requisição | `compartilhado/seguranca/Permissoes.java` | `administracao/PermissoesIT.java`: cada endpoint contra cada perfil e sem token, inclusive os negados |
| Todo endpoint declara `@PreAuthorize` | todos os `controller/` | `compartilhado/seguranca/EndpointsProtegidosTest.java` falha o build se faltar |
| Qualquer rota não listada exige autenticação (`anyRequest().authenticated()`) e o Actuator é negado | `compartilhado/seguranca/SegurancaConfig.java` | `PermissoesIT` (sem token devolve 401) |
| Isolamento por clínica: `clinica_id` é o tenant do Hibernate e vem do token, nunca do cliente | `compartilhado/dominio/EntidadeDaClinica.java`, `compartilhado/seguranca/ResolvedorDeTenant.java` | `administracao/IsolamentoEntreClinicasIT.java` |
| O frontend só esconde botões; a decisão é da API | `frontend/src/app/RotaProtegida.tsx` | `RotaProtegida.test.tsx` e o `PermissoesIT` provam que esconder não substitui |
| Eventos carregam a clínica e o consumidor roda no tenant dela | `notificacoes/service/OuvintesDeEventos.java`, `compartilhado/seguranca/OperacaoDeSistema.java` | `notificacoes/NotificacoesIT.java` |

## A02 Falhas criptográficas

| Controle | Onde | Prova |
|---|---|---|
| CPF cifrado com AES-256-GCM e hash HMAC separado para busca; nunca em claro no banco | `compartilhado/seguranca/Cifrador.java`, `pacientes/domain/Paciente.java` | `compartilhado/seguranca/CifradorTest.java`, `pacientes/PacientesIT.java` |
| Token de acesso JWT RS256 de 15 minutos; chaves por variável de ambiente | `compartilhado/seguranca/ChavesJwt.java`, `EmissorDeToken.java` | `administracao/AutenticacaoIT.java` |
| Senhas com BCrypt; segredo TOTP cifrado | `administracao/service/AutenticacaoService.java`, `administracao/domain/Totp.java` | `administracao/TotpTest.java`, `UsuarioTest.java` |
| HTTPS automático e HSTS na hospedagem; cookie de refresh `Secure` quando há HTTPS | `infra/docker/Caddyfile`, `AutenticacaoController.java` | `AutenticacaoIT` (cookie `HttpOnly`, `SameSite=Strict`) |
| Dado em trânsito para o S3 e fotos só por URL assinada | `prontuario/adapter/ArmazenamentoS3.java` | `prontuario/ProntuarioIT.java` (sem assinatura o bucket responde 403) |

## A03 Injeção

| Controle | Onde | Prova |
|---|---|---|
| Spring Data JPA com parâmetros; sem concatenação de SQL | `*/repository/` | revisão de segurança por fase (abaixo) |
| Bean Validation em todo DTO de entrada, com tamanhos máximos | `*/controller/*Dtos.java` | `PermissoesIT` e os `*IT` de cada módulo mandam entradas inválidas |
| Validação de telefone, email, sexo tipado e IP do termo | `relacionamento`, `procedimentos/service/TermosService.java` | `relacionamento/RelacionamentoIT.java`, `procedimentos/RegistrosImutaveisIT.java` |
| React escapa a saída; CSP restritiva na hospedagem (`script-src 'self'`) | `frontend/`, `infra/docker/Caddyfile` | axe e e2e em `frontend/e2e` |
| PDF gerado só com texto vindo do banco, sem HTML livre | `prontuario/service/GeradorDePdf.java` | `prontuario/DocumentosIT.java` |

## A04 Design inseguro

| Controle | Onde | Prova |
|---|---|---|
| Módulo só usa a API pública de outro: o domínio clínico não vaza | `ModularidadeTest.java` | o próprio teste |
| Prontuário nunca é apagado: triggers no banco recusam `DELETE` e `TRUNCATE` e a alteração de evolução assinada | `db/migration/V6__prontuario.sql`, `V7__prontuario_sem_truncate.sql` (ADR 008) | `prontuario/ProntuarioIT.java` |
| Termo assinado e procedimentos são imutáveis no banco | `db/migration/V10__procedimentos_pacotes_termos.sql` | `procedimentos/RegistrosImutaveisIT.java` |
| Pagamento nunca vira "pago" pela tela, só pelo webhook; cobrança de orçamento tem o valor exato dele e só uma viva | `financeiro/service/WebhookDePagamentoService.java`, `CobrancasService.java` | `financeiro/FinanceiroIT.java` |
| Reservas concorrentes: controle de versão e transação única | `agenda/service/AgendaService.java` | `agenda/AgendaIT.java` (4 reservas simultâneas, uma vence) |
| Simulações de pagamento e de resposta do paciente só existem nos perfis `local` e `demo` | `financeiro/controller/SimulacaoDePagamentoController.java`, `notificacoes/controller/MensagemSimulacaoController.java` | `financeiro/SimulacaoDePagamentoTest.java`, `compartilhado/seguranca/GuardaDePerfisLocaisTest.java` |

## A05 Configuração insegura de segurança

| Controle | Onde | Prova |
|---|---|---|
| Perfis separados; a API em `prod` recusa subir sem segredo ou com a senha padrão da demo | `application*.yml`, `infra/docker/docker-compose.prod.yml` | o compose recusa variável vazia (`${VAR:?}`) |
| Só o Caddy publica portas na hospedagem; banco, Redis, RabbitMQ e S3 ficam na rede interna | `infra/docker/docker-compose.prod.yml` | `docs/runbooks/hospedar.md` |
| Cabeçalhos CSP, HSTS, `X-Frame-Options: DENY`, `nosniff` e `Referrer-Policy` | `infra/docker/Caddyfile` | `curl -i` do runbook de hospedagem |
| Métricas fora da API pública: o Actuator é negado na porta de tráfego e sai pela porta de gestão 9090 | `SegurancaConfig.java` | `AutenticacaoIT.metricasDoActuatorNaoFicamExpostasNaApi` |
| Segredos só por variável; `.env*` fora do git e bloqueados para o agente | `.gitignore`, `.claude/hooks/proteger.py` | gitleaks no CI |
| TOTP desligável só no perfil `demo` e com aviso no log (ADR 011) | `compartilhado/seguranca/PropriedadesDeSeguranca.java` | `administracao/AutenticacaoIT.java` mantém o TOTP ligado nos demais perfis |

## A06 Componentes vulneráveis e desatualizados

| Controle | Onde | Prova |
|---|---|---|
| OWASP Dependency Check falha o CI com CVSS 7 ou maior | `.github/workflows/ci.yml` (job `dependencias-java`) | job do CI |
| `npm audit` falha o CI com vulnerabilidade alta | job `frontend` | job do CI; pegou a CVE em `js-yaml` e em `cross-spawn`, tratadas com `overrides` |
| Trivy nas imagens | CI de imagens | reprova com vulnerabilidade alta corrigível |
| Versões fixas em imagens e bibliotecas | `docker-compose.yml`, `pom.xml`, `package-lock.json` | `docs/stack.md` |

## A07 Falhas de identificação e autenticação

| Controle | Onde | Prova |
|---|---|---|
| Segundo fator TOTP para médicos e administradores | `compartilhado/seguranca/Perfil.java` | `AutenticacaoIT.medicoPrecisaDoSegundoFatorAntesDeReceberToken` |
| Bloqueio após 5 falhas, sem revelar que o email existe; aviso por email ao dono | `AutenticacaoService.java` | `AutenticacaoIT.cincoFalhasBloqueiamAContaSemRevelarQueOEmailExiste` |
| Mesma resposta para senha errada e email inexistente | `AutenticacaoService.java` | `AutenticacaoIT.senhaErradaEEmailInexistenteTemAMesmaResposta` |
| Refresh de 7 dias com rotação; reuso derruba a família; dois refresh simultâneos geram uma sessão só | `AutenticacaoService.java` | `AutenticacaoIT.refreshGiraEReusoDerrubaAFamilia`, `doisRefreshSimultaneosComOMesmoCookieGeramUmaSessaoSo` |
| Logout revoga o token de acesso e o refresh; usuário rebaixado perde o token na hora | `compartilhado/seguranca/RevogacaoDeTokens.java` | `AutenticacaoIT.logoutRevogaTokenDeAcessoERefresh`, `usuarioRebaixadoPerdeOTokenNaHora` |
| Limite de requisições por IP no login; atrás de túnel o IP real vem do cabeçalho confiável | `compartilhado/seguranca/LimiteDeRequisicoes.java` | `AutenticacaoIT`; teto configurável nos e2e |
| Recuperação de senha por link de uso único | `AutenticacaoService.java` | `AutenticacaoIT.recuperacaoDeSenhaPorEmailComLinkDeUsoUnico` |
| Senha da demo hospedada gerada, nunca a do README | `infra/docker/gerar-segredos.sh` | a API em `prod` recusa a senha padrão |

## A08 Falhas de integridade de software e dados

| Controle | Onde | Prova |
|---|---|---|
| Webhook de pagamento autenticado por token comparado em tempo constante; sem token configurado fora da demo, fica fechado | `financeiro/service/WebhookDePagamentoService.java` | `FinanceiroIT.webhookSemTokenOuComTokenErradoDevolve401ENaoPagaNada` |
| Webhook idempotente pelo id do evento | mesma classe | `FinanceiroIT.eventoRepetidoDevolve200SemEfeitoEPublicaUmaVez` |
| Eventos pelo Outbox: nenhum se perde com queda; consumidores idempotentes | `compartilhado/` e `notificacoes/service/NotificacoesService.java` | `NotificacoesIT`, `agenda/LembretesIT.java` |
| Migrations Flyway nunca editadas depois de ir à `main` | `.claude/hooks/proteger.py` | o hook bloqueia a edição |
| Contrato OpenAPI conferido no CI | job `backend` | falha se `docs/api/openapi.json` ficar desatualizado |
| Imagens e dependências com versão fixa e `package-lock.json` | `frontend/package-lock.json` | `npm ci` no CI |

## A09 Falhas de registro e monitoramento

| Controle | Onde | Prova |
|---|---|---|
| `log_acesso` imutável: todo acesso a dado clínico grava quem, o quê, qual paciente e quando; o banco não deixa alterar nem apagar | `compartilhado/auditoria/`, `db/migration/V3__log_acesso_imutavel.sql` | `compartilhado/auditoria/AuditoriaIT.java` |
| Revisões das entidades administrativas (quem alterou o quê) | `compartilhado/auditoria/Revisao.java` | `AuditoriaIT.alteracaoDeUsuarioGeraRevisaoComQuemAlterou` |
| Trilha de auditoria visível ao administrador | `frontend/src/features/admin/PaginaAuditoria.tsx` | `PaginasAdmin.test.tsx` |
| Logs sem dado clínico; CPF, telefone e email mascarados; identificador de correlação por requisição | `compartilhado/log/Mascara.java`, `compartilhado/web/FiltroCorrelacao.java` | `compartilhado/log/MascaraTest.java` |
| Métricas e alertas | `infra/observabilidade/` | `make observabilidade` |
| Aviso por email ao dono quando a conta é bloqueada | `AutenticacaoService.java` | `AutenticacaoIT` |

## A10 Falsificação de requisição do lado do servidor (SSRF)

| Controle | Onde | Prova |
|---|---|---|
| A API só chama destinos fixos por configuração (ViaCEP, gateway, SMTP, S3); nenhuma URL vem do cliente | `pacientes/adapter/ViaCep.java`, `financeiro/adapter/` | revisão de segurança por fase |
| O CEP é validado como oito dígitos antes de montar a chamada | `pacientes/` | `pacientes/PacientesIT.java` (usa o `CepFalso`) |
| Integrações atrás de interface, com timeout curto | `pacientes/adapter/ConsultaCep.java`, `notificacoes/adapter/CanalWhatsApp.java` | testes com adaptadores falsos |
| O bucket de fotos não é alcançável de fora, exceto por URL assinada | `docker-compose.prod.yml`, `Caddyfile` | `ProntuarioIT` |

## LGPD

Dado de saúde é dado pessoal sensível (art. 11). O projeto trata assim:

| Requisito | Como | Prova |
|---|---|---|
| Base legal e consentimento registrados | Consentimentos (LGPD) no cadastro do paciente; termos com nome, aceite, data e IP do servidor | `pacientes/PacientesIT.java`, `procedimentos/RegistrosImutaveisIT.java` |
| Rastreabilidade do acesso (art. 37) | `log_acesso` em toda leitura e escrita clínica, imutável | `AuditoriaIT` |
| Minimização e acesso por necessidade | A enfermagem tem leitura limitada: não vê anamnese, evoluções nem observações (ADR 008); recepção e financeiro não leem prontuário | `PermissoesIT`, `ProntuarioIT` |
| CPF protegido | Cifrado com hash de busca; mascarado em tela e em log | `CifradorTest`, `MascaraTest` |
| Prontuário nunca é apagado | Triggers no banco; invalidar uma evolução é lógico, com motivo | `ProntuarioIT` |
| Fotos sem localização | A API recodifica a imagem e descarta EXIF e GPS antes de gravar (ADR 008) | `ProcessadorDeImagemTest`, `ProntuarioIT` |
| Fotos privadas | Bucket privado, URL assinada de 5 minutos | `ProntuarioIT` |
| Dado de teste | Nenhum dado real fora do seed fictício | regra do `CLAUDE.md` |
| Direitos do titular (acesso e exportação dos dados) | Implementado no módulo `lgpd` (fase 8): exportação, pedidos do titular, relatório do DPO | |

## Auditorias de segurança feitas por fase

Cada fase passou pelo agente `revisor-seguranca` (fase 1) ou pelo `auditor-seguranca` (fases 2 a 9). Achados em aberto no fim: nenhum crítico, nenhum alto.

| Fase | Resultado | Achados corrigidos com teste |
|---|---|---|
| 1 Acesso | 14 achados, 2 altos e 6 médios | Bearer vencido impedia o refresh; corrida no refresh; contador de falhas desfeito pela transação; entre outros (10 corrigidos, `docs/engenharia-ia/metricas.md`) |
| 2 Agenda, lembretes, lista de espera (PR #6) | Sem crítico nem alto; 2 médios e 3 baixos | Prontuário inteiro na linha do tempo; telefone e observação visíveis para quem só lê |
| 3 Documentos do prontuário (PR #8) | Sem crítico nem alto; 2 médios e 3 baixos | Título do laudo na URL; isolamento nos endpoints por id |
| 4 Procedimentos, pacotes e termos (PR #9) | Sem crítico nem alto; 3 médios e 2 baixos | IP do termo validado; imutabilidade no banco; recepção lendo termos (nova permissão `TERMO_LER`) |
| 5 Relacionamento e notificações (PR #11) | Achados corrigidos em `fix(crm)` | Simulação só em perfis de demonstração e com `LEAD_EDITAR` e `AGENDA_EDITAR`; conversão de lead exige `PACIENTE_EDITAR`; NPS, aniversariantes e mensagens exigem `PACIENTE_LER`; validação de telefone e email |
| 6 Financeiro (PR #11) | 1 alto, corrigido | Cobrança de orçamento exige o total; estorno desfaz o pacote pago; token de demonstração aleatório (`FinanceiroIT`) |
| 7 Painel (PR #11) | Sem alto | Indicadores conferidos contra SQL (`PainelIT`) |
| Hospedagem (PR #10) | Nenhum crítico; 1 alto e 1 médio, corrigidos; baixos de HSTS e CSP corrigidos | Senha da demo pública com TOTP desligado (agora gerada por instalação); IP real atrás do túnel; CSP mais estreita |
