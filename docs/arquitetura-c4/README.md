# Diagramas de arquitetura (C4 e sequência)

Diagramas em Mermaid, que o GitHub renderiza direto no navegador. Derivados do código e do documento de arquitetura (`docs/arquitetura/documento-arquitetura-v1.md`). Quando o código mudar, estes arquivos mudam junto.

| Arquivo | O que mostra |
|---|---|
| [01-contexto.md](01-contexto.md) | C4 nível 1: quem usa o sistema e com quais serviços externos ele conversa |
| [02-conteineres.md](02-conteineres.md) | C4 nível 2: contêineres no compose local, na hospedagem de servidor único e no alvo AWS |
| [03-componentes-backend.md](03-componentes-backend.md) | C4 nível 3: os módulos do backend e as dependências reais entre eles |
| [04-sequencias.md](04-sequencias.md) | Agendar por pacote, webhook de pagamento, lembrete e notificação, upload de foto |

Legenda: seta cheia é chamada síncrona; seta tracejada é evento assíncrono pelo Outbox.
