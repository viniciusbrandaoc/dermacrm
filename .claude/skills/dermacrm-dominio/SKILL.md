---
name: dermacrm-dominio
description: Domínio do DermaCRM (entidades, status do agendamento, regras de pacote e sessão, campanhas de retorno, perfis, glossário). Use ao modelar entidade, nomear classe ou tabela, escrever regra de negócio ou teste de regra em qualquer módulo.
---

# Domínio do DermaCRM

Fonte: `docs/arquitetura/documento-arquitetura-v1.md` (seções 1.2, 2.2, 4.3, 5 e 11). Em conflito, vale o documento; divergência vira ADR.

## Nomes (português no código, como no documento)
| Módulo | Entidades |
|---|---|
| administracao | `Clinica`, `Unidade`, `Sala`, `Equipamento`, `Usuario`, `Perfil`, `Profissional` (CRM, RQE, especialidade), `ParametroClinica` |
| pacientes | `Paciente` (dados, contato, fototipo, alergias, convênio), `ConsentimentoLgpd` |
| agenda | `Agendamento`, `ListaEspera` |
| prontuario | `Atendimento`, `Evolucao`, `Anamnese` (JSONB), `Lesao`, `FotoClinica`, `Anexo`, `LogAcesso` |
| procedimentos | `Procedimento`, `Pacote`, `SessaoPacote`, `AplicacaoProduto`, `TermoConsentimento` |
| relacionamento | `Lead`, `Campanha`, `RespostaNps` |
| financeiro | `Orcamento`, `Pagamento`, `Repasse` |
| notificacoes | `MensagemEnviada` |

Tabelas em snake_case singular (`agendamento`, `sessao_pacote`). Toda tabela de negócio tem `clinica_id`.

## Perfis (seção 6.1)
`ADMINISTRADOR`, `DERMATOLOGISTA`, `ENFERMAGEM`, `RECEPCAO`, `FINANCEIRO`.
* Administrador: usuários, perfis, unidades, configurações, relatórios gerenciais. Não vê conteúdo clínico, salvo se também for profissional de saúde.
* Dermatologista: prontuário completo, fotos, prescrições, procedimentos, agenda própria.
* Enfermagem: registra procedimento, produto aplicado e fotos; leitura limitada do prontuário.
* Recepção: pacientes, agenda, leads, confirmações. Nunca prontuário.
* Financeiro: orçamentos, pagamentos, repasses. Nunca prontuário.
* TOTP obrigatório para dermatologista e administrador.

## Agendamento
* Tipo: `CONSULTA`, `RETORNO`, `PROCEDIMENTO`.
* Status: `AGENDADO` → `CONFIRMADO` → `EM_ATENDIMENTO` → `REALIZADO`; saídas `FALTOU` e `CANCELADO`.
* Transições válidas: AGENDADO→CONFIRMADO|CANCELADO|FALTOU|EM_ATENDIMENTO; CONFIRMADO→EM_ATENDIMENTO|CANCELADO|FALTOU; EM_ATENDIMENTO→REALIZADO. Qualquer outra devolve 422.
* Sem conflito: o mesmo profissional, sala ou equipamento não tem dois agendamentos ativos (não cancelados) sobrepostos. Conflito devolve 409.
* Concorrência: versão otimista e restrição no banco; duas reservas simultâneas resultam em uma.
* Eventos: `AgendamentoCriado`, `AgendamentoRemarcado`, `AgendamentoCancelado`; `LembreteDevido` 24 h e 2 h antes.

## Pacote e sessão
* Pacote vendido para um paciente: procedimento, quantidade de sessões, saldo, validade, status (`AGUARDANDO_PAGAMENTO`, `ATIVO`, `ENCERRADO`, `CANCELADO`).
* Agendar procedimento a partir de pacote reserva uma sessão na mesma transação do agendamento. Saldo zero devolve 422 (`saldo-zerado`).
* `ProcedimentoRealizado` baixa a sessão (uma vez só, idempotente), envia cuidados e agenda campanha de retorno.
* `PagamentoConfirmado` (só por webhook validado) libera o pacote.

## Campanhas de retorno
Regra por procedimento: intervalo após a realização (toxina botulínica 4 meses, revisão de pintas 12 meses). Também aniversariantes e NPS após atendimento.

## Funil de leads
`NOVO_CONTATO` → `AVALIACAO_AGENDADA` → `ORCAMENTO_ENVIADO` → `CONVERTIDO` ou `PERDIDO`. Lead não convertido é anonimizado após 2 anos.

## Glossário curto
Fototipo de Fitzpatrick (I a VI), dermatoscopia, CID 10, RQE, PEP, NPS, Outbox, DLQ. Ver seção 11 do documento.
