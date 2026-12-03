# Manual: recepção

Menu: Início, Agenda, Pacientes, Procedimentos, Financeiro, Leads, Mensagens, Relacionamento. Não vê prontuário.

## Cadastrar um paciente

1. Menu **Pacientes**, botão **Novo paciente**.
2. Preencha as seções **Identificação** (nome completo, nome social, data de nascimento, sexo, CPF opcional), **Contato e endereço** (telefone com WhatsApp, email, CEP: ao sair do campo o endereço é preenchido), **Dados dermatológicos e convênio** (fototipo de Fitzpatrick, alergias, convênio e carteirinha) e **Consentimentos (LGPD)**.
3. Salve. O CPF fica cifrado e só aparece mascarado.
4. Para corrigir, abra o paciente na lista (campo de busca por nome) e edite.

![Lista de pacientes](capturas/pacientes-lista.png)
![Novo paciente](capturas/paciente-novo.png)

## Agendar

1. Menu **Agenda**. A semana aparece em calendário; o ponto de cor mostra o status (legenda no alto).
2. **Novo agendamento** (ou clique num horário vazio). Escolha o paciente, o tipo (consulta, retorno ou procedimento), o profissional, a sala e, se for o caso, o equipamento e o horário.
3. Para **agendar por pacote**, escolha o pacote do paciente: a sessão sai do saldo no mesmo ato. Sem saldo ou com pacote vencido o sistema recusa.
4. **Agendar**. Se o profissional, a sala ou o equipamento já estiverem ocupados, o sistema avisa e não grava.
5. O paciente recebe a confirmação por WhatsApp e email, e os lembretes 24 horas e 2 horas antes (na demo, as mensagens aparecem em Mensagens e no Mailpit).

![Agenda da semana](capturas/agenda-semana.png)

Abrir um agendamento permite **Confirmar presença**, **Marcar falta**, **Remarcar ou editar** e **Cancelar agendamento** (pede **Confirmar cancelamento**). Cancelar um horário mostra **Quem pode ocupar este horário**: pacientes da **Lista de espera** compatíveis.

## Lista de espera

Na Agenda, botão **Lista de espera**: inclua o paciente com o procedimento e o período preferido. Ao agendá-lo, ele sai da lista sozinho.

![Lista de espera](capturas/lista-de-espera.png)

## Vender pacote e acompanhar o paciente

Abra o paciente. As abas mostram:

* **Linha do tempo**: atendimentos, faltas e cancelamentos.
* **Pacotes**: **Vender pacote** (procedimento, quantidade de sessões, validade) e o saldo.
* **Termos**: termos de consentimento já assinados; **Colher assinatura** pede o nome digitado e o aceite.
* **Financeiro**: orçamentos e cobranças do paciente.

![Pacotes do paciente](capturas/paciente-pacotes.png)
![Linha do tempo do paciente](capturas/paciente-linha-do-tempo.png)
![Termos do paciente](capturas/paciente-termos.png)

## Orçamentos e cobranças

Menu **Financeiro**. Em **Orçamentos**, **Novo orçamento** (itens, desconto), enviar ao paciente e **Aprovar orçamento**: a aprovação gera os pacotes. Em **Cobranças**, **Gerar cobrança** a partir do orçamento (Pix, boleto ou cartão). A recepção cria e consulta; o pagamento só muda quando o gateway avisa. Em **Relatórios**, o perfil só vê o que a permissão dele permite.

## Leads

Menu **Leads**: funil com as etapas Novo, Avaliação agendada, Orçamento enviado, Convertido e Perdido. **Novo lead** registra nome, contato e interesse; **Mover para...** muda a etapa (perdido pede o motivo). Ao converter, o lead vira paciente. Use **Mostrar etapa** para filtrar.

![Leads por etapa](capturas/leads.png)

## Mensagens e relacionamento

* **Mensagens**: o que o sistema enviou (confirmação, lembrete, cancelamento, aviso de lead), com canal, situação (enviada ou falha) e telefone mascarado. Filtre por **Situação**. Na demo, é possível simular a resposta do paciente (confirmou ou cancelou).
* **Relacionamento**: **Aniversariantes** do mês e **Respostas do NPS** (nota de 0 a 10 e comentário). **Buscar paciente** registra uma nova resposta.

![Mensagens](capturas/mensagens.png)
![Relacionamento](capturas/relacionamento.png)
![Campanhas de retorno](capturas/campanhas.png)

## Painel

No **Início**, a recepção vê agenda do dia, faltas e conversão de leads.

![Painel da recepção](capturas/painel-recepcao.png)
