# Roteiro da demonstração ao vivo

Uma pessoa de fora sobe o sistema e segue este roteiro só com o `README.md` e este arquivo. Tudo usa dados fictícios do seed (40 pacientes, dois pacotes vendidos, leads, mensagens, regras de retorno). Duração: cerca de 15 minutos no roteiro completo, 8 minutos no roteiro curto (marcado com **[curto]**).

## Antes de apresentar (5 minutos)

1. `make up` (ou `API_PORTA=8081 make up` se a 8080 estiver ocupada) e esperar terminar. A primeira subida baixa as imagens e leva alguns minutos.
2. Conferir que o sistema está de pé: `curl -s http://localhost:5173/api/v1/sistema/info` deve devolver `"demonstracao":true`. Sem esse campo os botões "Simular" não aparecem.
3. Abrir http://localhost:5173 e, numa segunda aba, o Mailpit em http://localhost:8025 (os emails de lembrete e confirmação chegam lá).
4. Cadastrar no app autenticador do celular a chave `JBSWY3DPEHPK3PXPJBSWY3DPEHPK3PXP` (conta "DermaCRM demo"). Só é preciso para dermatologia e administrador.
5. Aquecer: entrar uma vez com a recepção e navegar para Agenda.

## Ambiente local e demo hospedada

| | Local (`make up`) | Hospedada (`make prod-up`) |
|---|---|---|
| Senha de todos os usuários | `DermaDemo2026` | gerada na instalação (`DEMO_SENHA`), entregue por fora do repositório junto com a URL |
| Segundo fator (TOTP) | vale para dermatologia e administrador: após a senha, o app pede o código de 6 dígitos | desligado (ADR 011): entra-se só com email e senha |
| Botões "Simular" (resposta do paciente e pagamento) | aparecem (perfil `demo`) | aparecem se a instalação mantiver o perfil `demo` |
| Mailpit | http://localhost:8025 | não exposto |

Usuários (iguais nos dois ambientes): `recepcao@`, `helena@` (dermatologista), `enfermagem@`, `financeiro@` e `admin@`, todos com o sufixo `demo.dermacrm.local`. Para a clínica vizinha: `admin@vizinha.dermacrm.local`.

## Roteiro

Cada passo diz o perfil, o caminho no menu e o que clicar. Para trocar de perfil, use **Sair** (canto superior direito) e entre de novo. O sistema aceita 10 logins por minuto por IP: não troque de perfil em rajada.

### 1. Entrar e ver que o menu muda por perfil [curto]
* **Sem login:** abrir http://localhost:5173/admin/usuarios. Vai para a tela de entrar (rota protegida).
* **Recepção** (`recepcao@demo.dermacrm.local`): o menu tem Início, Agenda, Pacientes, Procedimentos, Financeiro, Leads, Mensagens, Relacionamento e Campanhas. Não tem Clínica, Unidades, Salas, Equipamentos, Usuários, Parâmetros, Auditoria nem LGPD.
* Digitar `/admin/usuarios` na barra de endereço: "Sem permissão". A API também devolve 403, pois a decisão é sempre do servidor.

### 2. Painel inicial [curto]
* **Perfil:** recepção, depois administrador (passo 14).
* **Menu:** Início. Na recepção aparecem os cartões **Ocupação da agenda**, **Taxa de faltas** e **Conversão de leads**. Mostrar os filtros **De**, **Até** e **Unidade** e o gráfico "Agendamentos por dia".
* O administrador vê também "Receita por procedimento" (mostrar no passo 14).

### 3. Agenda e lista de espera
* **Perfil:** recepção. **Menu:** Agenda.
* Semana com cores por status e filtros por profissional, sala e equipamento.
* Clicar em **Lista de espera**, buscar uma paciente ("Nome, CPF ou telefone"), escolher procedimento e período e incluir ("Incluído na lista de espera"). Fechar.
* Clicar em **Novo agendamento** ou num horário livre. Tentar o mesmo profissional no mesmo horário de um agendamento existente: "O profissional já tem atendimento neste horário." (quem barra é o banco, até em reservas simultâneas).
* Abrir um agendamento: **Confirmar presença**, **Marcar falta**, **Cancelar agendamento**. Só aparecem as ações que a regra permite. Arrastar um agendamento para outro horário remarca.
* Cancelar um horário mostra "Quem pode ocupar este horário": quem está na lista de espera aparece como candidato.

### 4. Agendar a partir de um pacote [curto]
* **Perfil:** recepção. **Menu:** Pacientes, abrir o primeiro paciente da lista, aba **Pacotes**. Anotar o **Saldo** do pacote ativo.
* **Menu:** Agenda, **Novo agendamento**: buscar o mesmo paciente, tipo Procedimento, profissional, sala, horário. No campo **Usar pacote (opcional)** escolher o pacote e **Agendar**.
* Voltar a Pacientes, aba **Pacotes**: o saldo diminuiu uma sessão.
* Repetir o agendamento com o mesmo pacote até zerar o saldo. Com o saldo zerado (ou o pacote vencido) o sistema recusa o agendamento com mensagem de erro e nada é gravado.

### 5. Mensagem gerada e "Simular: paciente confirmou" [curto]
* **Perfil:** recepção. **Menu:** Mensagens.
* O agendamento do passo anterior gerou a confirmação por WhatsApp e email. Mostrar a lista (filtro **Situação**: Todas, Enviadas, Com falha; o seed traz uma mensagem com falha). O email chega também ao Mailpit.
* Na mensagem do agendamento, clicar em **Simular: paciente confirmou**. Voltar à **Agenda**: o agendamento passou de Agendado para Confirmado. **Simular: paciente cancelou** faz o inverso e libera o horário. O botão só existe na demonstração e exige permissão de agenda.

### 6. Prontuário: mapa corporal, fotos, receita e atestado [curto]
* **Perfil:** dermatologista (`helena@demo.dermacrm.local`, com o código do app). **Menu:** Pacientes, primeiro da lista, **Abrir prontuário**. O seed dá prontuário aos três primeiros.
* Aba **Mapa e fotos**: alergias no topo, mapa de frente (Frente) e costas (Costas) com as lesões marcadas. Clicar em "1. Dorso" e marcar duas fotos clínicas de datas diferentes: aparece a **Comparação de fotos** lado a lado (Antes e Depois, a lesão cresceu).
* Clicar na figura do corpo para marcar uma lesão nova: a região vem sugerida pelo ponto clicado ("Lesão marcada").
* Aba **Evoluções**: **Nova evolução**, CID `L81.1` completa "Cloasma (melasma)", Salvar rascunho, Assinar. Assinada não se edita; erro se corrige invalidando com motivo.
* Aba **Documentos**: **Emitir receita** (**Medicamento** e **Posologia**), **Emitir atestado** e, em cada documento, **Baixar PDF**. Abrir o PDF: cabeçalho da clínica, dados do paciente e assinatura da profissional. **Enviar laudo** anexa um arquivo.

### 7. Termo assinado e PDF
* **Perfil:** recepção para assinar, dermatologia ou enfermagem para ler e baixar (a recepção assina o termo, mas não o lê).
* **Menu:** Pacientes, abrir um paciente, aba **Termos**: **Colher assinatura**, escolher o modelo (termo de consentimento para procedimento estético) e confirmar ("Termo assinado"). O registro guarda data, versão do modelo e o IP validado no servidor.
* Entrar como dermatologista, mesma aba **Termos**: clicar em **Baixar PDF**. O termo assinado não pode ser editado nem apagado (trigger no banco).

### 8. Orçamento, cobrança e "Simular pagamento" [curto]
* **Perfil:** financeiro (`financeiro@demo.dermacrm.local`). **Menu:** Financeiro, aba **Orçamentos**.
* **Novo orçamento**: paciente, itens (procedimento, quantidade, preço) e desconto, **Salvar**. Clicar em **Enviar** e depois em **Aprovar** ("Orçamento aprovado"): a aprovação gera um pacote para cada item.
* **Gerar cobrança** no orçamento aprovado (Pix, boleto ou cartão). A cobrança exige o total do orçamento e só uma viva por vez.
* Aba **Cobranças**: na cobrança pendente clicar em **Simular pagamento**. O gateway falso avisa o sistema por webhook assinado ("Pagamento simulado: o webhook confirmou a cobrança") e a situação vira paga.
* Conferir o efeito: abrir o paciente, aba **Pacotes**, o pacote consta como pago. Aba **Relatórios**: o valor entra em **Faturado** e **Pagamentos**.
* Fora da demonstração o botão não existe e a API recusa a simulação.

### 9. Leads e conversão em paciente
* **Perfil:** recepção. **Menu:** Leads.
* Funil por etapa. **Novo lead** (**Nome**, **Telefone**, **Origem**). No cartão, **Mover para...** muda a etapa ("Etapa atualizada").
* Em um lead ainda aberto, clicar em **Converter**: o diálogo pede só o que o cadastro exige e o lead não tem (**Data de nascimento** e **Sexo**). O lead passa a "Virou paciente." e o paciente aparece em Pacientes.

### 10. Campanhas de retorno
* **Perfil:** recepção. **Menu:** Campanhas.
* **Regras de retorno**: procedimento, **Meses depois**, **Mensagem** e situação Ativa. **Nova regra** cria ("Regra salva").
* **Menu:** Relacionamento: aniversariantes, respostas do NPS e **Nota registrada** (registrar uma nota de 0 a 10). Os retornos vencidos viram mensagens em **Mensagens** (o envio roda no job agendado).

### 11. Retenção e faltas (dermatologia ou financeiro)
* **Menu:** Início. Cartões **Taxa de faltas** e **Retenção** (pacientes com 2 ou mais atendimentos) e o gráfico por período; cada perfil vê só os cartões que a permissão dele permite.

### 12. LGPD: exportação e pedidos do titular [curto]
* **Perfil:** dermatologista. **Menu:** Pacientes, abrir um paciente. Botão **Exportar dados (LGPD)** ("Exportação gerada e registrada na auditoria"): baixa o arquivo com os dados do titular.
* Na mesma ficha, aba **Pedidos do titular**: registrar e acompanhar pedidos (acesso, correção, eliminação).
* O mesmo botão não aparece para recepção (sem a permissão de exportar) nem para administrador (sem acesso a dado clínico).

### 13. LGPD: relatório do DPO pelo administrador [curto]
* **Perfil:** administrador (`admin@demo.dermacrm.local`, com o código do app). **Menu:** LGPD.
* Aba **Acessos ao prontuário (DPO)**: quem leu dado clínico, qual paciente e quando, com as colunas Quem acessou, Recurso, Ação e Quando. Filtrar por paciente e período.
* Aba **Arquivos órfãos**: arquivos do bucket sem registro; **Remover arquivos órfãos** limpa.

### 14. Painel completo e administração
* **Perfil:** administrador. **Menu:** Início: painel completo, com **Receita por procedimento** (cobranças pagas no período) e agendamentos por dia sem os cancelados.
* **Clínica** (dados da clínica e encarregado de dados, o DPO), **Unidades**, **Salas**, **Equipamentos** (o laser), **Usuários** (perfis) e **Parâmetros**.

### 15. Trilha de auditoria [curto]
* **Perfil:** administrador. **Menu:** Auditoria. Mostrar as leituras do prontuário feitas no passo 6 (quem, qual paciente, quando) e a exportação do passo 12. A trilha é imutável e só tem leitura.

### 16. Recepção sem acesso ao prontuário [curto]
* **Perfil:** recepção. Abrir um paciente: não há botão **Abrir prontuário**. Digitar na barra o endereço do prontuário (`/pacientes/<id>/prontuario`): "Sem permissão", e a API devolve 403.
* Enfermagem (`enfermagem@demo.dermacrm.local`) vê o prontuário em leitura limitada: só **Mapa e fotos** e **Documentos**, com o aviso "Leitura limitada".

### 17. Opcionais
* **Isolamento entre clínicas:** entrar com `admin@vizinha.dermacrm.local`: outra clínica, nada da primeira aparece.
* **CPF cifrado no banco (20 s):**
  ```bash
  docker compose -f infra/docker/docker-compose.yml exec postgres \
    psql -U dermacrm -d dermacrm -c "select nome, cpf_cifrado, left(cpf_hash, 16) from paciente limit 3"
  ```

## Plano B

Decida em 30 segundos. Não tente consertar ao vivo.

1. **Código do app não confere** (relógio do celular, chave errada): entre com recepção, enfermagem ou financeiro, que não usam segundo fator, e mostre o prontuário pelas capturas (item 3). O relógio do celular precisa estar em horário automático.
2. **Bloqueio por excesso de tentativas:** o limite é 10 logins por minuto por IP; espere um minuto.
3. **ViaCEP fora do ar:** o sistema avisa "CEP não encontrado" e o endereço é digitado; ou suba com `VIACEP=falso make up` (CEPs 70390000, 71900000 e 01310100).
4. **Botão "Simular" ausente:** a API não está em perfil `demo`. Confira `curl -s http://localhost:5173/api/v1/sistema/info` e reinicie com `make down && make up`.
5. **A demo ao vivo não funciona de jeito nenhum (Docker não sobe, sem rede):**
   * Mostrar as capturas do manual, em `docs/manual/capturas/` (já citadas em `docs/manual/*.md`): painel, agenda, lista de espera, paciente, prontuário com mapa e fotos, documentos, procedimentos, leads, mensagens, campanhas, financeiro, administração e LGPD. Seguir a ordem dos passos acima.
   * Mostrar o vídeo da demonstração, se existir: `docs/apresentacao/videos/` (gravado com o Playwright pelo mesmo roteiro; para regerar, `cd frontend && npx playwright test e2e/demo-video.spec.ts --project=desktop`, com o sistema de pé).
   * Mostrar os testes rodando (`make test`) e o relatório do e2e (`cd frontend && npx playwright show-report`).
