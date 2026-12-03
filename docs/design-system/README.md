# DermaCRM · paleta CEUB

> Fonte: design system publicado em https://claude.ai/artifact/7rVL8MQaEmHZFDBgKWs7KL (cópia de 03/12/2026).
> Arquivos desta pasta: `README.md` (este manual), `tokens.json` (tokens com tema claro e escuro), `tema-ceub.css` (variáveis prontas para o shadcn/ui) e `implementacao.md` (como aplicar no frontend).
> Se o design system mudar no artefato, atualize os dois primeiros arquivos juntos.

Design system do DermaCRM na fase acadêmica. Enquanto o projeto for trabalho do CEUB, toda peça (apresentação, telas, documentos) usa a paleta oficial do CEUB. Quando o DermaCRM seguir como produto, as cores oficiais saem e os tokens semânticos (`primary`, `accent`, `surface`, `ink`) passam a apontar para a paleta própria, sem mudar as telas.

## De onde vem

A paleta é a da Central da Marca CEUB (institucional.uniceub.br/central-da-marca): cinco cores inspiradas no pôr do sol de Brasília, do roxo-escuro da noite ao amarelo do sol. Os valores de tela (HEX), impressão (CMYK) e Pantone estão nas notas de cada token.

Tudo que não está na Central da Marca foi derivado para a interface e está marcado como "Derivado" na nota do token: neutros (`surface`, `line`, `ink`), estados (`success`, `danger`) e o tema escuro.

## Cores

| Token | HEX | Papel |
| --- | --- | --- |
| `roxo-escuro` | #43054e | Identidade principal, fundos de capa, títulos |
| `roxo` | #662c92 | Blocos, botão primário (`primary`) |
| `lilas` | #bf0087 | Destaque e links (`accent`); cor preferida da marca |
| `magenta` | #ec0089 | Formas, ícones, foco; texto só a partir de 24px |
| `amarelo` | #fde100 | Faixas de destaque com texto `on-highlight` |

Regras de contraste (WCAG 2.1 AA, exigência do DermaCRM):

* Texto normal sobre branco: `ink`, `ink-muted`, `roxo-escuro`, `roxo` ou `lilas`.
* `magenta` tem 4,3:1 sobre branco: serve para texto grande, ícones e o anel de foco, nunca para texto de corpo.
* `amarelo` nunca é cor de texto sobre fundo claro. Como fundo, leva texto `roxo-escuro` (11,6:1).
* Sobre `roxo-escuro`, use texto branco, `amarelo` ou `accent` do tema escuro.
* Estados nunca dependem só da cor: `success` e `danger` vêm sempre com ícone ou palavra.

## Proporção de uso

Fundo claro na maior parte da interface. As cores da marca aparecem em blocos grandes e poucos: uma capa em `roxo-escuro`, um número em `lilas`, uma faixa em `amarelo`. Em uma mesma tela, no máximo duas cores da marca além dos neutros. Nada de degradê entre as cores: a marca não define gradientes.

## Tipografia

A fonte institucional do CEUB é a DT Jakob, de licença exclusiva (adquirida pelo CEUB em outubro de 2020, distribuída em .zip na Central da Marca). Este sistema declara `DT Jakob` primeiro: quem tiver a fonte instalada vê a original. Sem ela, entra a Plus Jakarta Sans (Google Fonts), substituta de desenho geométrico parecido. Para material oficial impresso, baixe a DT Jakob na Central da Marca.

Escala: `display` 56, `h1` 40, `h2` 28, `h3` 20, `body` 16, `small` 14, `label` 12 (caixa alta, espaçado). Ênfase por peso ou cor, não por um tamanho novo.

## Forma

Cantos arredondados (`radius-md` em botões e cartões, `radius-lg` em blocos de destaque), ecoando o lettering de formas abertas da marca. Espaçamento em múltiplos de 4px (`space-1` a `space-16`). Sem sombras pesadas: separação por `line` ou por `surface-alt`.

## Logo

Os arquivos oficiais do logo ainda não estão neste sistema: o download direto da Central da Marca foi bloqueado. Baixe na Central da Marca e envie para o grupo Logos:

* Positiva colorida lilás (preferida) e magenta, para fundo branco ou colorido claro.
* Negativa colorida lilás e magenta, para `roxo-escuro` e outros fundos escuros.
* Monocromáticas chapada e em retícula, para impressão de uma cor.

Regras da marca: usar só os arquivos oficiais. Não distorcer, não alterar a cor, não aplicar efeitos, não colocar em box, não usar como marca d'água, não rotacionar, não aproximar elementos e não aplicar sobre fundo complexo. O "elemento flexível" (as duas letras abertas do lettering) pode extrapolar o layout, mas faz parte do logo: não é redesenhado à mão. Até os arquivos chegarem, o nome aparece só em texto, sem imitar o logo.

## Voz

Português claro, frases curtas, termo técnico explicado na primeira vez que aparece. Sem travessão nem hífen como pontuação. Números com vírgula decimal (1,5 h) e unidade separada por espaço.

## Como usar

* Interface do DermaCRM: tema claro por padrão; `primary` para a ação principal, `accent` para destaque, `focus-ring` em todo elemento focável.
* Apresentações: slides de abertura e de seção em `roxo-escuro` com texto branco e um detalhe em `amarelo`; slides de conteúdo em `surface` com títulos `roxo-escuro` e números em `lilas`.
* Ao trocar para a marca própria do DermaCRM, altere só os valores de `roxo-escuro`, `roxo`, `lilas`, `magenta` e `amarelo`, ou aponte `primary`, `accent` e `highlight` para os novos tokens.
