variable "prefixo" {
  type = string
}

variable "dominio" {
  type = string
}

variable "ambiente" {
  type = string
}

data "aws_caller_identity" "atual" {}

locals {
  sufixo = data.aws_caller_identity.atual.account_id
}

# Fotos e laudos: bucket privado, versionado, criptografado, só por URL assinada de 5 minutos.
resource "aws_s3_bucket" "fotos" {
  bucket = "${var.prefixo}-arquivos-${local.sufixo}"
}

resource "aws_s3_bucket_public_access_block" "fotos" {
  bucket                  = aws_s3_bucket.fotos.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_versioning" "fotos" {
  bucket = aws_s3_bucket.fotos.id

  versioning_configuration {
    status = "Enabled"
  }
}

resource "aws_s3_bucket_server_side_encryption_configuration" "fotos" {
  bucket = aws_s3_bucket.fotos.id

  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm = "aws:kms"
    }
    bucket_key_enabled = true
  }
}

resource "aws_s3_bucket_ownership_controls" "fotos" {
  bucket = aws_s3_bucket.fotos.id

  rule {
    object_ownership = "BucketOwnerEnforced"
  }
}

# O navegador abre a URL assinada diretamente no S3: libera só a origem do sistema.
resource "aws_s3_bucket_cors_configuration" "fotos" {
  bucket = aws_s3_bucket.fotos.id

  cors_rule {
    allowed_methods = ["GET", "PUT"]
    allowed_origins = ["https://${var.dominio}"]
    allowed_headers = ["*"]
    max_age_seconds = 300
  }
}

resource "aws_s3_bucket_policy" "fotos_so_tls" {
  bucket = aws_s3_bucket.fotos.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Sid       = "NegarSemTLS"
      Effect    = "Deny"
      Principal = "*"
      Action    = "s3:*"
      Resource  = [aws_s3_bucket.fotos.arn, "${aws_s3_bucket.fotos.arn}/*"]
      Condition = { Bool = { "aws:SecureTransport" = "false" } }
    }]
  })
}

# SPA: bucket privado lido só pelo CloudFront (a política fica no módulo entrega).
resource "aws_s3_bucket" "spa" {
  bucket = "${var.prefixo}-spa-${local.sufixo}"
}

resource "aws_s3_bucket_public_access_block" "spa" {
  bucket                  = aws_s3_bucket.spa.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_server_side_encryption_configuration" "spa" {
  bucket = aws_s3_bucket.spa.id

  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm = "AES256"
    }
  }
}

output "bucket_fotos_arn" {
  value = aws_s3_bucket.fotos.arn
}

output "bucket_fotos_nome" {
  value = aws_s3_bucket.fotos.id
}

output "bucket_spa_nome" {
  value = aws_s3_bucket.spa.id
}

output "bucket_spa_arn" {
  value = aws_s3_bucket.spa.arn
}

output "bucket_spa_dominio_regional" {
  value = aws_s3_bucket.spa.bucket_regional_domain_name
}
