---
description: Abre o PR da fase no formato do DermaCRM
---
Abra o PR da branch atual.

1. Confirme `/verificar` verde nesta sessão. Se não rodou, rode antes.
2. Se o diff toca autenticação, prontuário, fotos, pagamentos ou webhooks (`git diff --stat <base>...HEAD`), chame o agente `revisor-seguranca` com a base e espere o parecer. No fim de fase, chame também o `revisor-arquitetura`.
3. Base: `main`, ou a branch da fase anterior se o PR dela ainda está aberto.
4. `git push -u origin <branch>` e `gh pr create --base <base> --title "<tipo>(fase-N): <resumo>" --body-file <arquivo>` com este corpo:

```
## O que foi feito
## Como testar
## Capturas
## Revisores
(parecer do revisor-seguranca e do revisor-arquitetura, com o que foi verificado)
## Divergências do documento
(cada uma com o ADR correspondente)
## Critérios de pronto da fase
- [x] ...
## Métricas
(linha da fase em docs/engenharia-ia/metricas.md)

🤖 Generated with [Claude Code](https://claude.com/claude-code)
```
5. Leia `gh pr checks` e espere o CI. Nunca faça merge: quem aprova é o João Pedro ou o Vinicius.
