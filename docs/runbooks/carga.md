# Runbook: teste de carga

Meta: p95 abaixo de 300 ms em login, lista de pacientes e agenda da semana (documento de arquitetura, seção 8). O script é `infra/carga/carga.js` e usa só o seed fictício.

## Como rodar

1. Instale o [k6](https://grafana.com/docs/k6/latest/set-up/install-k6/).
2. Suba o sistema com o seed demo: `make up`.
3. Opcional, para ver as curvas ao vivo: `make observabilidade` e abra o Grafana em `http://localhost:3000` (usuário `admin`, senha `dermacrm_local`, só local).
4. `make carga`. Para outro endereço: `BASE_URL=https://homologacao.exemplo make carga`.

O cenário sobe a 20 usuários virtuais por cerca de 2 minutos. O login é feito no `setup` porque a API limita tentativas por minuto; o token é reaproveitado. Se o limite atrapalhar, suba a API com `LIMITE_LOGIN` maior (o CI do e2e usa 60).

## Resultado

O k6 termina com código diferente de zero se algum limite for violado: p95 acima de 300 ms por endpoint ou mais de 1% de falhas. Registre o resultado em `docs/engenharia-ia/metricas.md`.

## Nunca

Não rode contra produção nem com dados reais. Em homologação, avise antes.
