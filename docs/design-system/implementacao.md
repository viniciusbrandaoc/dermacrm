# Implementação do design system no frontend

Objetivo: o frontend do DermaCRM passa a usar a identidade **DermaCRM · paleta CEUB** (obrigatória enquanto o projeto for acadêmico). Fonte de verdade: `docs/design-system/README.md` e `docs/design-system/tokens.json`. Não invente cor fora deles.

Faça numa branch própria (`design-system-ceub`) com PR, como qualquer fase. Use a skill `frontend-react`.

## Passos

1. **Tema.** Em `frontend/src/index.css`, troque os blocos `:root` e `.dark` pelo conteúdo de `docs/design-system/tema-ceub.css`. Mantenha `@theme inline` e acrescente as cores extras para virarem utilitários do Tailwind:
   ```css
   --color-brand-accent: var(--brand-accent);
   --color-highlight: var(--highlight);
   --color-highlight-foreground: var(--highlight-foreground);
   --color-success: var(--success);
   ```
2. **Fonte.** A fonte oficial (DT Jakob) tem licença exclusiva do CEUB e não entra no repositório. Troque `@fontsource-variable/geist` por `@fontsource-variable/plus-jakarta-sans` (`npm i @fontsource-variable/plus-jakarta-sans`, remova o Geist) e defina `--font-sans: 'DT Jakob', 'Plus Jakarta Sans Variable', system-ui, sans-serif;`. Títulos (`--font-heading`) em peso 700 ou 800.
3. **Shell.** A barra lateral usa as variáveis `--sidebar*`: fundo roxo escuro, item ativo em amarelo com texto roxo escuro. Confira o menu por perfil nos dois temas.
4. **Logo.** Ainda não há arquivo oficial no repositório. Até chegar, o nome "DermaCRM" fica só em texto. Quando chegar, vai para `frontend/public/marca/` e só os arquivos oficiais da Central da Marca CEUB são aceitos (nunca redesenhar nem recolorir).
5. **Busca de cor fixa.** Procure cores escritas à mão no código (`#`, `rgb(`, `oklch(`, classes como `bg-blue-600`, `text-red-500`) e troque pelos tokens (`bg-primary`, `text-destructive`, `bg-highlight`, `text-brand-accent`). Os status da agenda devem continuar distinguíveis por luminosidade e com texto, não só pela cor.
6. **Gráficos.** Recharts usa `var(--chart-1)` a `var(--chart-5)`. O amarelo só aparece como série no tema escuro (no claro tem contraste 1,3:1 com o branco).

## Regras que não mudam

* `magenta` nunca é cor de texto pequeno (4,3:1 sobre branco); serve para foco, ícone e texto de 24px ou mais.
* `amarelo` nunca é texto sobre fundo claro; como fundo, leva texto `highlight-foreground`.
* No máximo duas cores da marca por tela além dos neutros. Sem degradê.
* Estados sempre com ícone ou texto, nunca só cor.

## Pronto quando

* `make lint`, `make test` e `make e2e` verdes; o axe sem nenhuma violação de contraste nos dois temas, em desktop e tablet.
* Capturas do manual (`docs/manual/capturas/`) regeradas com o tema novo.
* Nenhuma cor fixa fora dos tokens (registre no PR o resultado da busca do passo 5).
* Se algo precisar divergir do design system, registre um ADR novo em `docs/adr/` explicando.
