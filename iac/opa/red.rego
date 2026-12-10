package main

import rego.v1

origenes_abiertos := {"0.0.0.0/0", "::/0"}

deny contains msg if {
	some r in recursos_de_tipo("aws_security_group")
	some regla in r.change.after.ingress
	some origen in origenes(regla)
	origen in origenes_abiertos
	not solo_https(regla)
	msg := sprintf("%s: solo el puerto 443 puede estar abierto a internet (regla de %v a %v)", [r.address, regla.from_port, regla.to_port])
}

origenes(regla) := {o | some o in regla.cidr_blocks} | {o | some o in regla.ipv6_cidr_blocks}

solo_https(regla) if {
	regla.from_port == 443
	regla.to_port == 443
}
