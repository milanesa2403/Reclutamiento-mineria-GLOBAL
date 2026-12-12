package com.mineria.reclutamiento.modules.postulacion.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mineria.reclutamiento.core.exception.BadRequestException;
import com.mineria.reclutamiento.core.exception.DuplicateResourceException;
import com.mineria.reclutamiento.core.exception.ResourceNotFoundException;
import com.mineria.reclutamiento.modules.auth.entity.Rol;
import com.mineria.reclutamiento.modules.auth.entity.Usuario;
import com.mineria.reclutamiento.modules.convocatoria.entity.Convocatoria;
import com.mineria.reclutamiento.modules.convocatoria.repository.ConvocatoriaRepository;
import com.mineria.reclutamiento.modules.postulacion.dto.request.PostularRequest;
import com.mineria.reclutamiento.modules.postulacion.dto.response.MiPostulacionResponse;
import com.mineria.reclutamiento.modules.postulacion.entity.EstadoPostulacion;
import com.mineria.reclutamiento.modules.postulacion.entity.Postulacion;
import com.mineria.reclutamiento.modules.postulacion.repository.PostulacionRepository;
import com.mineria.reclutamiento.modules.postulante.entity.Postulante;
import com.mineria.reclutamiento.modules.postulante.service.PostulanteService;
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

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PostulacionServiceTest {

    static final String CORREO = "ana@prueba.pe";

    @Mock PostulanteService postulanteService;
    @Mock ConvocatoriaRepository convocatoriaRepository;
    @Mock PostulacionRepository postulacionRepository;

    PostulacionService service;
    Postulante postulante;
    Convocatoria convocatoria;

    @BeforeEach
    void setUp() {
        service = new PostulacionService(postulanteService, convocatoriaRepository, postulacionRepository,
                Datos.reloj());
        Usuario usuario = Datos.usuario(7L, CORREO, Rol.POSTULANTE);
        postulante = Datos.postulante(3L, usuario, Datos.CV);
        convocatoria = Datos.convocatoriaPublicada(50L, Datos.empresa(1L), Datos.usuario(8L, "e@m.pe", Rol.EMPRESA));
        when(postulanteService.postulanteDe(CORREO)).thenReturn(postulante);
        when(convocatoriaRepository.findById(50L)).thenReturn(Optional.of(convocatoria));
        when(postulacionRepository.saveAndFlush(any(Postulacion.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void postulaConCvYQuedaComoPostulado() {
        MiPostulacionResponse r = service.postular(CORREO, new PostularRequest(50L));

        assertThat(r.idConvocatoria()).isEqualTo(50L);
        assertThat(r.puesto()).isEqualTo("OPERADOR DE CAMION");
        assertThat(r.empresa()).isEqualTo("MINERA ANDINA S.A.C.");
        assertThat(r.estado()).isEqualTo(EstadoPostulacion.POSTULADO);
        assertThat(r.ubicacion().distrito()).isEqualTo("LIMA");
    }

    @Test
    void sinCvNoPuedePostular() {
        postulante.setUrlCv(null);
        assertThatThrownBy(() -> service.postular(CORREO, new PostularRequest(50L)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("CV");
        verify(postulacionRepository, never()).saveAndFlush(any());
    }

    @Test
    void unCvDeOtroUsuarioNoCuenta() {
        postulante.setUrlCv("cvs/cv/99/11111111-1111-1111-1111-111111111111.pdf");
        assertThatThrownBy(() -> service.postular(CORREO, new PostularRequest(50L)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void noPostulaDosVeces() {
        when(postulacionRepository.existe(50L, 3L)).thenReturn(true);
        assertThatThrownBy(() -> service.postular(CORREO, new PostularRequest(50L)))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void noPostulaAUnaConvocatoriaCerradaOVencida() {
        convocatoria.cerrar();
        assertThatThrownBy(() -> service.postular(CORREO, new PostularRequest(50L)))
                .isInstanceOf(BadRequestException.class);

        Convocatoria vencida = Datos.convocatoriaPublicada(51L, Datos.empresa(1L),
                Datos.usuario(8L, "e@m.pe", Rol.EMPRESA));
        vencida.setFechaCierre(Datos.HOY.minusDays(1));
        when(convocatoriaRepository.findById(51L)).thenReturn(Optional.of(vencida));
        assertThatThrownBy(() -> service.postular(CORREO, new PostularRequest(51L)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void convocatoriaInexistente() {
        assertThatThrownBy(() -> service.postular(CORREO, new PostularRequest(404L)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void listaMisPostulacionesConSuEtapa() {
        Postulacion p = Datos.postulacion(9L, convocatoria, postulante);
        p.cambiarEstado(EstadoPostulacion.ENTREVISTA, Datos.HOY.atTime(11, 0));
        when(postulacionRepository.delPostulante(3L)).thenReturn(List.of(p));

        List<MiPostulacionResponse> lista = service.misPostulaciones(CORREO);

        assertThat(lista).singleElement().satisfies(x -> {
            assertThat(x.idPostulacion()).isEqualTo(9L);
            assertThat(x.estado()).isEqualTo(EstadoPostulacion.ENTREVISTA);
            assertThat(x.fechaCambioEstado()).isEqualTo(Datos.HOY.atTime(11, 0));
        });
    }

    @Test
    void laEmpresaNoPuedeVolverAPostuladoNiAUnEstadoNulo() {
        Postulacion p = Datos.postulacion(9L, convocatoria, postulante);
        assertThatThrownBy(() -> p.cambiarEstado(EstadoPostulacion.POSTULADO, Datos.HOY.atStartOfDay()))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> p.cambiarEstado(null, Datos.HOY.atStartOfDay()))
                .isInstanceOf(BadRequestException.class);
    }
}
