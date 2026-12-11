package com.mineria.reclutamiento.modules.empresa.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mineria.reclutamiento.core.exception.BadRequestException;
import com.mineria.reclutamiento.core.exception.DuplicateResourceException;
import com.mineria.reclutamiento.modules.auth.entity.Rol;
import com.mineria.reclutamiento.modules.auth.entity.Usuario;
import com.mineria.reclutamiento.modules.auth.repository.UsuarioRepository;
import com.mineria.reclutamiento.modules.empresa.dto.request.EmpresaRegistroRequest;
import com.mineria.reclutamiento.modules.empresa.dto.response.EmpresaPerfilResponse;
import com.mineria.reclutamiento.modules.empresa.entity.Empresa;
import com.mineria.reclutamiento.modules.empresa.entity.EstadoEmpresa;
import com.mineria.reclutamiento.modules.empresa.entity.Representante;
import com.mineria.reclutamiento.modules.empresa.repository.EmpresaRepository;
import com.mineria.reclutamiento.modules.empresa.repository.RepresentanteRepository;
import com.mineria.reclutamiento.modules.persona.dto.IdentidadPersona;
import com.mineria.reclutamiento.modules.persona.entity.Persona;
import com.mineria.reclutamiento.modules.persona.entity.TipoDocumentoIdentidad;
import com.mineria.reclutamiento.modules.persona.service.PersonaService;
import com.mineria.reclutamiento.soporte.Datos;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmpresaServiceTest {

    static final String CORREO = "rrhh@minera.pe";
    static final IdentidadPersona REP =
            new IdentidadPersona("PE", TipoDocumentoIdentidad.DNI, "87654321", "LUIS", "PAZ");

    @Mock EmpresaRepository empresaRepository;
    @Mock RepresentanteRepository representanteRepository;
    @Mock SectorMineroService sectorMineroService;
    @Mock PersonaService personaService;
    @Mock UsuarioRepository usuarioRepository;
    @Mock EmpresaActual empresaActual;

    EmpresaService service;
    Usuario usuario;

    @BeforeEach
    void setUp() {
        service = new EmpresaService(empresaRepository, representanteRepository, sectorMineroService, personaService,
                usuarioRepository, empresaActual);
        usuario = Datos.usuario(8L, CORREO, Rol.EMPRESA);
        when(usuarioRepository.findById(8L)).thenReturn(Optional.of(usuario));
        when(personaService.crearPersonaOficial(eq(REP), any(), any(), eq(usuario)))
                .thenReturn(new Persona(20L, usuario, "87654321", "LUIS", "PAZ", "912345678", null));
    }

    @Test
    void laEmpresaQuedaAprobadaAlRegistrarse() {
        service.registrarDatos(8L, CORREO, request("pe", " 20123456789 ", " Minera Andina "), REP);

        ArgumentCaptor<Empresa> empresa = ArgumentCaptor.forClass(Empresa.class);
        verify(empresaRepository).save(empresa.capture());
        assertThat(empresa.getValue().getEstado()).isEqualTo(EstadoEmpresa.APROBADA);
        assertThat(empresa.getValue().getPais()).isEqualTo("PE");
        assertThat(empresa.getValue().getRuc()).isEqualTo("20123456789");
        assertThat(empresa.getValue().getRazonSocial()).isEqualTo("Minera Andina");
        assertThat(empresa.getValue().getCorreoCorporativo()).isEqualTo(CORREO);

        ArgumentCaptor<Representante> rep = ArgumentCaptor.forClass(Representante.class);
        verify(representanteRepository).save(rep.capture());
        assertThat(rep.getValue().getCargo()).isEqualTo("GERENTE");
        assertThat(rep.getValue().getEmpresa()).isSameAs(empresa.getValue());
    }

    @Test
    void noRepiteIdentificadorFiscalEnElMismoPais() {
        when(empresaRepository.existsByPaisAndRuc("PE", "20123456789")).thenReturn(true);
        assertThatThrownBy(() -> service.registrarDatos(8L, CORREO, request("PE", "20123456789", "X"), REP))
                .isInstanceOf(DuplicateResourceException.class);
        verify(empresaRepository, never()).save(any());
    }

    @Test
    void rechazaRazonSocialDemasiadoLarga() {
        assertThatThrownBy(() -> service.registrarDatos(8L, CORREO, request("PE", "1", "X".repeat(201)), REP))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void perfilDeLaEmpresa() {
        Empresa empresa = Datos.empresa(1L);
        when(empresaActual.obtener(CORREO))
                .thenReturn(new EmpresaActual.Contexto(usuario, empresa, Datos.representante(empresa, usuario)));

        EmpresaPerfilResponse r = service.perfilDe(CORREO);

        assertThat(r.razonSocial()).isEqualTo("MINERA ANDINA S.A.C.");
        assertThat(r.nombresRepresentante()).isEqualTo("LUIS");
        assertThat(r.cargoRepresentante()).isEqualTo("GERENTE");
        assertThat(r.sectorMinero()).isNull();
    }

    @Test
    void consultasDeDuplicados() {
        when(personaService.existeDocumento(REP)).thenReturn(true);
        assertThat(service.existeDocumentoRepresentante(REP)).isTrue();
        assertThat(service.existeIdentificadorFiscal("PE", "1")).isFalse();
    }

    private static EmpresaRegistroRequest request(String pais, String identificador, String razonSocial) {
        return new EmpresaRegistroRequest(pais, identificador, razonSocial, "Av. Lima 1", " ", 1L, "PE",
                TipoDocumentoIdentidad.DNI, "87654321", "LUIS", "PAZ", "912345678", null, "GERENTE");
    }
}
