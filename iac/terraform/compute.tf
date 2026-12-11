data "aws_ssm_parameter" "al2023" {
  name = "/aws/service/ami-amazon-linux-latest/al2023-ami-kernel-default-x86_64"
}

resource "aws_cloudwatch_log_group" "web" {
  name              = "/plataforma/${local.name}/web"
  retention_in_days = var.log_retention_days
  kms_key_id        = aws_kms_key.main.arn
}

resource "aws_iam_role" "web" {
  name = "${local.name}-web-ec2"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Principal = { Service = "ec2.amazonaws.com" }
      Action    = "sts:AssumeRole"
    }]
  })
}

resource "aws_iam_role_policy_attachment" "web_ssm" {
  role       = aws_iam_role.web.name
  policy_arn = "arn:aws:iam::aws:policy/AmazonSSMManagedInstanceCore"
}

resource "aws_iam_role_policy" "web" {
  name = "permisos-web"
  role = aws_iam_role.web.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid      = "LogsContenedores"
        Effect   = "Allow"
        Action   = ["logs:CreateLogStream", "logs:PutLogEvents", "logs:DescribeLogStreams"]
        Resource = "${aws_cloudwatch_log_group.web.arn}:*"
      },
      {
        Sid      = "CvsEnS3"
        Effect   = "Allow"
        Action   = ["s3:PutObject", "s3:GetObject", "s3:DeleteObject"]
        Resource = "${aws_s3_bucket.cvs.arn}/cvs/*"
      },
      {
        Sid      = "SecretoBaseDatos"
        Effect   = "Allow"
        Action   = "secretsmanager:GetSecretValue"
        Resource = local.db_activa.master_user_secret[0].secret_arn
      },
      {
        Sid      = "TokenEcr"
        Effect   = "Allow"
        Action   = "ecr:GetAuthorizationToken"
        Resource = "*"
      },
      {
        Sid      = "ImagenBackend"
        Effect   = "Allow"
        Action   = ["ecr:BatchGetImage", "ecr:GetDownloadUrlForLayer", "ecr:BatchCheckLayerAvailability"]
        Resource = aws_ecr_repository.backend.arn
      },
      {
        Sid      = "ParametrosBackend"
        Effect   = "Allow"
        Action   = "ssm:GetParameter"
        Resource = aws_ssm_parameter.imagen_backend.arn
      },
      {
        Sid      = "EnviarCv"
        Effect   = "Allow"
        Action   = "sqs:SendMessage"
        Resource = aws_sqs_queue.cv.arn
      },
      {
        Sid      = "ArchivosAnsible"
        Effect   = "Allow"
        Action   = ["s3:GetObject", "s3:PutObject", "s3:DeleteObject"]
        Resource = "${aws_s3_bucket.ansible.arn}/*"
      },
      {
        Sid      = "Cifrado"
        Effect   = "Allow"
        Action   = ["kms:Decrypt", "kms:GenerateDataKey"]
        Resource = aws_kms_key.main.arn
      }
    ]
  })
}

resource "aws_iam_instance_profile" "web" {
  name = "${local.name}-web-ec2"
  role = aws_iam_role.web.name
}

resource "aws_launch_template" "web" {
  #checkov:skip=CKV_AWS_88:Las EC2 van en subredes publicas como en el diagrama y solo aceptan trafico del balanceador
  #checkov:skip=CKV_AWS_341:El backend corre dentro de un contenedor y sin este salto no puede guardar los CV en S3
  name                   = "${local.name}-web"
  image_id               = data.aws_ssm_parameter.al2023.value
  instance_type          = local.ambiente.instance_type
  update_default_version = true
  ebs_optimized          = true

  iam_instance_profile {
    arn = aws_iam_instance_profile.web.arn
  }

  network_interfaces {
    associate_public_ip_address = true
    security_groups             = [aws_security_group.web.id]
    delete_on_termination       = true
  }

  metadata_options {
    http_endpoint               = "enabled"
    http_tokens                 = "required"
    http_put_response_hop_limit = 2
  }

  monitoring {
    enabled = true
  }

  block_device_mappings {
    device_name = "/dev/xvda"

    ebs {
      volume_size           = 30
      volume_type           = "gp3"
      encrypted             = true
      kms_key_id            = aws_kms_key.main.arn
      delete_on_termination = true
    }
  }

  user_data = base64encode(templatefile("${path.module}/templates/user_data.sh.tftpl", {
    region            = var.aws_region
    log_group         = aws_cloudwatch_log_group.web.name
    ecr_registry      = split("/", aws_ecr_repository.backend.repository_url)[0]
    ecr_repository    = aws_ecr_repository.backend.repository_url
    image_parameter   = aws_ssm_parameter.imagen_backend.name
    db_host           = local.db_activa.address
    db_name           = aws_db_instance.main.db_name
    db_secret_arn     = local.db_activa.master_user_secret[0].secret_arn
    cvs_bucket        = aws_s3_bucket.cvs.id
    cola_cv           = aws_sqs_queue.cv.url
    cognito_issuer    = "https://cognito-idp.${var.aws_region}.amazonaws.com/${aws_cognito_user_pool.main.id}"
    cognito_client_id = aws_cognito_user_pool_client.frontend.id
    frontend_url      = local.frontend_url
  }))

  tag_specifications {
    resource_type = "instance"

    tags = merge(local.tags, {
      Name = "${local.name}-web"
    })
  }

  tag_specifications {
    resource_type = "volume"

    tags = merge(local.tags, {
      Name = "${local.name}-web"
    })
  }
}

resource "aws_autoscaling_group" "web" {
  name                      = "${local.name}-web-asg"
  vpc_zone_identifier       = aws_subnet.public[*].id
  min_size                  = local.ambiente.asg_min_size
  max_size                  = local.ambiente.asg_max_size
  desired_capacity          = local.ambiente.asg_desired_capacity
  health_check_type         = "ELB"
  health_check_grace_period = 300
  target_group_arns         = [aws_lb_target_group.web.arn]
  default_instance_warmup   = 120
  enabled_metrics           = ["GroupInServiceInstances", "GroupDesiredCapacity", "GroupPendingInstances", "GroupTerminatingInstances"]

  launch_template {
    id      = aws_launch_template.web.id
    version = aws_launch_template.web.latest_version
  }

  instance_refresh {
    strategy = "Rolling"

    preferences {
      min_healthy_percentage = 50
      instance_warmup        = 120
      auto_rollback          = true
    }
  }

  dynamic "tag" {
    for_each = merge(local.tags, { Name = "${local.name}-web" })

    content {
      key                 = tag.key
      value               = tag.value
      propagate_at_launch = true
    }
  }
}

resource "aws_autoscaling_policy" "cpu" {
  name                   = "${local.name}-cpu-${var.cpu_scale_target}"
  autoscaling_group_name = aws_autoscaling_group.web.name
  policy_type            = "TargetTrackingScaling"

  target_tracking_configuration {
    target_value = var.cpu_scale_target

    predefined_metric_specification {
      predefined_metric_type = "ASGAverageCPUUtilization"
    }
  }
}
