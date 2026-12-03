variable "prefixo" { type = string }
variable "ambiente" { type = string }
variable "regiao" { type = string }
variable "dominio" { type = string }
variable "zona_route53_id" { type = string }
variable "vpc_id" { type = string }
variable "subnets_publicas" { type = list(string) }
variable "subnets_privadas" { type = list(string) }
variable "sg_alb_id" { type = string }
variable "sg_aplicacao_id" { type = string }
variable "tag_imagem_api" { type = string }
variable "tarefas_minimas" { type = number }
variable "tarefas_maximas" { type = number }
variable "cpu_tarefa" { type = number }
variable "memoria_tarefa" { type = number }
variable "bucket_fotos_arn" { type = string }
variable "bucket_fotos_nome" { type = string }
variable "banco_endereco" { type = string }
variable "banco_segredo_arn" { type = string }
variable "redis_endereco" { type = string }
variable "redis_segredo_arn" { type = string }
variable "rabbit_host" { type = string }
variable "rabbit_usuario" { type = string }
variable "rabbit_segredo_arn" { type = string }

locals {
  dominio_origem = "origem.${var.dominio}"

  # Segredos da aplicação criados vazios; uma pessoa preenche uma vez (aws secretsmanager put-secret-value).
  segredos_da_aplicacao = toset(["JWT_CHAVE_PRIVADA", "JWT_CHAVE_PUBLICA", "CHAVE_CIFRA", "CHAVE_HASH"])
}

resource "aws_ecr_repository" "api" {
  name                 = "${var.prefixo}-api"
  image_tag_mutability = "IMMUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}

resource "aws_ecr_lifecycle_policy" "api" {
  repository = aws_ecr_repository.api.name
  policy = jsonencode({
    rules = [{
      rulePriority = 1
      description  = "Mantém as 30 últimas imagens"
      selection    = { tagStatus = "any", countType = "imageCountMoreThan", countNumber = 30 }
      action       = { type = "expire" }
    }]
  })
}

resource "aws_cloudwatch_log_group" "api" {
  name              = "/dermacrm/${var.ambiente}/api"
  retention_in_days = 90
}

resource "aws_secretsmanager_secret" "aplicacao" {
  for_each                = local.segredos_da_aplicacao
  name                    = "${var.prefixo}/${each.key}"
  recovery_window_in_days = 7
}

# Perfis de execução: a execução lê os segredos; a tarefa só acessa o bucket de fotos.
data "aws_iam_policy_document" "ecs_assume" {
  statement {
    actions = ["sts:AssumeRole"]

    principals {
      type        = "Service"
      identifiers = ["ecs-tasks.amazonaws.com"]
    }
  }
}

resource "aws_iam_role" "execucao" {
  name               = "${var.prefixo}-ecs-execucao"
  assume_role_policy = data.aws_iam_policy_document.ecs_assume.json
}

resource "aws_iam_role_policy_attachment" "execucao" {
  role       = aws_iam_role.execucao.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy"
}

resource "aws_iam_role_policy" "execucao_segredos" {
  name = "segredos"
  role = aws_iam_role.execucao.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect = "Allow"
      Action = ["secretsmanager:GetSecretValue"]
      Resource = concat(
        [var.banco_segredo_arn, var.redis_segredo_arn, var.rabbit_segredo_arn],
        [for s in aws_secretsmanager_secret.aplicacao : s.arn],
      )
    }]
  })
}

resource "aws_iam_role" "tarefa" {
  name               = "${var.prefixo}-ecs-tarefa"
  assume_role_policy = data.aws_iam_policy_document.ecs_assume.json
}

resource "aws_iam_role_policy" "tarefa_fotos" {
  name = "fotos"
  role = aws_iam_role.tarefa.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect   = "Allow"
        Action   = ["s3:GetObject", "s3:PutObject", "s3:DeleteObject"]
        Resource = "${var.bucket_fotos_arn}/*"
      },
      {
        Effect   = "Allow"
        Action   = ["s3:ListBucket"]
        Resource = var.bucket_fotos_arn
      },
    ]
  })
}

resource "aws_ecs_cluster" "principal" {
  name = var.prefixo

  setting {
    name  = "containerInsights"
    value = "enabled"
  }
}

resource "aws_ecs_task_definition" "api" {
  family                   = "${var.prefixo}-api"
  requires_compatibilities = ["FARGATE"]
  network_mode             = "awsvpc"
  cpu                      = var.cpu_tarefa
  memory                   = var.memoria_tarefa
  execution_role_arn       = aws_iam_role.execucao.arn
  task_role_arn            = aws_iam_role.tarefa.arn

  container_definitions = jsonencode([{
    name      = "api"
    image     = "${aws_ecr_repository.api.repository_url}:${var.tag_imagem_api}"
    essential = true
    portMappings = [
      { containerPort = 8080, protocol = "tcp" },
      { containerPort = 9090, protocol = "tcp" },
    ]
    environment = [
      { name = "DERMACRM_AMBIENTE", value = var.ambiente },
      { name = "DB_URL", value = "jdbc:postgresql://${var.banco_endereco}:5432/dermacrm?sslmode=require" },
      { name = "REDIS_HOST", value = var.redis_endereco },
      { name = "SPRING_DATA_REDIS_SSL_ENABLED", value = "true" },
      { name = "RABBITMQ_HOST", value = var.rabbit_host },
      { name = "RABBITMQ_PORT", value = "5671" },
      { name = "RABBITMQ_USER", value = var.rabbit_usuario },
      { name = "SPRING_RABBITMQ_SSL_ENABLED", value = "true" },
      { name = "S3_BUCKET", value = var.bucket_fotos_nome },
      { name = "S3_REGIAO", value = var.regiao },
      { name = "URL_FRONTEND", value = "https://${var.dominio}" },
      { name = "CORS_ORIGENS", value = "https://${var.dominio}" },
      { name = "MANAGEMENT_PORT", value = "9090" },
    ]
    secrets = concat(
      [
        { name = "DB_USER", valueFrom = "${var.banco_segredo_arn}:username::" },
        { name = "DB_PASSWORD", valueFrom = "${var.banco_segredo_arn}:password::" },
        { name = "REDIS_PASSWORD", valueFrom = var.redis_segredo_arn },
        { name = "RABBITMQ_PASSWORD", valueFrom = var.rabbit_segredo_arn },
      ],
      [for k, s in aws_secretsmanager_secret.aplicacao : { name = k, valueFrom = s.arn }],
    )
    logConfiguration = {
      logDriver = "awslogs"
      options = {
        awslogs-group         = aws_cloudwatch_log_group.api.name
        awslogs-region        = var.regiao
        awslogs-stream-prefix = "api"
      }
    }
    readonlyRootFilesystem = false
  }])
}

resource "aws_lb" "principal" {
  name                       = var.prefixo
  load_balancer_type         = "application"
  security_groups            = [var.sg_alb_id]
  subnets                    = var.subnets_publicas
  drop_invalid_header_fields = true
  idle_timeout               = 60
}

resource "aws_lb_target_group" "api" {
  name                 = "${var.prefixo}-api"
  port                 = 8080
  protocol             = "HTTP"
  vpc_id               = var.vpc_id
  target_type          = "ip"
  deregistration_delay = 60

  # Readiness checa PostgreSQL, Redis e RabbitMQ, e fica na porta de gestão (seção 8.2).
  health_check {
    path                = "/actuator/health/readiness"
    port                = "9090"
    interval            = 30
    healthy_threshold   = 2
    unhealthy_threshold = 3
    matcher             = "200"
  }
}

resource "aws_acm_certificate" "origem" {
  domain_name       = local.dominio_origem
  validation_method = "DNS"

  lifecycle {
    create_before_destroy = true
  }
}

resource "aws_route53_record" "validacao_origem" {
  for_each = {
    for o in aws_acm_certificate.origem.domain_validation_options : o.domain_name => o
  }

  zone_id = var.zona_route53_id
  name    = each.value.resource_record_name
  type    = each.value.resource_record_type
  records = [each.value.resource_record_value]
  ttl     = 60
}

resource "aws_acm_certificate_validation" "origem" {
  certificate_arn         = aws_acm_certificate.origem.arn
  validation_record_fqdns = [for r in aws_route53_record.validacao_origem : r.fqdn]
}

resource "aws_lb_listener" "https" {
  load_balancer_arn = aws_lb.principal.arn
  port              = 443
  protocol          = "HTTPS"
  ssl_policy        = "ELBSecurityPolicy-TLS13-1-2-2021-06"
  certificate_arn   = aws_acm_certificate_validation.origem.certificate_arn

  default_action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.api.arn
  }
}

resource "aws_route53_record" "origem" {
  zone_id = var.zona_route53_id
  name    = local.dominio_origem
  type    = "A"

  alias {
    name                   = aws_lb.principal.dns_name
    zone_id                = aws_lb.principal.zone_id
    evaluate_target_health = true
  }
}

resource "aws_ecs_service" "api" {
  name                              = "${var.prefixo}-api"
  cluster                           = aws_ecs_cluster.principal.id
  task_definition                   = aws_ecs_task_definition.api.arn
  desired_count                     = var.tarefas_minimas
  launch_type                       = "FARGATE"
  health_check_grace_period_seconds = 120

  deployment_circuit_breaker {
    enable   = true
    rollback = true
  }

  network_configuration {
    subnets          = var.subnets_privadas
    security_groups  = [var.sg_aplicacao_id]
    assign_public_ip = false
  }

  load_balancer {
    target_group_arn = aws_lb_target_group.api.arn
    container_name   = "api"
    container_port   = 8080
  }

  # O autoscaling e o deploy mexem na contagem; o terraform não deve desfazer.
  lifecycle {
    ignore_changes = [desired_count]
  }

  depends_on = [aws_lb_listener.https]
}

resource "aws_appautoscaling_target" "api" {
  service_namespace  = "ecs"
  resource_id        = "service/${aws_ecs_cluster.principal.name}/${aws_ecs_service.api.name}"
  scalable_dimension = "ecs:service:DesiredCount"
  min_capacity       = var.tarefas_minimas
  max_capacity       = var.tarefas_maximas
}

resource "aws_appautoscaling_policy" "cpu" {
  name               = "${var.prefixo}-cpu-70"
  policy_type        = "TargetTrackingScaling"
  service_namespace  = aws_appautoscaling_target.api.service_namespace
  resource_id        = aws_appautoscaling_target.api.resource_id
  scalable_dimension = aws_appautoscaling_target.api.scalable_dimension

  target_tracking_scaling_policy_configuration {
    target_value       = 70
    scale_in_cooldown  = 300
    scale_out_cooldown = 60

    predefined_metric_specification {
      predefined_metric_type = "ECSServiceAverageCPUUtilization"
    }
  }
}

# Alarmes da seção 8.3 que dependem só de métricas da AWS (os de aplicação vêm do Prometheus).
resource "aws_cloudwatch_metric_alarm" "alb_5xx" {
  alarm_name          = "${var.prefixo}-alb-5xx"
  comparison_operator = "GreaterThanThreshold"
  threshold           = 2
  evaluation_periods  = 5
  datapoints_to_alarm = 5
  treat_missing_data  = "notBreaching"
  alarm_description   = "5xx acima de 2% por 5 minutos"

  metric_query {
    id          = "taxa"
    expression  = "100 * erros / MAX([erros, total])"
    label       = "Taxa de 5xx"
    return_data = true
  }

  metric_query {
    id = "erros"
    metric {
      namespace   = "AWS/ApplicationELB"
      metric_name = "HTTPCode_Target_5XX_Count"
      period      = 60
      stat        = "Sum"
      dimensions  = { LoadBalancer = aws_lb.principal.arn_suffix }
    }
  }

  metric_query {
    id = "total"
    metric {
      namespace   = "AWS/ApplicationELB"
      metric_name = "RequestCount"
      period      = 60
      stat        = "Sum"
      dimensions  = { LoadBalancer = aws_lb.principal.arn_suffix }
    }
  }
}

resource "aws_cloudwatch_metric_alarm" "alb_p95" {
  alarm_name          = "${var.prefixo}-alb-p95"
  namespace           = "AWS/ApplicationELB"
  metric_name         = "TargetResponseTime"
  extended_statistic  = "p95"
  period              = 60
  comparison_operator = "GreaterThanThreshold"
  threshold           = 0.8
  evaluation_periods  = 10
  datapoints_to_alarm = 10
  treat_missing_data  = "notBreaching"
  alarm_description   = "p95 acima de 800 ms por 10 minutos"
  dimensions          = { LoadBalancer = aws_lb.principal.arn_suffix }
}

resource "aws_cloudwatch_metric_alarm" "ecs" {
  for_each = {
    CPUUtilization    = "CPU do serviço acima de 80%"
    MemoryUtilization = "Memória do serviço acima de 80%"
  }

  alarm_name          = "${var.prefixo}-ecs-${lower(each.key)}"
  namespace           = "AWS/ECS"
  metric_name         = each.key
  statistic           = "Average"
  period              = 60
  comparison_operator = "GreaterThanThreshold"
  threshold           = 80
  evaluation_periods  = 5
  datapoints_to_alarm = 5
  alarm_description   = each.value
  dimensions = {
    ClusterName = aws_ecs_cluster.principal.name
    ServiceName = aws_ecs_service.api.name
  }
}

output "ecr_api_url" {
  value = aws_ecr_repository.api.repository_url
}

output "cluster_nome" {
  value = aws_ecs_cluster.principal.name
}

output "servico_nome" {
  value = aws_ecs_service.api.name
}

output "dominio_origem_api" {
  value = local.dominio_origem
}

output "segredos_a_preencher" {
  value = [for s in aws_secretsmanager_secret.aplicacao : s.name]
}
