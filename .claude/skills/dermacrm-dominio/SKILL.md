---
name: dermacrm-dominio
description: Domínio do DermaCRM (entidades, status do agendamento, pacote e sessão, orçamento e cobrança, leads, notificações, perfis, glossário). Use ao modelar entidade, nomear classe ou tabela, escrever regra de negócio ou teste de regra em qualquer módulo.
---

# Domínio do DermaCRM

Fonte: `docs/arquitetura/documento-arquitetura-v1.md` (seções 1.2, 2.2, 4.3, 5 e 11) e o código em `backend/src/main/java/br/com/dermacrm/`. Em conflito com o documento, vale o documento; divergência vira ADR em `docs/adr/`.

## Nomes (português no código, como no documento)
| Módulo | Entidades e classes de domínio |
|---|---|
| administracao | `Clinica`, `Unidade`, `Sala`, `Equipamento`, `Usuario` (com `DadosProfissionais`: CRM, RQE, especialidade), `ParametroClinica`, `RefreshToken`, `TokenSenha`, `Totp` |
| pacientes | `Paciente` (CPF cifrado com hash, fototipo, alergias, convênio, consentimentos LGPD), `Cpf`, `Fototipo`, `Sexo` |
| agenda | `Agendamento`, `ListaEspera`; enums `StatusAgendamento`, `TipoAgendamento`, `StatusListaEspera`, `PeriodoPreferido` |
| prontuario | `Anamnese` (JSONB), `Evolucao`, `Lesao`, `FotoClinica`, `Receita` e `ItemDeReceita`, `Atestado`, `Laudo` |
| procedimentos | `Procedimento`, `Produto`, `Pacote`, `SessaoPacote`, `AplicacaoProduto`, `ModeloTermo`, `TermoConsentimento` |
| relacionamento | `Lead`, `NpsResposta`; enums `StatusLead`, `OrigemLead` |
| financeiro | `Orcamento`, `ItemOrcamento`, `Cobranca`, `RepasseProfissional` (não existe `Pagamento`) |
| notificacoes | `MensagemEnviada` (canal, tipo, status, resposta) |
| painel | sem entidade: só consultas agregadas |
| compartilhado | `LogAcesso` (auditoria), `Revisao` |

Tabelas em snake_case singular. Toda tabela de negócio tem `clinica_id` (herdada de `EntidadeDaClinica`).

## Perfis e permissões
`ADMINISTRADOR`, `DERMATOLOGISTA`, `ENFERMAGEM`, `RECEPCAO`, `FINANCEIRO`. A matriz inteira está em `compartilhado/seguranca/Permissoes.java`; nunca duplicar a regra em outro lugar.
* Administrador: estrutura, usuários, parâmetros, auditoria e painel completo. Não lê paciente nem agenda, salvo se também for profissional.
* Dermatologista: prontuário completo, fotos, documentos, procedimentos, agenda, termos, leads.
* Enfermagem: registra procedimento e foto; prontuário em leitura limitada (`PRONTUARIO_LER_LIMITADO`).
* Recepção: pacientes, agenda, leads, orçamentos e cobranças, venda de pacote. Nunca prontuário.
* Financeiro: orçamentos, cobranças, relatórios e repasses. Nunca prontuário.
* TOTP obrigatório para dermatologista e administrador; só o perfil `demo` pode desligar (`dermacrm.seguranca.totp-obrigatorio`, ADR 011).

## Agendamento
* Tipo: `CONSULTA`, `RETORNO`, `PROCEDIMENTO`.
* Status: `AGENDADO`, `CONFIRMADO`, `EM_ATENDIMENTO`, `REALIZADO`, `FALTOU`, `CANCELADO`. Transição inválida devolve 422.
* Sem conflito: o mesmo profissional, sala ou equipamento não tem dois agendamentos ativos sobrepostos. Conflito devolve 409; duas reservas simultâneas resultam em uma só (`AgendaIT`).
* Lista de espera: `ATIVA`, `ATENDIDA`, `REMOVIDA`. Cancelar um horário oferece candidatos compatíveis; agendar dá baixa.
* Eventos (pacote raiz de `agenda`): `AgendamentoCriado`, `AgendamentoRemarcado`, `AgendamentoCancelado`, `LembreteDevido` (24 h e 2 h antes, um por agendamento e antecedência).

## Pacote e sessão
* `Pacote` vendido a um paciente: procedimento, quantidade de sessões, saldo, validade. Status: `ATIVO`, `ESGOTADO`, `VENCIDO`, `CANCELADO`. Sessão: `RESERVADA`, `CONSUMIDA`, `DEVOLVIDA`.
* Agendar a partir de pacote reserva a sessão na mesma transação (`ProcedimentosApi.reservarSessao`). Saldo zero ou pacote vencido devolve 422 e nada é gravado.
* Cancelar ou faltar devolve a sessão.
* `PagamentoConfirmado` (só pelo webhook) marca os pacotes do orçamento como pagos; o estorno desfaz.
* `ProcedimentoRealizado` e `TermoAssinado` são publicados; os consumidores existem: campanha de retorno (`relacionamento`, `RetornosService`) e PDF do termo e do orçamento (`compartilhado/pdf/DocumentoPdf`). Orientações pós procedimento ainda não.

## Orçamento e cobrança
* `Orcamento`: `RASCUNHO`, `ENVIADO`, `APROVADO`, `RECUSADO`. Aprovar gera os pacotes. Excluir rascunho é lógico.
* `Cobranca`: `PENDENTE`, `PAGO`, `CANCELADO`, `ESTORNADO`; forma `PIX`, `BOLETO` ou `CARTAO`. Cobrança de orçamento tem o valor exato dele e só uma viva por orçamento.
* Gateway atrás de `GatewayDePagamento` (`GatewayFalso` por padrão, `GatewayAsaas` esqueleto). Só o webhook (`POST /api/v1/webhooks/pagamentos`, token no cabeçalho, idempotente pelo id do evento) muda a cobrança para paga ou estornada. Perfis `local` e `demo` têm simulação.

## Relacionamento e notificações
* Funil de leads: `NOVO` → `AVALIACAO_AGENDADA` → `ORCAMENTO_ENVIADO` → `CONVERTIDO` ou `PERDIDO` (com motivo). Converter exige `LEAD_EDITAR` e `PACIENTE_EDITAR`. `LeadCriado` avisa a recepção.
* NPS (`NpsResposta`) e aniversariantes do mês exigem também `PACIENTE_LER`.
* Notificações: consumidores idempotentes de `AgendamentoCriado`, `LembreteDevido`, `AgendamentoCancelado` e `LeadCriado`. Canais `WHATSAPP` (falso por padrão) e `EMAIL`; até 3 tentativas; status `ENVIADA` ou `FALHA`.
* Campanhas de retorno (intervalo por procedimento) estão implementadas no módulo `relacionamento`: regras por procedimento em `/api/v1/campanhas/regras`, retornos programados em `/api/v1/campanhas/retornos` e envio pela tarefa agendada `RetornosAgendados` (mensagem do tipo RETORNO). Permissão `CAMPANHA_EDITAR`. Migration V14.

## Painel
`painel` só lê (`AdministracaoApi`, `AgendaApi`, `RelacionamentoApi`, `FinanceiroApi`). Indicadores por período e unidade, com permissão por indicador (`PAINEL_AGENDA`, `PAINEL_FALTAS`, `PAINEL_RETENCAO`, `PAINEL_CONVERSAO`, `PAINEL_RECEITA`). Ocupação = realizados sobre agendados.

## Glossário curto
Fototipo de Fitzpatrick (I a VI), dermatoscopia, CID 10, RQE, PEP, NPS, Outbox, DLQ. Ver seção 11 do documento.
