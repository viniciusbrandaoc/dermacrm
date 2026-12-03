# Runbook: rotação de segredos

Quando rotacionar: suspeita de vazamento, saída de alguém que conhecia os segredos, ou a cada 90 dias na hospedagem. Segredo nunca vai para o repositório, para o front nem para o chat; `.env*` não se lê nem se imprime em log.

## Onde os segredos moram

| Ambiente | Onde |
|---|---|
| Local e testes | Padrões do `docker-compose.yml` e chaves geradas na subida (só local, demo e teste) |
| Hospedagem | `infra/docker/.env.prod`, gerado por `infra/docker/gerar-segredos.sh`, permissão 600, fora do git |
| Alvo AWS | AWS Secrets Manager (senhas do banco, Redis e RabbitMQ geradas; chaves JWT e de cifra preenchidas à mão) |

## O que cada segredo faz e o efeito de trocá-lo

| Segredo | Efeito da troca |
|---|---|
| `JWT_CHAVE_PRIVADA` e `JWT_CHAVE_PUBLICA` | Todos os tokens emitidos deixam de valer: todo mundo precisa entrar de novo. Sem perda de dado |
| `DEMO_SENHA` | Os usuários do seed passam a ter a senha nova, **só se o banco for recriado**. O seed não troca a senha de usuários que já existem; para uma instalação em uso, troque a senha de cada usuário pela tela de Usuários ou recrie o banco da demo |
| `DB_PASSWORD`, `REDIS_PASSWORD`, `RABBITMQ_PASSWORD`, `S3_SECRET_KEY` | Trocar só no `.env.prod` quebra a conexão: o serviço guarda a senha antiga no volume. Troque também dentro do serviço (veja abaixo) |
| `CHAVE_CIFRA` e `CHAVE_HASH` | **Não troque com dados.** O CPF está cifrado com a chave e o hash de busca depende da outra. Trocar sem recifrar torna os CPFs ilegíveis e a busca por CPF cega. Exige migração de recifragem (fora do escopo desta entrega) |
| Token do webhook de pagamento (`WEBHOOK_PAGAMENTOS_TOKEN`) | O gateway precisa do token novo; até lá os avisos de pagamento recebem 401 |

## Rotacionar na hospedagem com o `gerar-segredos.sh`

Este caminho recria tudo, inclusive senhas de banco, e serve para uma instalação nova ou para uma demo sem dado que se queira manter.

1. Faça backup se houver algo a guardar (`backup-e-restauracao.md`).
2. Derrube: `make prod-down`.
3. Remova o arquivo antigo (o script se recusa a sobrescrever): `rm infra/docker/.env.prod`.
4. Se as senhas de banco, Redis, RabbitMQ ou S3 mudam, os volumes antigos têm as senhas velhas. Para uma demo sem dado, apague os volumes: `docker compose -f infra/docker/docker-compose.prod.yml down -v`. **Isso apaga banco, fotos e certificados.**
5. Gere de novo: `infra/docker/gerar-segredos.sh dermacrm.exemplo.com.br` (ou com `""` e `http://IP`). O script mostra a nova senha da demo **uma única vez**: anote e entregue por fora do repositório.
6. Suba: `make prod-up`.
7. Valide: `curl -i http://localhost/api/v1/sistema/info` e uma entrada com um usuário da demo.
8. Entregue a nova senha a quem avalia e invalide a antiga.

## Rotacionar sem recriar os volumes (com dado a manter)

1. Troque só o que precisa no `.env.prod`, editando o arquivo com um editor, sem imprimir no terminal.
2. Para a chave JWT: gere outro par (`openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048`, Base64 em uma linha sem os marcadores) e substitua as duas variáveis juntas.
3. Para senha do Postgres: altere dentro do banco antes de reiniciar (`ALTER USER dermacrm PASSWORD '...'` com `psql` no contêiner) e depois atualize `DB_PASSWORD`.
4. Reinicie o que muda: `docker compose -f infra/docker/docker-compose.prod.yml --env-file infra/docker/.env.prod up -d`. Os contêineres cujas variáveis mudaram são recriados.
5. Valide como acima.

## Depois de rotacionar

* Confirme que o antigo não está em nenhum lugar: histórico do terminal, chat, e-mail, anotações.
* Se o segredo chegou a um commit, rotacione de qualquer jeito e avise o dono: o histórico do git guarda para sempre. O gitleaks do CI existe para pegar isso antes.
* Registre a data e o motivo no diário (`docs/engenharia-ia/diario.md`), sem o valor.
