package com.mineria.reclutamiento.soporte;

import com.mineria.reclutamiento.modules.auth.entity.Rol;
import com.mineria.reclutamiento.modules.auth.entity.Usuario;
import com.mineria.reclutamiento.modules.convocatoria.entity.Convocatoria;
import com.mineria.reclutamiento.modules.convocatoria.entity.TipoConvocatoria;
import com.mineria.reclutamiento.modules.empresa.entity.Empresa;
import com.mineria.reclutamiento.modules.empresa.entity.Representante;
import com.mineria.reclutamiento.modules.persona.entity.Persona;
import com.mineria.reclutamiento.modules.postulacion.entity.Postulacion;
import com.mineria.reclutamiento.modules.postulante.entity.Postulante;
import com.mineria.reclutamiento.modules.ubigeo.entity.Ubigeo;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

public final class Datos {

    public static final ZoneId LIMA = ZoneId.of("America/Lima");
    public static final LocalDate HOY = LocalDate.of(2026, 12, 9);
    public static final String CV = "cvs/cv/7/11111111-1111-1111-1111-111111111111.pdf";

    private Datos() {
    }

    public static Clock reloj() {
        return Clock.fixed(HOY.atTime(10, 0).atZone(LIMA).toInstant(), LIMA);
    }

    public static Usuario usuario(Long id, String correo, Rol rol) {
        Usuario u = new Usuario(correo, rol);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    public static Postulante postulante(Long id, Usuario usuario, String cv) {
        Persona persona = new Persona(10L, usuario, "12345678", "ANA", "RUIZ", "987654321", null);
        persona.setPais("PE");
        Postulante p = new Postulante();
        ReflectionTestUtils.setField(p, "idPostulante", id);
        p.setPersona(persona);
        p.setUrlCv(cv);
        return p;
    }

    public static Empresa empresa(Long id) {
        Empresa e = new Empresa("20123456789", "MINERA ANDINA S.A.C.", "Av. Lima 123", "014445555",
                "rrhh@minera.pe", null);
        e.setPais("PE");
        ReflectionTestUtils.setField(e, "id", id);
        return e;
    }

    public static Representante representante(Empresa empresa, Usuario usuario) {
        Persona persona = new Persona(20L, usuario, "87654321", "LUIS", "PAZ", "912345678", null);
        return new Representante(5L, persona, empresa, "GERENTE");
    }

    public static Ubigeo ubigeo() {
        Ubigeo u = BeanUtils.instantiateClass(Ubigeo.class);
        ReflectionTestUtils.setField(u, "codigo", "150101");
        ReflectionTestUtils.setField(u, "departamento", "LIMA");
        ReflectionTestUtils.setField(u, "provincia", "LIMA");
        ReflectionTestUtils.setField(u, "distrito", "LIMA");
        return u;
    }

    public static Convocatoria convocatoriaPublicada(Long id, Empresa empresa, Usuario creador) {
        Convocatoria c = new Convocatoria(empresa, creador, TipoConvocatoria.PLANILLA_COMPLETA);
        ReflectionTestUtils.setField(c, "id", id);
        c.setPuesto("OPERADOR DE CAMION");
        c.setCampamento("ANTAMINA");
        c.setTurno("14x7");
        c.setDescripcion("Operar camiones");
        c.setRequisitosObligatorios("Licencia A3");
        c.setUbigeo(ubigeo());
        c.setFechaCierre(HOY.plusDays(10));
        c.publicar(creador, HOY.atStartOfDay());
        return c;
    }

    public static Postulacion postulacion(Long id, Convocatoria c, Postulante p) {
        Postulacion x = new Postulacion(c, p);
        ReflectionTestUtils.setField(x, "id", id);
        ReflectionTestUtils.setField(x, "fechaPostulacion", LocalDateTime.of(2026, 12, 9, 9, 0));
        return x;
    }
}
