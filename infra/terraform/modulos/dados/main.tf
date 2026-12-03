variable "prefixo" {
  type = string
}

variable "vpc_id" {
  type = string
}

variable "subnets_privadas" {
  type = list(string)
}

variable "sg_aplicacao_id" {
  type = string
}

variable "classe_banco" {
  type = string
}

variable "classe_redis" {
  type = string
}

variable "classe_mq" {
  type = string
}

variable "retencao_backup_dias" {
  type = number
}

variable "protecao_contra_exclusao" {
  type = bool
}

resource "aws_security_group" "dados" {
  name_prefix = "${var.prefixo}-dados-"
  vpc_id      = var.vpc_id

  lifecycle {
    create_before_destroy = true
  }
}

# Cada serviço aceita só a porta dele, e só vinda das tarefas da API.
resource "aws_vpc_security_group_ingress_rule" "portas" {
  for_each = {
    postgres = 5432
    redis    = 6379
    amqps    = 5671
  }

  security_group_id            = aws_security_group.dados.id
  referenced_security_group_id = var.sg_aplicacao_id
  from_port                    = each.value
  to_port                      = each.value
  ip_protocol                  = "tcp"
  description                  = "${each.key} vindo da API"
}

# PostgreSQL 17, Multi AZ, criptografado, backup de 35 dias. A senha é gerada e guardada pelo
# próprio RDS no Secrets Manager: nunca passa pelo código nem pelo estado como texto simples.
resource "aws_db_subnet_group" "principal" {
  name       = "${var.prefixo}-banco"
  subnet_ids = var.subnets_privadas
}

resource "aws_db_instance" "principal" {
  identifier                  = "${var.prefixo}-postgres"
  engine                      = "postgres"
  engine_version              = "17"
  instance_class              = var.classe_banco
  allocated_storage           = 50
  max_allocated_storage       = 200
  storage_type                = "gp3"
  storage_encrypted           = true
  db_name                     = "dermacrm"
  username                    = "dermacrm"
  manage_master_user_password = true
  multi_az                    = true
  db_subnet_group_name        = aws_db_subnet_group.principal.name
  vpc_security_group_ids      = [aws_security_group.dados.id]
  publicly_accessible         = false
  backup_retention_period     = var.retencao_backup_dias
  backup_window               = "05:00-06:00"
  maintenance_window          = "sun:06:30-sun:07:30"
  copy_tags_to_snapshot       = true
  deletion_protection         = var.protecao_contra_exclusao
  skip_final_snapshot         = !var.protecao_contra_exclusao
  final_snapshot_identifier   = var.protecao_contra_exclusao ? "${var.prefixo}-final" : null
  performance_insights_enabled = true
  auto_minor_version_upgrade  = true
}

# Redis com criptografia em trânsito e senha (token) gerada.
resource "random_password" "redis" {
  length  = 32
  special = false
}

resource "aws_secretsmanager_secret" "redis" {
  name                    = "${var.prefixo}/redis"
  recovery_window_in_days = 7
}

resource "aws_secretsmanager_secret_version" "redis" {
  secret_id     = aws_secretsmanager_secret.redis.id
  secret_string = random_password.redis.result
}

resource "aws_elasticache_subnet_group" "principal" {
  name       = "${var.prefixo}-redis"
  subnet_ids = var.subnets_privadas
}

resource "aws_elasticache_replication_group" "principal" {
  replication_group_id       = "${var.prefixo}-redis"
  description                = "Cache e revogação de tokens do DermaCRM"
  engine                     = "redis"
  engine_version             = "7.1"
  node_type                  = var.classe_redis
  num_cache_clusters         = 2
  automatic_failover_enabled = true
  multi_az_enabled           = true
  subnet_group_name          = aws_elasticache_subnet_group.principal.name
  security_group_ids         = [aws_security_group.dados.id]
  at_rest_encryption_enabled = true
  transit_encryption_enabled = true
  auth_token                 = random_password.redis.result
}

# Amazon MQ para RabbitMQ, em cluster Multi AZ, sem acesso público.
resource "random_password" "rabbit" {
  length  = 32
  special = false
}

resource "aws_secretsmanager_secret" "rabbit" {
  name                    = "${var.prefixo}/rabbitmq"
  recovery_window_in_days = 7
}

resource "aws_secretsmanager_secret_version" "rabbit" {
  secret_id     = aws_secretsmanager_secret.rabbit.id
  secret_string = random_password.rabbit.result
}

resource "aws_mq_broker" "principal" {
  broker_name                = "${var.prefixo}-rabbit"
  engine_type                = "RabbitMQ"
  engine_version             = "3.13"
  host_instance_type         = var.classe_mq
  deployment_mode            = "CLUSTER_MULTI_AZ"
  publicly_accessible        = false
  subnet_ids                 = var.subnets_privadas
  security_groups            = [aws_security_group.dados.id]
  auto_minor_version_upgrade = true

  user {
    username = "dermacrm"
    password = random_password.rabbit.result
  }
}

output "banco_endereco" {
  value = aws_db_instance.principal.address
}

output "banco_segredo_arn" {
  description = "Segredo gerenciado pelo RDS (JSON com username e password)."
  value       = aws_db_instance.principal.master_user_secret[0].secret_arn
}

output "redis_endereco" {
  value = aws_elasticache_replication_group.principal.primary_endpoint_address
}

output "redis_segredo_arn" {
  value = aws_secretsmanager_secret.redis.arn
}

output "rabbit_host" {
  value = replace(replace(aws_mq_broker.principal.instances[0].endpoints[0], "amqps://", ""), ":5671", "")
}

output "rabbit_usuario" {
  value = "dermacrm"
}

output "rabbit_segredo_arn" {
  value = aws_secretsmanager_secret.rabbit.arn
}
