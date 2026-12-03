---
name: seguranca-lgpd
description: Regras e checklist de segurança e LGPD do DermaCRM (RBAC com @PreAuthorize, filtro por clínica, JWT RS256 e refresh com rotação, TOTP, bloqueio, CPF cifrado com hash de busca, auditoria e log_acesso, upload e fotos, logs mascarados, OWASP). Use ao tocar autenticação, permissão, dado pessoal ou clínico, upload, foto, pagamento, webhook ou configuração de segurança.
---

# Segurança e LGPD no DermaCRM

Base: seções 6.1 a 6.4 do documento. Dado de saúde é dado sensível (LGPD art. 5º II e art. 11).

## Autorização
* Todo endpoint tem `@PreAuthorize` com permissão nomeada (`hasAuthority('PACIENTE_LER')`), nunca só "autenticado". Endpoint sem anotação falha no teste `EndpointsProtegidosTest`.
* Permissões por perfil ficam num lugar só (`Permissoes` em `compartilhado.seguranca`).
* `clinica_id` vem sempre do token (`UsuarioAtual.clinicaId()`), nunca do corpo, query ou path.
* Filtro por clínica central: entidades da clínica estendem `EntidadeDaClinica`; o filtro Hibernate `filtroClinica` é ligado em toda requisição autenticada. Busca por id de outra clínica devolve 404 (não revela que existe).

## Autenticação
JWT RS256 de 15 min (chave privada só no servidor, via variável de ambiente ou arquivo fora do repo; em dev é gerada na subida). Refresh opaco de 7 dias em cookie `HttpOnly; Secure; SameSite=Strict; Path=/api/v1/auth`, guardado como hash, com rotação a cada uso; reuso de refresh já trocado revoga a família inteira. Logout revoga o refresh e põe o `jti` do acesso na lista de revogados do Redis até expirar. BCrypt. TOTP obrigatório para ADMINISTRADOR e DERMATOLOGISTA. 5 falhas bloqueiam a conta por 15 min (423). Resposta de login não revela se o email existe. Bucket4j (`LimiteDeRequisicoes`): mais rígido em login e recuperação de senha (429).

## Dados
* CPF: AES-GCM na aplicação (`cpf_cifrado`) + HMAC-SHA256 para busca (`cpf_hash`). Chaves por variável de ambiente.
* Prontuário: nunca apagado (exclusão lógica), `@Audited`, e toda leitura ou alteração grava `log_acesso` (usuário, paciente, recurso, ação, IP, data).
* Nunca em cache compartilhado: prontuário e fotos.
* Seed e testes só com dados fictícios. Nunca foto real de pele.

## Arquivos
Foto clínica: só JPEG ou PNG até 20 MB, conferida pelos bytes, com limite de megapixels e no máximo 2 decodificações simultâneas. A API recodifica a imagem do zero (descarta EXIF, GPS e miniatura embutida) antes de gravar; o upload não vai direto ao bucket (ADR 008). Bucket privado, URL assinada de 5 min, chave `clinicas/<clinica>/pacientes/<paciente>/fotos/<id>`. Laudo é PDF enviado com o mesmo cuidado; receita e atestado são gerados pelo servidor (ADR 009). Termo assinado guarda nome, aceite, data e o IP visto pelo servidor, validado.

## Logs
Sem dado clínico. CPF, telefone e email com `Mascara`. Nunca logar token, senha, segredo de TOTP, corpo de requisição de prontuário, nem a mensagem de exceção de envio (pode trazer telefone ou email).

## Webhooks
O webhook de pagamento não tem usuário: autentica pelo cabeçalho `X-Webhook-Token`, comparado em tempo constante (hash de ambos). Sem token configurado fora de `local` e `demo` ele fica fechado (401). Idempotente pelo id do evento; roda no tenant da cobrança achada pelo id externo. Pagamento só vira pago por aqui, nunca pela tela. Simulações só nos perfis `local` e `demo` (`GuardaDePerfisLocaisTest`).

## Ambientes
* TOTP desligável só com `dermacrm.seguranca.totp-obrigatorio=false` no perfil `demo` (ADR 011); outros perfis exigem. Com ele desligado a senha é a única proteção: a hospedagem usa só o seed fictício e a senha vem de `gerar-segredos.sh` (`DEMO_SENHA`), nunca a do README. A API em `prod` recusa a senha padrão e segredo vazio.
* Atrás de túnel (`ATRAS_DE_CLOUDFLARE=true`) o IP do limite de tentativas vem de `CF-Connecting-IP`, aceito só da rede privada do Docker.
* Cabeçalhos (CSP, HSTS, `nosniff`, `X-Frame-Options`) saem do Caddy na hospedagem. Actuator negado na porta de tráfego; métricas na porta 9090 interna.
* Painel: cada indicador exige a própria permissão (`PAINEL_*`); receita só para administrador e financeiro.

## Auditoria e LGPD
Auditoria por fase, com os achados corrigidos, em `docs/seguranca/owasp-top10.md`. Direitos do titular (exportação, correção, anonimização) estão no módulo `lgpd` (fase 8, migration V13): exportação do titular, pedidos do titular com atendimento e recusa, relatório do DPO (`/api/v1/lgpd/relatorio-dpo`), limpeza de arquivos órfãos e anonimização agendada de leads.

## Checklist do PR (OWASP Top 10)
- [ ] Todo endpoint novo com `@PreAuthorize` e teste por perfil, inclusive negado (403).
- [ ] Teste de isolamento: clínica A não lê nem altera dado da clínica B (404).
- [ ] Nenhum `clinica_id` vindo do cliente.
- [ ] Entrada validada (Bean Validation) e consultas parametrizadas (sem concatenar SQL).
- [ ] Nenhum dado sensível em log, mensagem de erro ou resposta além do necessário.
- [ ] Segredo só em variável de ambiente; nada no repo (gitleaks no CI).
- [ ] Upload validado pelo tipo real e tamanho.
- [ ] Leitura de dado clínico grava `log_acesso`.
- [ ] Webhook com assinatura e idempotência.
- [ ] Dependências sem CVE alta (OWASP Dependency Check e npm audit).
- [ ] Cabeçalhos de segurança e CORS por ambiente.
- [ ] Exportação, correção e anonimização (direitos do titular) quando o PR mexer em dado pessoal.
