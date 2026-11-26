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
JWT RS256 de 15 min (chave privada só no servidor, via variável de ambiente ou arquivo fora do repo; em dev é gerada na subida). Refresh opaco de 7 dias em cookie `HttpOnly; Secure; SameSite=Strict; Path=/api/v1/auth`, guardado como hash, com rotação a cada uso; reuso de refresh já trocado revoga a família inteira. Logout revoga o refresh e põe o `jti` do acesso na lista de revogados do Redis até expirar. BCrypt. TOTP obrigatório para ADMINISTRADOR e DERMATOLOGISTA. 5 falhas bloqueiam a conta por 15 min (423). Resposta de login não revela se o email existe. Bucket4j com Redis: mais rígido em login e recuperação de senha (429).

## Dados
* CPF: AES-GCM na aplicação (`cpf_cifrado`) + HMAC-SHA256 para busca (`cpf_hash`). Chaves por variável de ambiente.
* Prontuário: nunca apagado (exclusão lógica), `@Audited`, e toda leitura ou alteração grava `log_acesso` (usuário, paciente, recurso, ação, IP, data).
* Nunca em cache compartilhado: prontuário e fotos.
* Seed e testes só com dados fictícios. Nunca foto real de pele.

## Arquivos
Só JPEG, PNG, HEIC e PDF, conferidos pelo tipo real (bytes mágicos), até 20 MB. Bucket privado, URL assinada de 5 min, sem EXIF (removido no `FotoEnviada`). Uso em divulgação só com termo de imagem assinado.

## Logs
Sem dado clínico. CPF, telefone e email com `Mascara`. Nunca logar token, senha, segredo de TOTP, corpo de requisição de prontuário.

## Webhooks
Assinatura validada antes de ler o conteúdo; comparação em tempo constante; idempotente pelo id do evento do fornecedor.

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
