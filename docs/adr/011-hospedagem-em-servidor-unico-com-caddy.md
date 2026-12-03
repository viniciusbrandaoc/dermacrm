# ADR 011: Hospedagem em servidor único com Caddy e TOTP desligável no perfil demo

* Status: aceito
* Data: 2026-12-03
* Relaciona: seção 4.4 do documento (observação para o contexto acadêmico: uma VM com Docker Compose) e seção 7 (alvo AWS)

## Contexto
O professor precisa abrir o sistema por um link, sem instalar nada. A AWS do documento (ECS, RDS, Amazon MQ, CloudFront) custa e leva dias para validar, e o Terraform nunca foi aplicado. O documento já prevê, para a apresentação, rodar tudo numa VM com Docker Compose. Além disso, o segundo fator (TOTP) é obrigatório para médicos e administradores, e quem avalia não tem o app autenticador nem a chave da demo.

## Decisão
1. **Servidor único.** `infra/docker/docker-compose.prod.yml` sobe Caddy, API, PostgreSQL, Redis, RabbitMQ, RustFS e Mailpit numa VM. Só o Caddy publica portas (80 e 443); o resto fica na rede interna. Os volumes mantêm banco, fotos e certificados.
2. **Caddy na frente.** Entrega a SPA, repassa `/api/*` para a API e `/<bucket>/*` para o S3 (a foto é lida por URL assinada na mesma origem), obtém e renova o HTTPS sozinho e põe os cabeçalhos de segurança (CSP, HSTS, `nosniff`, `X-Frame-Options`). Sem domínio responde em HTTP na porta 80; atrás de um Cloudflare Tunnel usa o IP real de `CF-Connecting-IP` só de conexões da rede privada.
3. **Segredos gerados.** `infra/docker/gerar-segredos.sh` cria `infra/docker/.env.prod` (permissão 600, fora do git) com senhas, chaves JWT e de cifra e a senha da demo (`DEMO_SENHA`), mostrada uma única vez. O compose recusa variável vazia; a API em `prod` recusa a senha padrão da demo.
4. **TOTP desligável só na demo.** A propriedade `dermacrm.seguranca.totp-obrigatorio` vale `true` por padrão. Só o `application-demo.yml` a põe em `false` (variável `TOTP_OBRIGATORIO`), e a API registra um aviso na subida. O compose local fixa `true`; a hospedagem não define a variável, então o segundo fator fica desligado nela. Teste: `TotpDesligadoIT`.
5. **Seed fictício somente.** O perfil é `prod,demo`: a hospedagem usa dado inventado. Nunca coloque dado real nela.

## Alternativas
* AWS já na entrega: descartada por custo, prazo e por não ter conta provisionada. Continua como alvo documentado.
* Plataforma gerenciada (Render, Fly): descartada porque a stack precisa de PostgreSQL, Redis, RabbitMQ e S3 juntos.
* Nginx em vez de Caddy: exigiria cuidar do certificado à mão.
* Manter o TOTP e entregar a chave ao professor: aumenta o atrito e a chance de a avaliação falhar na porta de entrada.

## Consequências
* Servidor único é ponto único de falha, sem alta disponibilidade; o backup é por `pg_dump` e cópia do volume do bucket (`docs/runbooks/backup-e-restauracao.md`).
* Com o TOTP desligado e a senha como única proteção, o risco é aceito pela regra de só haver dado fictício. O achado alto da auditoria (senha pública com TOTP desligado) levou à senha gerada por instalação.
* O desenho lógico é o mesmo da AWS, então migrar é trocar o hospedeiro, não a aplicação.
