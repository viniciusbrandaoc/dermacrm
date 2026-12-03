# Manual: enfermagem

Menu: Início, Agenda, Pacientes, Procedimentos. Sem segundo fator. O acesso ao prontuário é **limitado**: o que a enfermagem precisa para o procedimento e nada de texto livre do médico.

## Ver a agenda

Menu **Agenda**, só leitura: veja quem será atendido, por quem e em que sala. Não agenda, remarca nem cancela.

## Abrir o paciente

**Pacientes**, abra o paciente. Veja identificação e **alergias** (necessárias antes de qualquer procedimento). Cadastro e consentimentos são só leitura.

## Prontuário limitado

O prontuário mostra duas abas: **Mapa e fotos** e **Documentos**. A enfermagem vê região e situação das lesões e as fotos. **Não vê** anamnese, evoluções, descrição da lesão nem a observação da foto: esses campos são texto livre do médico e a API não os entrega. Todo acesso é registrado.

## Enviar foto

No painel da lesão, **Enviar foto** (JPEG ou PNG até 20 MB, com data e tipo). A localização e os dados do aparelho são removidos pelo sistema.

![Fotos da lesão](capturas/prontuario-fotos.png)

## Registrar o procedimento

1. Menu **Procedimentos** ou aba **Pacotes** do paciente.
2. **Registrar aplicação**: escolha o produto, a quantidade, o lote e a validade do lote. Isso consome a sessão do pacote, quando houver.
3. Se o termo de consentimento estiver pendente, **Colher assinatura**: o paciente digita o nome e aceita.

O catálogo é só leitura para este perfil.

## O que não aparece

Financeiro, leads, mensagens e administração não aparecem no menu.
