package com.mineria.reclutamiento.modules.postulacion.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.mineria.reclutamiento.core.exception.ResourceNotFoundException;
import com.mineria.reclutamiento.modules.auth.entity.Rol;
import com.mineria.reclutamiento.modules.auth.entity.Usuario;
import com.mineria.reclutamiento.modules.convocatoria.entity.Convocatoria;
import com.mineria.reclutamiento.modules.convocatoria.repository.ConvocatoriaRepository;
import com.mineria.reclutamiento.modules.documento.dto.UrlTemporalResponse;
import com.mineria.reclutamiento.modules.empresa.entity.Empresa;
import com.mineria.reclutamiento.modules.empresa.service.EmpresaActual;
import com.mineria.reclutamiento.modules.postulacion.dto.response.CandidatoResponse;
import com.mineria.reclutamiento.modules.postulacion.entity.EstadoPostulacion;
import com.mineria.reclutamiento.modules.postulacion.entity.Postulacion;
import com.mineria.reclutamiento.modules.postulacion.repository.PostulacionRepository;
import com.mineria.reclutamiento.modules.postulante.entity.Postulante;
import com.mineria.reclutamiento.modules.postulante.service.CvService;
import com.mineria.reclutamiento.soporte.Datos;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.transaction.PlatformTransactionManager;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CandidatoServiceTest {

    static final String CORREO = "rrhh@minera.pe";

    @Mock EmpresaActual empresaActual;
    @Mock ConvocatoriaRepository convocatoriaRepository;
    @Mock PostulacionRepository postulacionRepository;
    @Mock CvService cvService;

    CandidatoService service;
    Postulacion postulacion;

    @BeforeEach
    void setUp() {
        service = new CandidatoService(empresaActual, convocatoriaRepository, postulacionRepository, cvService,
                Datos.reloj(), mock(PlatformTransactionManager.class));
        Usuario usuarioEmpresa = Datos.usuario(8L, CORREO, Rol.EMPRESA);
        Empresa empresa = Datos.empresa(1L);
        when(empresaActual.obtener(CORREO)).thenReturn(
                new EmpresaActual.Contexto(usuarioEmpresa, empresa, Datos.representante(empresa, usuarioEmpresa)));
        Convocatoria convocatoria = Datos.convocatoriaPublicada(50L, empresa, usuarioEmpresa);
        Postulante postulante = Datos.postulante(3L, Datos.usuario(7L, "ana@prueba.pe", Rol.POSTULANTE), Datos.CV);
        postulacion = Datos.postulacion(9L, convocatoria, postulante);
        when(convocatoriaRepository.findById(50L)).thenReturn(Optional.of(convocatoria));
        when(postulacionRepository.findById(9L)).thenReturn(Optional.of(postulacion));
        when(postulacionRepository.deConvocatoria(50L)).thenReturn(List.of(postulacion));
    }

    @Test
    void laEmpresaVeASusCandidatos() {
        List<CandidatoResponse> lista = service.candidatos(CORREO, 50L);

        assertThat(lista).singleElement().satisfies(c -> {
            assertThat(c.nombres()).isEqualTo("ANA");
            assertThat(c.correo()).isEqualTo("ana@prueba.pe");
            assertThat(c.tieneCv()).isTrue();
            assertThat(c.estado()).isEqualTo(EstadoPostulacion.POSTULADO);
        });
    }

    @Test
    void noVeCandidatosDeConvocatoriasAjenas() {
        Convocatoria ajena = Datos.convocatoriaPublicada(60L, Datos.empresa(2L),
                Datos.usuario(9L, "x@y.pe", Rol.EMPRESA));
        when(convocatoriaRepository.findById(60L)).thenReturn(Optional.of(ajena));
        assertThatThrownBy(() -> service.candidatos(CORREO, 60L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void cambiaLaEtapaDelCandidato() {
        CandidatoResponse r = service.cambiarEstado(CORREO, 9L, EstadoPostulacion.EN_REVISION);
        assertThat(r.estado()).isEqualTo(EstadoPostulacion.EN_REVISION);
        assertThat(r.fechaCambioEstado()).isEqualTo(Datos.HOY.atTime(10, 0));
    }

    @Test
    void noCambiaPostulacionesDeOtraEmpresa() {
        Postulacion ajena = Datos.postulacion(10L,
                Datos.convocatoriaPublicada(60L, Datos.empresa(2L), Datos.usuario(9L, "x@y.pe", Rol.EMPRESA)),
                postulacion.getPostulante());
        when(postulacionRepository.findById(10L)).thenReturn(Optional.of(ajena));
        assertThatThrownBy(() -> service.cambiarEstado(CORREO, 10L, EstadoPostulacion.ACEPTADO))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void descargaElCvConUrlTemporal() {
        when(cvService.urlTemporal(Datos.CV)).thenReturn(new UrlTemporalResponse("https://s3/firmada", 300));
        assertThat(service.urlCv(CORREO, 9L).url()).isEqualTo("https://s3/firmada");
    }

    @Test
    void sinCvNoHayUrl() {
        postulacion.getPostulante().setUrlCv(null);
        assertThatThrownBy(() -> service.urlCv(CORREO, 9L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
