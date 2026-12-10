package main

import rego.v1

recursos contains r if {
	some r in input.resource_changes
	not solo_borrado(r)
}

solo_borrado(r) if r.change.actions == ["delete"]

recursos_de_tipo(tipo) := {r | some r in recursos; r.type == tipo}
