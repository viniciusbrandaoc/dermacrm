output "url" {
  value = "https://${var.dominio}"
}

output "ecr_api" {
  description = "Repositório da imagem da API."
  value       = module.aplicacao.ecr_api_url
}

output "cluster_ecs" {
  value = module.aplicacao.cluster_nome
}

output "servico_api" {
  value = module.aplicacao.servico_nome
}

output "bucket_spa" {
  description = "Destino do aws s3 sync do build do frontend."
  value       = module.armazenamento.bucket_spa_nome
}

output "distribuicao_cloudfront" {
  description = "Id da distribuição, para invalidar o cache após publicar o frontend."
  value       = module.entrega.distribuicao_id
}

output "segredos_a_preencher" {
  description = "Segredos criados vazios: preencher uma vez, fora do terraform."
  value       = module.aplicacao.segredos_a_preencher
}
