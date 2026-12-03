# Manual: financeiro

Menu: Início, Pacientes (só leitura), Procedimentos (só leitura), Financeiro. Não vê agenda nem prontuário. Sem segundo fator.

## Orçamentos

Menu **Financeiro**, aba **Orçamentos**.

1. **Novo orçamento**: escolha o paciente, adicione itens (procedimento, pacote ou produto, com quantidade e preço) e, se houver, o desconto. O desconto não pode passar do total.
2. Enviar ao paciente. Fica **Enviado**.
3. **Aprovar orçamento** quando o paciente aceitar: os pacotes dos itens são criados. Se recusar, marque como recusado.
4. **Excluir orçamento** só vale para rascunho (exclusão lógica; o registro fica).

![Orçamentos](capturas/financeiro-orcamentos.png)

## Cobranças

Aba **Cobranças**.

1. **Nova cobrança** (ou **Gerar cobrança** a partir de um orçamento): forma (Pix, boleto ou cartão), valor, vencimento e descrição. Cobrança de orçamento tem o valor exato dele, e só pode haver uma cobrança viva por orçamento.
2. A cobrança nasce **Pendente**. Ela vira **Paga** quando o gateway avisa o sistema (webhook). A tela não permite marcar como paga: isso evita fraude.
3. Se o pagamento for estornado, a cobrança volta a refletir o estorno e o pacote deixa de constar como pago.
4. **Cancelar** uma cobrança pendente que não vale mais.
5. Na **demonstração**, o botão **Simular pagamento** faz o gateway falso avisar o sistema, para mostrar o fluxo. Ele não existe em ambiente real.

![Cobranças](capturas/financeiro-cobrancas.png)

## Relatórios

Aba **Relatórios**: **Faturado**, **Receita por procedimento**, **Pagamentos** no período e **Repasse** por profissional (percentual sobre o que foi pago). Só entra o que está pago.

![Relatórios](capturas/financeiro-relatorios.png)

## Financeiro de um paciente

No paciente, a aba **Financeiro** reúne orçamentos e cobranças dele.

![Financeiro do paciente](capturas/paciente-financeiro.png)

## Painel

No **Início**, o financeiro vê a receita e os demais indicadores (agenda, faltas, retenção e conversão). Filtre por **De**, **Até** e **Unidade**.
