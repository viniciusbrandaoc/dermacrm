locals {
  prefixo = "dermacrm-${var.ambiente}"
}

module "rede" {
  source  = "./modulos/rede"
  prefixo = local.prefixo
}

module "dados" {
  source                   = "./modulos/dados"
  prefixo                  = local.prefixo
  vpc_id                   = module.rede.vpc_id
  subnets_privadas         = module.rede.subnets_privadas
  sg_aplicacao_id          = module.rede.sg_aplicacao_id
  classe_banco             = var.classe_banco
  classe_redis             = var.classe_redis
  classe_mq                = var.classe_mq
  retencao_backup_dias     = var.retencao_backup_dias
  protecao_contra_exclusao = var.protecao_contra_exclusao
}

module "armazenamento" {
  source   = "./modulos/armazenamento"
  prefixo  = local.prefixo
  dominio  = var.dominio
  ambiente = var.ambiente
}

module "aplicacao" {
  source = "./modulos/aplicacao"

  prefixo          = local.prefixo
  ambiente         = var.ambiente
  regiao           = var.regiao
  dominio          = var.dominio
  zona_route53_id  = var.zona_route53_id
  vpc_id           = module.rede.vpc_id
  subnets_publicas = module.rede.subnets_publicas
  subnets_privadas = module.rede.subnets_privadas
  sg_alb_id        = module.rede.sg_alb_id
  sg_aplicacao_id  = module.rede.sg_aplicacao_id
  tag_imagem_api   = var.tag_imagem_api
  tarefas_minimas  = var.tarefas_minimas
  tarefas_maximas  = var.tarefas_maximas
  cpu_tarefa       = var.cpu_tarefa
  memoria_tarefa   = var.memoria_tarefa

  bucket_fotos_arn  = module.armazenamento.bucket_fotos_arn
  bucket_fotos_nome = module.armazenamento.bucket_fotos_nome

  banco_endereco      = module.dados.banco_endereco
  banco_segredo_arn   = module.dados.banco_segredo_arn
  redis_endereco      = module.dados.redis_endereco
  redis_segredo_arn   = module.dados.redis_segredo_arn
  rabbit_host         = module.dados.rabbit_host
  rabbit_usuario      = module.dados.rabbit_usuario
  rabbit_segredo_arn  = module.dados.rabbit_segredo_arn
}

module "entrega" {
  source = "./modulos/entrega"

  providers = {
    aws           = aws
    aws.us_east_1 = aws.us_east_1
  }

  prefixo             = local.prefixo
  dominio             = var.dominio
  zona_route53_id     = var.zona_route53_id
  bucket_spa_nome     = module.armazenamento.bucket_spa_nome
  bucket_spa_arn      = module.armazenamento.bucket_spa_arn
  bucket_spa_dominio  = module.armazenamento.bucket_spa_dominio_regional
  origem_api_dominio  = module.aplicacao.dominio_origem_api
}
