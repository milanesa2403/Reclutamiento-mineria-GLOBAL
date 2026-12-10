package main

import rego.v1

deny contains msg if {
	buckets := count(recursos_de_tipo("aws_s3_bucket"))
	bloqueos := count(recursos_de_tipo("aws_s3_bucket_public_access_block"))
	bloqueos < buckets
	msg := sprintf("hay %d buckets y solo %d bloqueos de acceso publico", [buckets, bloqueos])
}

deny contains msg if {
	some r in recursos_de_tipo("aws_s3_bucket_public_access_block")
	some campo in ["block_public_acls", "block_public_policy", "ignore_public_acls", "restrict_public_buckets"]
	r.change.after[campo] != true
	msg := sprintf("%s: %s debe ser true", [r.address, campo])
}

deny contains msg if {
	some r in recursos_de_tipo("aws_sqs_queue")
	not cola_cifrada(r)
	msg := sprintf("%s: la cola debe estar cifrada", [r.address])
}

cola_cifrada(r) if {
	is_string(r.change.after.kms_master_key_id)
	r.change.after.kms_master_key_id != ""
}

cola_cifrada(r) if r.change.after_unknown.kms_master_key_id == true

cola_cifrada(r) if r.change.after.sqs_managed_sse_enabled == true
