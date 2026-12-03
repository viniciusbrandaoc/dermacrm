# Runbook: resposta a incidente

Segue o roteiro do documento de arquitetura (seção 8.2): identificar e classificar, conter, comunicar, recuperar, validar e registrar a análise. Dado de saúde é sensível (LGPD art. 11): vazamento ou acesso indevido é incidente de segurança com prazo de comunicação.

## 1. Classificar

| Gravidade | Exemplos | Quem decide |
|---|---|---|
| Crítica | Vazamento ou suspeita de acesso indevido a prontuário e fotos; segredo (chave JWT, de cifra, banco) exposto; clínica vendo dado de outra | João Pedro e Vinicius, na hora |
| Alta | Sistema fora do ar; conta de administrador comprometida; webhook de pagamento aceitando evento falso | Quem estiver de plantão, avisando os dois |
| Média | Falha de envio de mensagens, fila acumulando, lentidão | Quem estiver de plantão |
| Baixa | Erro isolado de uma tela | Abre issue |

## 2. Conter

| Situação | Ação |
|---|---|
| Conta suspeita | Desative o usuário em Administração, Usuários. O token de acesso dura até 15 minutos; para derrubar já, o refresh é revogado ao desativar e o logout põe o token na lista de revogados |
| Segredo exposto | Rotacione na hora (`rotacao-de-segredos.md`). Trate como vazado tudo que ele protegia |
| Webhook suspeito | Troque o token do webhook (`WEBHOOK_PAGAMENTOS_TOKEN`) e reinicie a API; sem token configurado fora da demo o webhook fica fechado (401) |
| Ataque no login | O limite por IP já responde 429; bloqueie o IP no firewall da VM |
| Servidor comprometido | Derrube a hospedagem (`make prod-down`), preserve os volumes e os logs, restaure em outra máquina a partir do backup |
| Dado de uma clínica visível a outra | Tire a API do ar. É falha do filtro por clínica; a correção entra com teste em `IsolamentoEntreClinicasIT` |

## 3. Investigar

1. Logs da API: `make logs` (local) ou `make prod-logs`. Cada requisição tem identificador de correlação (`correlacaoId`), que também aparece no erro mostrado ao usuário. Os logs não têm dado clínico; CPF e telefone saem mascarados.
2. Trilha de auditoria: tela Administração, Auditoria (permissão `AUDITORIA_LER`), ou a tabela `log_acesso` no banco. Mostra quem leu ou alterou cada prontuário, foto e documento, e quando. O banco não deixa alterar nem apagar essa tabela.
3. Mensagens enviadas: tabela `mensagem_enviada` (status `ENVIADA` ou `FALHA`).
4. Eventos pendentes: tabela `event_publication`. Linha sem data de conclusão é evento que não saiu.
5. Métricas: Grafana (`make observabilidade`) e os alarmes de `infra/observabilidade/alertas.yml`.

## 4. Recuperar

* Serviço caiu: `docker compose ... ps`, depois `docker compose ... up -d <serviço>`. Com `restart: unless-stopped` o Docker já tenta sozinho.
* Dado corrompido ou apagado: restaure o banco e o bucket do mesmo momento (`backup-e-restauracao.md`).
* Fila de eventos parada: reiniciar a API reenvia as publicações incompletas do Outbox; os consumidores são idempotentes, então não duplicam mensagem.
* Mensagens com `FALHA`: confira o canal (WhatsApp falso por padrão; email vai ao Mailpit) e reenvie pela tela de Mensagens.

## 5. Comunicar

Para incidente crítico com dado de paciente real: avisar a clínica responsável (controladora dos dados), e ela avisa a ANPD e os titulares conforme a LGPD, com prazo razoável (a ANPD indica três dias úteis). Na demo, que só tem seed fictício, não há titular a comunicar, mas registre o incidente igual.

## 6. Registrar

Escreva a análise em `docs/engenharia-ia/diario.md` (ou issue): linha do tempo, causa, o que funcionou, o que faltou e a ação para não repetir. Erro que escapou dos testes vira teste, regra ou hook, não só correção. Se for achado de segurança, acrescente a linha em `docs/seguranca/owasp-top10.md`, na tabela de auditorias.
