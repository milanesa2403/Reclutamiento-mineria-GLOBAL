locals {
  usar_dominio  = var.dominio != ""
  dominio_listo = local.usar_dominio && var.certificados_validados
  dominio_api   = "api.${var.dominio}"
  frontend_url  = local.dominio_listo ? "https://${var.dominio}" : "https://${aws_cloudfront_distribution.frontend.domain_name}"
}

resource "aws_acm_certificate" "cloudfront" {
  provider          = aws.us_east_1
  count             = local.usar_dominio ? 1 : 0
  domain_name       = var.dominio
  validation_method = "DNS"

  lifecycle {
    create_before_destroy = true
  }
}

resource "aws_acm_certificate" "api" {
  count             = local.usar_dominio ? 1 : 0
  domain_name       = local.dominio_api
  validation_method = "DNS"

  lifecycle {
    create_before_destroy = true
  }
}

resource "aws_acm_certificate_validation" "cloudfront" {
  provider        = aws.us_east_1
  count           = local.dominio_listo ? 1 : 0
  certificate_arn = aws_acm_certificate.cloudfront[0].arn
}

resource "aws_acm_certificate_validation" "api" {
  count           = local.dominio_listo ? 1 : 0
  certificate_arn = aws_acm_certificate.api[0].arn
}

output "dns_registros_validacion" {
  value = local.usar_dominio ? concat(
    [for o in aws_acm_certificate.cloudfront[0].domain_validation_options : { nombre = o.resource_record_name, tipo = o.resource_record_type, valor = o.resource_record_value }],
    [for o in aws_acm_certificate.api[0].domain_validation_options : { nombre = o.resource_record_name, tipo = o.resource_record_type, valor = o.resource_record_value }]
  ) : []
}

output "dns_registros_sitio" {
  value = local.usar_dominio ? [
    { nombre = var.dominio, tipo = "CNAME", valor = aws_cloudfront_distribution.frontend.domain_name },
    { nombre = local.dominio_api, tipo = "CNAME", valor = aws_lb.main.dns_name }
  ] : []
}
