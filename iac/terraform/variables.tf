variable "aws_region" {
  description = "Region principal del proyecto"
  type        = string
  default     = "us-east-2"
}

variable "replica_region" {
  description = "Region secundaria donde se copia el bucket de CVs"
  type        = string
  default     = "sa-east-1"
}

variable "environment" {
  description = "Ambiente que se despliega: dev, qa o prod"
  type        = string
  default     = "prod"

  validation {
    condition     = contains(["dev", "qa", "prod"], var.environment)
    error_message = "El ambiente debe ser dev, qa o prod."
  }
}

variable "name_prefix" {
  description = "Prefijo de los nombres de los recursos"
  type        = string
  default     = "minero"
}

variable "vpc_cidr" {
  description = "Bloque CIDR de la VPC"
  type        = string
  default     = "10.0.0.0/16"
}

variable "cpu_scale_target" {
  description = "Porcentaje de CPU a partir del cual se agrega una instancia"
  type        = number
  default     = 70
}

variable "db_engine_version" {
  description = "Version de PostgreSQL"
  type        = string
  default     = "16"
}

variable "db_backup_days" {
  description = "Dias de respaldos automaticos de RDS"
  type        = number
  default     = 7
}

variable "db_deletion_protection" {
  description = "Proteccion contra borrado de RDS"
  type        = bool
  default     = true
}

variable "deletion_protection" {
  description = "Proteccion contra borrado de los buckets"
  type        = bool
  default     = false
}

variable "alb_deletion_protection" {
  description = "Proteccion contra borrado del ALB"
  type        = bool
  default     = true
}

variable "alert_emails" {
  description = "Correos del equipo que reciben las alarmas"
  type        = list(string)
  default     = []
}

variable "log_retention_days" {
  description = "Dias de retencion de los logs de CloudWatch"
  type        = number
  default     = 365
}

locals {
  ambientes = {
    dev = {
      instance_type            = "t3.small"
      asg_min_size             = 1
      asg_max_size             = 2
      asg_desired_capacity     = 1
      db_instance_class        = "db.t4g.micro"
      db_max_connections_alarm = 64
      db_multi_az              = false
    }
    qa = {
      instance_type            = "t3.small"
      asg_min_size             = 1
      asg_max_size             = 3
      asg_desired_capacity     = 1
      db_instance_class        = "db.t4g.micro"
      db_max_connections_alarm = 64
      db_multi_az              = false
    }
    prod = {
      instance_type            = "c6i.large"
      asg_min_size             = 2
      asg_max_size             = 12
      asg_desired_capacity     = 2
      db_instance_class        = "db.m6g.large"
      db_max_connections_alarm = 700
      db_multi_az              = true
    }
  }
  ambiente = local.ambientes[var.environment]
}

locals {
  name       = "${var.name_prefix}-${var.environment}"
  account_id = data.aws_caller_identity.current.account_id
  cvs_bucket = "${local.name}-cvs-${local.account_id}"
  azs        = ["${var.aws_region}a", "${var.aws_region}b"]
  tags = {
    Proyecto      = "Reclutamiento Minero Global"
    Entorno       = var.environment
    Grupo         = "G3"
    GestionadoPor = "Terraform"
  }
}

variable "waf_rate_limit" {
  description = "Solicitudes por IP cada 5 minutos antes de responder 429"
  type        = number
  default     = 2000
}

variable "restaurar_bd" {
  description = "Crea la base restaurada en la zona B desde el ultimo respaldo y conecta la API a ella"
  type        = bool
  default     = false
}

variable "dominio" {
  description = "Dominio propio con zona en Route 53, por ejemplo mineria-g3.com; vacio usa la direccion de CloudFront"
  type        = string
  default     = ""
}

