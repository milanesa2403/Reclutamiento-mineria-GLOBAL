locals {
  usar_dominio  = var.dominio != ""
  dominio_listo = local.usar_dominio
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

data "aws_route53_zone" "principal" {
  count        = local.usar_dominio ? 1 : 0
  name         = var.dominio
  private_zone = false
}

resource "aws_route53_record" "validacion" {
  for_each = merge(
    { for c in aws_acm_certificate.cloudfront : "frontend" => c },
    { for c in aws_acm_certificate.api : "api" => c }
  )

  zone_id         = data.aws_route53_zone.principal[0].zone_id
  name            = tolist(each.value.domain_validation_options)[0].resource_record_name
  type            = tolist(each.value.domain_validation_options)[0].resource_record_type
  records         = [tolist(each.value.domain_validation_options)[0].resource_record_value]
  ttl             = 60
  allow_overwrite = true
}

resource "aws_acm_certificate_validation" "cloudfront" {
  provider                = aws.us_east_1
  count                   = local.dominio_listo ? 1 : 0
  certificate_arn         = aws_acm_certificate.cloudfront[0].arn
  validation_record_fqdns = [aws_route53_record.validacion["frontend"].fqdn]
}

resource "aws_acm_certificate_validation" "api" {
  count                   = local.dominio_listo ? 1 : 0
  certificate_arn         = aws_acm_certificate.api[0].arn
  validation_record_fqdns = [aws_route53_record.validacion["api"].fqdn]
}

resource "aws_route53_record" "sitio" {
  for_each = local.usar_dominio ? toset(["A", "AAAA"]) : toset([])

  zone_id = data.aws_route53_zone.principal[0].zone_id
  name    = var.dominio
  type    = each.value

  alias {
    name                   = aws_cloudfront_distribution.frontend.domain_name
    zone_id                = aws_cloudfront_distribution.frontend.hosted_zone_id
    evaluate_target_health = false
  }
}

resource "aws_route53_record" "api" {
  count = local.usar_dominio ? 1 : 0

  zone_id = data.aws_route53_zone.principal[0].zone_id
  name    = local.dominio_api
  type    = "A"

  alias {
    name                   = aws_lb.main.dns_name
    zone_id                = aws_lb.main.zone_id
    evaluate_target_health = true
  }
}
