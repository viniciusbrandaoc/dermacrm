# Manual: administrador

Menu: Início, Procedimentos, Financeiro, Leads e os itens de administração (Clínica, Unidades, Salas, Equipamentos, Usuários, Parâmetros, Auditoria). Entra com segundo fator fora da demo hospedada. Não lê pacientes, agenda nem prontuário.

## Painel completo

O **Início** mostra todos os indicadores, inclusive receita. Os filtros **De**, **Até** e **Unidade** recalculam tudo. A ocupação é calculada como atendimentos realizados sobre os agendados.

## Clínica

**Clínica**: razão social, nome fantasia, CNPJ, contato e endereço. Só o administrador edita.

## Unidades, salas e equipamentos

* **Unidades**: cada endereço de atendimento.
* **Salas**: pertencem a uma unidade e têm tipo (consultório, procedimento).
* **Equipamentos**: laser, luz pulsada e outros, com tipo. A agenda usa salas e equipamentos para impedir conflito de horário.

Cadastre unidades antes das salas.

## Usuários

1. **Usuários**, **Novo usuário**: nome, email e perfil (administrador, dermatologista, enfermagem, recepção ou financeiro).
2. Para profissional de saúde, preencha **CRM**, **UF do CRM**, **RQE** e **Especialidade**.
3. O usuário recebe um convite por email para definir a senha (na demo local, no Mailpit). Médicos e administradores configuram o segundo fator no primeiro acesso.
4. Para tirar o acesso, desative o usuário. A mudança de perfil vale na hora, sem esperar o token vencer.

## Parâmetros

**Parâmetros**: valores da clínica, por exemplo a antecedência dos lembretes (de 1 a 168 horas). Só valores conhecidos são aceitos.

## Auditoria

**Auditoria**: quem leu ou alterou dado clínico, quando e de qual paciente (`log_acesso`), mais as revisões de cadastros administrativos. Os registros não podem ser alterados nem apagados, nem por SQL. Filtre por usuário, paciente e período para investigar um acesso.

## Procedimentos, financeiro e leads

* **Procedimentos**: catálogo, produtos e modelos de termo (editáveis).
* **Financeiro**: orçamentos, cobranças e relatórios, como no manual do financeiro.
* **Leads**: funil de contatos, como no manual da recepção.
