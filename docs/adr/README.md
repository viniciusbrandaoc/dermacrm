# Decisões de arquitetura (ADR)

ADR 001 a 003 vêm do documento de arquitetura (seção 10) e não mudam. As seguintes registram decisões tomadas durante a implementação, inclusive toda divergência do documento.

| ADR | Título | Status | Diverge do documento? |
|---|---|---|---|
| [001](001-monolito-modular.md) | Monolito modular com Spring Boot | Aceito | Não |
| [002](002-react-typescript.md) | React com TypeScript no frontend | Aceito | Não |
| [003](003-postgresql-e-s3.md) | PostgreSQL para dados e S3 para fotos | Aceito | Não |
| [004](004-outbox-com-spring-modulith.md) | Outbox pelo registro de eventos do Spring Modulith | Aceito | Não (detalha 5.3) |
| [005](005-rustfs-no-lugar-do-minio.md) | RustFS no lugar do MinIO no ambiente local | Aceito | Sim (4.3, 9) |
| [006](006-versoes-e-ferramentas.md) | Versões das bibliotecas e formatador | Aceito | Sim (detalhes de ferramenta) |
| [007](007-autenticacao-e-isolamento.md) | Autenticação, isolamento por clínica e auditoria | Aceito | Não (detalha 6.1, 6.2 e 6.4) |
| [008](008-prontuario-e-fotos.md) | Prontuário, fotos recodificadas no servidor e imutabilidade no banco | Aceito | Sim (upload pela API, 4.3) |
| [009](009-documentos-do-prontuario.md) | Documentos do prontuário: receita, atestado e laudo em PDF | Aceito | Sim (leitura de laudos pela enfermagem, ADR 008 item 4) |
| [010](010-paleta-ceub-e-fonte-plus-jakarta-sans.md) | Paleta CEUB e fonte Plus Jakarta Sans no lugar da DT Jakob | Aceito | Não |
| [011](011-hospedagem-em-servidor-unico-com-caddy.md) | Hospedagem em servidor único com Caddy e TOTP desligável no perfil demo | Aceito | Não (usa a observação acadêmica da 4.4) |
| [012](012-testes-minimos-na-entrega.md) | Testes reduzidos ao mínimo exigido pelo build na entrega de 03/12 | Aceito | Não (diverge do plano de fases) |
| [013](013-divergencias-da-entrega.md) | Divergências do documento de arquitetura na entrega de 03/12 | Aceito | Sim (5.3, 6.1, 7.2 e outras) |

Modelo: Contexto, Decisão, Alternativas, Consequências.
