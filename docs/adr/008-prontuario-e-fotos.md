# ADR 008: Prontuário, fotos recodificadas no servidor e imutabilidade no banco

* Status: aceito
* Data: 2026-11-27
* Relaciona: seções 4.3, 6.3, 7 e 8.1 do documento (diverge no caminho do upload)

## Contexto
O documento pede fotos em bucket privado, URL assinada de 5 minutos e remoção de EXIF, com upload direto ao S3 por URL assinada e o evento `FotoEnviada` gerando miniatura e limpando a localização depois. Nesse desenho a foto com GPS chega a ficar gravada no bucket entre o envio e o processamento, e um processamento que falhe deixa a localização do paciente guardada.

## Decisões

1. **Upload passa pela API, que recodifica a imagem antes de gravar (divergência).** A API recebe o multipart (até 20 MB), confere formato e dimensões pelo cabeçalho sem decodificar (só JPEG e PNG, até 25 megapixels e no máximo duas decodificações simultâneas, contra bomba de descompressão e falta de memória), aplica a orientação do EXIF e recodifica a imagem do zero em JPEG. A recodificação descarta todo metadado: EXIF, GPS, modelo do aparelho e miniatura embutida. Só essa versão limpa e a miniatura vão para o bucket. A leitura continua por URL assinada de 5 minutos, direto do S3.
   * Alternativa do documento: URL assinada de upload e limpeza assíncrona. Descartada porque o arquivo original com GPS existiria no bucket (e no versionamento) por algum tempo.
   * Custo: a foto atravessa a API. Para 20 MB e o volume de uma clínica, cabe no tempo de resposta (envio em até 5 s, requisito 3.2). Se pesar, o processamento vai para uma fila sem mudar o contrato.

2. **Imutabilidade garantida também no banco.** Triggers recusam `DELETE` e `TRUNCATE` em anamnese, evolução, lesão e foto, e recusam alterar o conteúdo de evolução assinada. O domínio já impede isso; o banco impede também por SQL direto.

3. **Evolução com rascunho, assinatura e invalidação.** Só o autor edita o rascunho, assina ou invalida. Evolução assinada não muda; erro se corrige invalidando com motivo (fica no histórico, riscada) e registrando outra.

4. **Leitura limitada da enfermagem.** Vê identificação, alergias (necessárias para procedimento), região e situação das lesões e as fotos; não vê anamnese, evoluções, a descrição da lesão nem a observação da foto, que são texto livre do médico (a API devolve esses campos nulos). Envia foto, porque registra procedimentos. Recepção, financeiro e administrador recebem 403.

5. **Auditoria.** Toda leitura (prontuário e fotos de uma lesão) e toda alteração grava `log_acesso` em transação própria. Envers guarda o histórico de anamnese, evolução, lesão e foto.

6. **Anamnese em JSONB com campos tipados no serviço.** Fototipo e alergias ficam só no cadastro do paciente, sem cópia. O formulário configurável pela clínica fica para depois; o JSONB já permite.

## Consequências
* Chave do objeto sem dado pessoal: `clinicas/{clinica}/pacientes/{paciente}/fotos/{uuid}.jpg`.
* O endpoint público do S3 (`S3_ENDPOINT_PUBLICO`) só assina URLs; a API grava pelo endpoint interno.
* Fica para a próxima entrega: receita e atestado em PDF (OpenPDF) e anexos de laudo.
