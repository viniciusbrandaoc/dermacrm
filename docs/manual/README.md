# Manual do usuário

O DermaCRM mostra a cada pessoa só o que o perfil dela pode usar. O menu à esquerda muda conforme o perfil; se um item não aparece, o perfil não tem essa permissão (e a API também recusaria).

| Perfil | Manual | Em uma frase |
|---|---|---|
| Recepção | [recepcao.md](recepcao.md) | Cadastra pacientes, agenda, vende pacote, cuida de leads e mensagens |
| Dermatologia | [dermatologia.md](dermatologia.md) | Atende: prontuário, mapa corporal, fotos, receita, atestado, laudo e procedimentos |
| Enfermagem | [enfermagem.md](enfermagem.md) | Registra procedimentos e fotos; lê o prontuário de forma limitada |
| Financeiro | [financeiro.md](financeiro.md) | Orçamentos, cobranças e relatórios |
| Administrador | [administrador.md](administrador.md) | Estrutura da clínica, usuários, parâmetros, auditoria e painel completo |

## Entrar no sistema

1. Abra o endereço do sistema (local: http://localhost:5173) e informe email e senha. Os usuários da demo estão no `README.md` da raiz.
2. Dermatologistas e administradores informam também o código de 6 dígitos do aplicativo autenticador. Na demo hospedada o segundo fator vem desligado. Na primeira vez, o administrador sem segundo fator configurado recebe a chave para cadastrar no aplicativo.
3. Esqueceu a senha: "Esqueci a senha" na tela de entrada. O link chega por email (na demo local, no Mailpit em http://localhost:8025) e vale uma vez só.
4. Cinco senhas erradas bloqueiam a conta por 15 minutos e o dono recebe um aviso por email.

A sessão renova sozinha. Para sair, use o menu do usuário.

## Início

Todo perfil abre no **Início**, com o painel. Os cartões e gráficos que aparecem dependem do perfil (por exemplo, receita só para administrador e financeiro). Os filtros **De**, **Até** e **Unidade** recalculam os indicadores.

## O que cada perfil vê no menu

| Item do menu | Recepção | Dermatologia | Enfermagem | Financeiro | Administrador |
|---|---|---|---|---|---|
| Início | sim | sim | sim | sim | sim |
| Agenda | sim | sim | sim (só leitura) | não | não |
| Pacientes | sim | sim | sim (só leitura) | sim (só leitura) | não |
| Procedimentos | sim | sim | sim | sim | sim |
| Financeiro | sim | sim (orçamentos, leitura) | não | sim | sim |
| Leads | sim | sim | não | não | sim |
| Mensagens e Relacionamento | sim | sim | não | não | não |
| Clínica, Unidades, Salas, Equipamentos, Usuários, Parâmetros, Auditoria | não | não | não | não | sim |

O administrador não lê pacientes nem agenda: a gestão da clínica não inclui dado clínico. Para atender, um administrador que também é profissional de saúde precisa de um segundo usuário com o perfil clínico.

## Capturas de tela

As imagens deste manual ficam em `docs/manual/capturas/` e são geradas a partir do seed fictício. Nenhuma tem dado real de paciente. Para regerar com o sistema de pé (`make up`): `cd frontend && npx playwright test e2e/capturas.spec.ts --project=desktop`.

## Dúvidas comuns

| Pergunta | Resposta |
|---|---|
| Sumiu um botão | O perfil não tem a permissão. Peça a um administrador |
| Mensagem "Seu perfil não tem permissão para esta ação" | A API recusou (403). Não é erro do sistema |
| Alguém mexeu na minha evolução | Evolução assinada não muda. Erros se corrigem invalidando, com motivo |
| Foto não abre | O endereço da foto vence em 5 minutos; recarregue a tela |
| Código de erro na tela | Anote o identificador de correlação mostrado e informe ao suporte |
