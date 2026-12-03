# ADR 010: Paleta CEUB e fonte Plus Jakarta Sans no lugar da DT Jakob

* Status: aceito
* Data: 2026-12-03
* Relaciona: `docs/design-system/README.md` e `tokens.json`; seção 4.1 do documento (frontend), sem divergir dela

## Contexto
O projeto é acadêmico e a identidade visual do CEUB é obrigatória enquanto ele durar. A marca define a paleta e uma fonte institucional, a DT Jakob, de licença exclusiva do CEUB, distribuída só pela Central da Marca. Essa licença não nos autoriza a versionar o arquivo da fonte no repositório nem a entregá-lo no build do frontend.

## Decisão
1. A interface usa a paleta CEUB, em tokens (`docs/design-system/tokens.json`, aplicados em `frontend/src/index.css` pelo tema `tema-ceub.css`): `roxo-escuro` `#43054e` como identidade, `roxo` `#662c92` no botão primário, `lilas` `#bf0087` em destaque e links, `magenta` `#ec0089` em foco e ícones, `amarelo` `#fde100` em faixas de destaque. Cores fixas nos componentes foram trocadas por tokens.
2. A fonte declarada é `'DT Jakob', 'Plus Jakarta Sans Variable', system-ui, sans-serif`. Quem tiver a DT Jakob instalada vê a original; os demais veem a Plus Jakarta Sans (licença aberta, entregue pelo pacote npm), de desenho geométrico parecido.
3. O logo é só texto, sem arquivo de marca no repositório.
4. Contraste e acessibilidade seguem o `design-system/README.md`: texto de corpo só em cores com contraste mínimo de 4,5:1, estado nunca só por cor, e o axe nos testes e2e confere.

## Alternativas
* Versionar a DT Jakob: descartada, viola a licença exclusiva.
* Inter ou fonte do sistema sem tema: descartada, perde a identidade exigida.
* Substituir a paleta por outra: fora de questão, a identidade CEUB é obrigatória.

## Consequências
A tela muda de aparência conforme a máquina tenha ou não a DT Jakob; a Plus Jakarta Sans é o que o professor e o CI veem. Para material impresso ou oficial, baixar a DT Jakob na Central da Marca. Se a licença for estendida ao projeto, basta empacotar a fonte e ela já é a primeira da lista.
