# Roteiro da demonstração ao vivo

Tudo com dados fictícios do seed. Credenciais no `README.md` (senha de todos: `DermaDemo2026`).

## Antes de apresentar (5 minutos)
1. `make up` (ou `API_PORTA=8081 make up` se a 8080 estiver ocupada) e esperar terminar.
2. Abrir http://localhost:5173 e, numa segunda aba, o Mailpit em http://localhost:8025.
3. No celular, cadastrar no app autenticador a chave `JBSWY3DPEHPK3PXPJBSWY3DPEHPK3PXP` (conta "DermaCRM demo").
4. Testar um login de recepção para aquecer a aplicação.

## Roteiro (3 minutos)
1. **Rota protegida:** abrir http://localhost:5173/admin/usuarios sem login: vai para a tela de entrar.
2. **Recepção:** entrar com `recepcao@demo.dermacrm.local`. Mostrar que o menu tem Início, Agenda e Pacientes, sem administração. Digitar `/admin/usuarios` na barra: "Sem permissão" (e a API devolve 403).
3. **Pacientes:**
   * Lista com 40 pacientes fictícios, CPF mascarado na lista.
   * Buscar por nome (`Helena`), por telefone (`99999-1005`) e por CPF.
   * **Novo paciente:** nome, data de nascimento, CPF (mostra a máscara e a validação do dígito), telefone, CEP `01310100` e "Buscar CEP" (endereço preenchido pelo ViaCEP), fototipo, alergias, consentimento LGPD. Cadastrar.
   * Editar alergias e salvar: mostrar o "Registrado em" do consentimento.
   * Tentar cadastrar de novo com o mesmo CPF: "Já existe um paciente com este CPF".
4. **Agenda:** menu Agenda. Semana com cores por status (legenda acima do calendário) e filtros por profissional, sala e equipamento.
   * Clicar num horário livre: "Novo agendamento" já vem com o horário. Buscar a paciente, escolher profissional e sala, Agendar.
   * Tentar outro agendamento no mesmo horário e profissional: "O profissional já tem atendimento neste horário." (quem barra é o banco, até em duas reservas simultâneas).
   * Clicar no agendamento: Confirmar presença, Iniciar atendimento, Concluir. Só aparecem as ações que a regra permite.
   * Arrastar um agendamento para outro horário: remarca e volta para "Agendado". Arrastar para cima de outro: volta sozinho e avisa o conflito.
   * Cancelar com motivo e marcar "Mostrar cancelados".
5. **Prontuário (dermatologista com segundo fator):** sair, entrar com `helena@demo.dermacrm.local` e o código do app. Pacientes, primeiro da lista, "Abrir prontuário".
   * Alergias em destaque no topo; mapa corporal de frente e costas com as lesões marcadas.
   * Lesão do dorso: seis fotos em três datas (sintéticas). Marcar a mais antiga e a mais recente: comparação lado a lado, a lesão cresceu.
   * Enviar uma foto do celular: "Foto enviada sem metadados de localização" (o servidor recodifica a imagem e descarta o GPS antes de gravar; a URL da foto vale 5 minutos).
   * Clicar no mapa para marcar uma lesão nova: a região vem sugerida pelo ponto clicado.
   * Evoluções: "Nova evolução", CID `L81.1` completa "Cloasma (melasma)", Salvar rascunho, Assinar. Assinada não se edita; erro se corrige invalidando com motivo.
   * Trilha: entrar como administrador em Auditoria e mostrar as leituras do prontuário.
   * Enfermagem vê o mesmo prontuário em leitura limitada; recepção recebe "Sem permissão" (e a API, 403).
6. **Administrador com segundo fator:** sair, entrar com `admin@demo.dermacrm.local` e o código do app. Mostrar unidades, salas, o laser em Equipamentos, usuários com perfis e a trilha de auditoria.
7. **Isolamento entre clínicas (opcional):** entrar com `admin@vizinha.dermacrm.local`: outra clínica, nada da primeira aparece.
8. **CPF cifrado no banco (opcional, 20 s):**
   ```bash
   docker compose -f infra/docker/docker-compose.yml exec postgres \
     psql -U dermacrm -d dermacrm -c "select nome, cpf_cifrado, left(cpf_hash, 16) from paciente limit 3"
   ```

## Plano B
* **TOTP falhou** (relógio, celular): entre com recepção, enfermagem ou financeiro, que não usam segundo fator, e mostre a tela de configuração do TOTP pelos testes (`frontend/src/features/auth/PaginaEntrar.test.tsx`).
* **ViaCEP fora do ar:** o sistema avisa "CEP não encontrado" e o endereço é digitado; ou suba com `VIACEP=falso make up` (CEPs 70390000, 71900000 e 01310100).
* **Bloqueio por excesso de tentativas:** o limite é 10 logins por minuto por IP; espere um minuto.
* **Docker não sobe:** mostrar os testes rodando (`make test`) e o e2e gravado pelo Playwright (`cd frontend && npx playwright test --reporter=html`).
