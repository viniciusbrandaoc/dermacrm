---
description: Abre a próxima fase do DermaCRM (branch, issue no Linear, plano curto)
argument-hint: "[número da fase, opcional]"
---
Abra a fase $ARGUMENTS do DermaCRM (se vazio, a próxima depois da última branch `fase-*`).

1. Leia a seção da fase em `docs/prompt-inicial.md` (seção 8) e o "Pronto quando".
2. Branch: `fase-<n>-<nome>` a partir da `main`; se o PR da fase anterior ainda não foi aprovado, a partir da branch dela (`git branch -a`, `gh pr list`).
3. Linear (se conectado): marque a issue da fase como em andamento e confira as subissues.
4. Escreva o plano curto em `docs/engenharia-ia/planos/fase-<n>.md`: critérios de aceite (Dado/Quando/Então, com casos negados), entregas, ordem, riscos, tempo estimado. No máximo uma tela.
5. Acrescente a linha da fase em `docs/engenharia-ia/metricas.md` com tempo estimado e hora de início.
6. Diga em 5 linhas o que vai ser feito e comece pelo primeiro teste.
