# ADR 009: Documentos do prontuário (receita, atestado e laudo em PDF)

* Status: aceito
* Data: 2026-12-03
* Relaciona: ADR 008 (diverge no item 4, leitura limitada da enfermagem)

## Contexto
A fase 3 entrega receita, atestado e laudo em PDF. São documentos com dado de saúde (LGPD art. 11) que precisam de prova de emissão e de rastro de acesso.

## Decisões

1. **Receita e atestado são imutáveis e o PDF é gerado sob demanda.** Gravamos só os dados da emissão (itens, dias, data, profissional). Triggers do banco recusam UPDATE, DELETE e TRUNCATE. O PDF sai com OpenPDF a cada download, com cabeçalho da clínica, nome e CRM do profissional e data, então nenhum arquivo clínico fica guardado fora do banco. Erro se corrige emitindo outro documento. O CID do atestado só é gravado com a autorização do paciente (checado no domínio e no banco).
2. **Laudo fica no bucket privado.** O upload passa pela API (multipart, até 10 MB; título como campo do corpo, não da URL). O servidor exige o cabeçalho `%PDF` e `%%EOF` nos últimos 1024 bytes, sem confiar no tipo declarado. A leitura é por URL assinada de 5 minutos que força download de `application/pdf`. Emissão, download e leitura gravam `log_acesso`.
3. **Divergência do item 4 do ADR 008: a enfermagem lê a lista e baixa laudos.** Receita e atestado seguem só para dermatologia. O motivo é operacional: a enfermagem prepara o procedimento e precisa do laudo (por exemplo, anatomopatológico) em mãos. Não vê o texto livre do prontuário, que continua restrito. Emitir e enviar laudo seguem só com a dermatologia.

## Alternativas
* Guardar o PDF de receita e atestado no bucket: mais arquivos clínicos para proteger e risco de divergir dos dados emitidos.
* Laudo só para dermatologia: bloquearia o fluxo de procedimento da enfermagem.

## Consequências
Novo conjunto de permissões testado em `PermissoesIT` para os cinco perfis. O laudo enviado não é inspecionado além do formato: não há varredura de conteúdo.
