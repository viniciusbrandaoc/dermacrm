# ADR 003: PostgreSQL para dados e Amazon S3 para fotos clínicas

* Status: aceito (documento de arquitetura v1, seção 10)
* Fonte: `docs/arquitetura/documento-arquitetura-v1.md`, ADR-003

**Contexto:** dados relacionais e transacionais, anamnese configurável, fotos volumosas e crescentes.

**Decisão:** PostgreSQL com JSONB para formulários flexíveis e Flyway; imagens e documentos no S3, com metadados e chave no banco.

**Consequências:** integridade referencial, relatórios em SQL, backups menores. Banco e arquivos separados exigem rotina que encontra arquivos sem registro (fase 8).
