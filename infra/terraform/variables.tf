variable "regiao" {
  description = "Região da AWS. Os dados ficam no Brasil."
  type        = string
  default     = "sa-east-1"
}

variable "ambiente" {
  description = "homologacao ou producao."
  type        = string

  validation {
    condition     = contains(["homologacao", "producao"], var.ambiente)
    error_message = "ambiente deve ser homologacao ou producao."
  }
}

variable "dominio" {
  description = "Domínio do sistema (ex.: dermacrm.exemplo.com.br). A SPA e a API respondem nele."
  type        = string
}

variable "zona_route53_id" {
  description = "Id da zona hospedada do domínio no Route 53 (a zona já existe; o registro do domínio é manual)."
  type        = string
}

variable "tag_imagem_api" {
  description = "Tag da imagem da API no ECR (o deploy usa o SHA do commit; o repositório é imutável)."
  type        = string
}

variable "tarefas_minimas" {
  type    = number
  default = 2
}

variable "tarefas_maximas" {
  type    = number
  default = 6
}

variable "cpu_tarefa" {
  type    = number
  default = 1024
}

variable "memoria_tarefa" {
  type    = number
  default = 2048
}

variable "classe_banco" {
  type    = string
  default = "db.t4g.medium"
}

variable "classe_redis" {
  type    = string
  default = "cache.t4g.small"
}

variable "classe_mq" {
  type    = string
  default = "mq.m5.large"
}

variable "retencao_backup_dias" {
  description = "Retenção dos backups do RDS (seção 8 do documento: 35 dias)."
  type        = number
  default     = 35
}

variable "protecao_contra_exclusao" {
  description = "Liga a proteção contra exclusão do banco. Deixe true em produção."
  type        = bool
  default     = true
}
