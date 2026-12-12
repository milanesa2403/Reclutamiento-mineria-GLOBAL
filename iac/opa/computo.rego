package main

import rego.v1

tipos_ec2_permitidos := {"t3.small", "t3.medium", "c6i.large", "c6i.xlarge"}

deny contains msg if {
	some r in recursos_de_tipo("aws_launch_template")
	not imdsv2(r)
	msg := sprintf("%s: las instancias deben exigir tokens de metadatos (IMDSv2)", [r.address])
}

imdsv2(r) if {
	some opciones in r.change.after.metadata_options
	opciones.http_tokens == "required"
}

deny contains msg if {
	some r in recursos_de_tipo("aws_launch_template")
	not r.change.after.instance_type in tipos_ec2_permitidos
	msg := sprintf("%s: el tipo %s no esta permitido", [r.address, r.change.after.instance_type])
}
