package main

import rego.v1

clases_bd_permitidas := {"db.t4g.micro", "db.t4g.small", "db.t4g.medium", "db.m6g.large", "db.m6g.xlarge"}

deny contains msg if {
	some r in recursos_de_tipo("aws_db_instance")
	not r.change.after.storage_encrypted
	msg := sprintf("%s: la base de datos debe estar cifrada", [r.address])
}

deny contains msg if {
	some r in recursos_de_tipo("aws_db_instance")
	r.change.after.publicly_accessible == true
	msg := sprintf("%s: la base de datos no puede ser publica", [r.address])
}

deny contains msg if {
	some r in recursos_de_tipo("aws_db_instance")
	r.change.after.backup_retention_period < 7
	msg := sprintf("%s: los respaldos deben guardarse al menos 7 dias", [r.address])
}

deny contains msg if {
	some r in recursos_de_tipo("aws_db_instance")
	not r.change.after.instance_class in clases_bd_permitidas
	msg := sprintf("%s: la clase %s no esta permitida", [r.address, r.change.after.instance_class])
}
