package main

import rego.v1

recurso(tipo, nombre, despues) := {
	"address": sprintf("%s.%s", [tipo, nombre]),
	"type": tipo,
	"name": nombre,
	"change": {"actions": ["create"], "after": despues, "after_unknown": {}},
}

bd_bien := {"storage_encrypted": true, "publicly_accessible": false, "backup_retention_period": 7, "instance_class": "db.m6g.large"}

sg_alb := {"ingress": [{"from_port": 443, "to_port": 443, "cidr_blocks": ["0.0.0.0/0"], "ipv6_cidr_blocks": []}]}

plantilla_bien := {"instance_type": "c6i.large", "metadata_options": [{"http_tokens": "required"}]}

bloqueo_bien := {"block_public_acls": true, "block_public_policy": true, "ignore_public_acls": true, "restrict_public_buckets": true}

plan_bien := {"resource_changes": [
	recurso("aws_db_instance", "main", bd_bien),
	recurso("aws_security_group", "alb", sg_alb),
	recurso("aws_launch_template", "web", plantilla_bien),
	recurso("aws_s3_bucket", "cvs", {}),
	recurso("aws_s3_bucket_public_access_block", "cvs", bloqueo_bien),
	recurso("aws_sqs_queue", "cv", {"kms_master_key_id": "arn:aws:kms:us-east-2:1:key/x"}),
]}

test_plan_correcto_pasa if {
	count(deny) == 0 with input as plan_bien
}

test_bd_publica_falla if {
	plan := {"resource_changes": [recurso("aws_db_instance", "main", object.union(bd_bien, {"publicly_accessible": true}))]}
	count(deny) == 1 with input as plan
}

test_bd_sin_cifrar_falla if {
	plan := {"resource_changes": [recurso("aws_db_instance", "main", object.union(bd_bien, {"storage_encrypted": false}))]}
	count(deny) == 1 with input as plan
}

test_ssh_abierto_falla if {
	sg := {"ingress": [{"from_port": 22, "to_port": 22, "cidr_blocks": ["0.0.0.0/0"], "ipv6_cidr_blocks": []}]}
	count(deny) == 1 with input as {"resource_changes": [recurso("aws_security_group", "web", sg)]}
}

test_sin_imdsv2_falla if {
	lt := object.union(plantilla_bien, {"metadata_options": [{"http_tokens": "optional"}]})
	count(deny) == 1 with input as {"resource_changes": [recurso("aws_launch_template", "web", lt)]}
}

test_tipo_no_permitido_falla if {
	lt := object.union(plantilla_bien, {"instance_type": "p4d.24xlarge"})
	count(deny) == 1 with input as {"resource_changes": [recurso("aws_launch_template", "web", lt)]}
}

test_bucket_sin_bloqueo_falla if {
	count(deny) == 1 with input as {"resource_changes": [recurso("aws_s3_bucket", "x", {})]}
}

test_cola_sin_cifrar_falla if {
	count(deny) == 1 with input as {"resource_changes": [recurso("aws_sqs_queue", "cv", {"kms_master_key_id": null})]}
}

test_cola_con_llave_por_crear_pasa if {
	r := object.union(recurso("aws_sqs_queue", "cv", {}), {"change": {"actions": ["create"], "after": {}, "after_unknown": {"kms_master_key_id": true}}})
	count(deny) == 0 with input as {"resource_changes": [r]}
}
