terraform {
  required_version = ">= 1.9"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.0"
    }
    random = {
      source  = "hashicorp/random"
      version = "~> 3.6"
    }
  }

  # Estado remoto: configure na inicialização (terraform init -backend-config=...), sem valores aqui.
  backend "s3" {}
}

provider "aws" {
  region = var.regiao

  default_tags {
    tags = {
      Projeto  = "dermacrm"
      Ambiente = var.ambiente
    }
  }
}

# O CloudFront só aceita certificados ACM da região us-east-1.
provider "aws" {
  alias  = "us_east_1"
  region = "us-east-1"

  default_tags {
    tags = {
      Projeto  = "dermacrm"
      Ambiente = var.ambiente
    }
  }
}
