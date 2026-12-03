# C4 nível 1: contexto

O DermaCRM é usado pela equipe de uma clínica dermatológica. Cada clínica enxerga só os próprios dados.

```mermaid
C4Context
    title DermaCRM: contexto do sistema

    Person(recepcao, "Recepção", "Agenda, cadastra pacientes e leads, gera orçamentos")
    Person(medico, "Dermatologista", "Atende, registra prontuário, fotos e receitas")
    Person(enfermagem, "Enfermagem", "Registra procedimentos e fotos")
    Person(financeiro, "Financeiro", "Orçamentos, cobranças e relatórios")
    Person(admin, "Administrador", "Estrutura da clínica, usuários, parâmetros, auditoria")
    Person(paciente, "Paciente", "Recebe mensagens e responde; não acessa o sistema")

    System(derma, "DermaCRM", "CRM médico: pacientes, agenda, prontuário, pacotes, relacionamento, financeiro, painel e notificações")

    System_Ext(whatsapp, "WhatsApp Business (Meta)", "Confirmações e lembretes. Na entrega: adaptador falso")
    System_Ext(email, "Email (SES no alvo, Mailpit no local)", "Emails transacionais e recuperação de senha")
    System_Ext(asaas, "Asaas", "Pix, boleto e cartão; avisa o pagamento por webhook. Na entrega: gateway falso")
    System_Ext(viacep, "ViaCEP", "Endereço a partir do CEP")

    Rel(recepcao, derma, "Usa", "HTTPS")
    Rel(medico, derma, "Usa", "HTTPS e segundo fator")
    Rel(enfermagem, derma, "Usa", "HTTPS")
    Rel(financeiro, derma, "Usa", "HTTPS")
    Rel(admin, derma, "Usa", "HTTPS e segundo fator")
    Rel(derma, whatsapp, "Envia mensagens", "REST")
    Rel(derma, email, "Envia emails", "SMTP")
    Rel(derma, asaas, "Cria cobranças", "REST")
    Rel(asaas, derma, "Confirma pagamento", "Webhook com token")
    Rel(derma, viacep, "Consulta CEP", "REST")
    Rel(whatsapp, paciente, "Entrega a mensagem")
```

## Notas

* Médicos e administradores usam segundo fator (TOTP). Só a hospedagem de demonstração o desliga (ADR 011).
* WhatsApp e Asaas existem como adaptadores (`CanalWhatsApp`, `GatewayDePagamento`). A entrega usa as versões falsas (`WhatsAppFalso`, `GatewayFalso`); o esqueleto do Asaas (`GatewayAsaas`) está pronto para a troca. A resposta do paciente e o pagamento são simulados nos perfis `local` e `demo`.
* Nenhum dado real de paciente existe fora do seed fictício.
