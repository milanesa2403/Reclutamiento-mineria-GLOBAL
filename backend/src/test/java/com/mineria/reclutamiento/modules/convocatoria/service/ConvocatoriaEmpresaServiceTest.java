package com.mineria.reclutamiento.modules.convocatoria.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.mineria.reclutamiento.core.exception.BadRequestException;
import com.mineria.reclutamiento.core.exception.CamposInvalidosException;
import com.mineria.reclutamiento.core.exception.ResourceNotFoundException;
import com.mineria.reclutamiento.modules.auth.entity.Rol;
import com.mineria.reclutamiento.modules.auth.entity.Usuario;
import com.mineria.reclutamiento.modules.convocatoria.dto.ConvocatoriaRequest;
import com.mineria.reclutamiento.modules.convocatoria.dto.ConvocatoriaResponse;
import com.mineria.reclutamiento.modules.convocatoria.entity.Convocatoria;
import com.mineria.reclutamiento.modules.convocatoria.entity.EstadoConvocatoria;
import com.mineria.reclutamiento.modules.convocatoria.entity.TipoConvocatoria;
import com.mineria.reclutamiento.modules.convocatoria.repository.ConvocatoriaRepository;
import com.mineria.reclutamiento.modules.empresa.entity.Empresa;
import com.mineria.reclutamiento.modules.empresa.service.EmpresaActual;
import com.mineria.reclutamiento.modules.postulacion.repository.PostulacionRepository;
import com.mineria.reclutamiento.modules.ubigeo.repository.UbigeoRepository;
import com.mineria.reclutamiento.soporte.Datos;
import java.time.LocalDate;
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
class ConvocatoriaEmpresaServiceTest {

    static final String CORREO = "rrhh@minera.pe";

    @Mock EmpresaActual empresaActual;
    @Mock ConvocatoriaRepository convocatoriaRepository;
    @Mock UbigeoRepository ubigeoRepository;
    @Mock PostulacionRepository postulacionRepository;

    ConvocatoriaEmpresaService service;
    Usuario usuario;
    Empresa empresa;

    @BeforeEach
    void setUp() {
        service = new ConvocatoriaEmpresaService(empresaActual, convocatoriaRepository, ubigeoRepository,
                postulacionRepository, Datos.reloj());
        usuario = Datos.usuario(8L, CORREO, Rol.EMPRESA);
        empresa = Datos.empresa(1L);
        when(empresaActual.obtener(CORREO))
                .thenReturn(new EmpresaActual.Contexto(usuario, empresa, Datos.representante(empresa, usuario)));
        when(ubigeoRepository.findById("150101")).thenReturn(Optional.of(Datos.ubigeo()));
        when(convocatoriaRepository.saveAndFlush(any(Convocatoria.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void publicaDeInmediato() {
        ConvocatoriaResponse r = service.publicar(CORREO, request(TipoConvocatoria.PLANILLA_COMPLETA,
                LocalDate.of(2027, 1, 5), LocalDate.of(2027, 1, 20), Datos.HOY.plusDays(5), null));

        assertThat(r.estado()).isEqualTo(EstadoConvocatoria.PUBLICADA);
        assertThat(r.puesto()).isEqualTo("Operador");
        assertThat(r.fechaInicioLabores()).isNull();
        assertThat(r.vacantes()).isEqualTo(1);
        assertThat(r.empresa().razonSocial()).isEqualTo("MINERA ANDINA S.A.C.");
        assertThat(r.totalPostulaciones()).isZero();
    }

    @Test
    void paradaDePlantaExigeFechasCoherentes() {
        assertThatThrownBy(() -> service.publicar(CORREO,
                request(TipoConvocatoria.PARADA_PLANTA, null, null, null, 3)))
                .isInstanceOf(CamposInvalidosException.class);
        assertThatThrownBy(() -> service.publicar(CORREO, request(TipoConvocatoria.PARADA_PLANTA,
                LocalDate.of(2027, 1, 20), LocalDate.of(2027, 1, 5), null, 3)))
                .isInstanceOf(CamposInvalidosException.class);

        ConvocatoriaResponse ok = service.publicar(CORREO, request(TipoConvocatoria.PARADA_PLANTA,
                LocalDate.of(2027, 1, 5), LocalDate.of(2027, 1, 20), null, 3));
        assertThat(ok.fechaFinLabores()).isEqualTo(LocalDate.of(2027, 1, 20));
        assertThat(ok.vacantes()).isEqualTo(3);
    }

    @Test
    void rechazaCierreEnElPasadoYDistritoInvalido() {
        assertThatThrownBy(() -> service.publicar(CORREO, request(TipoConvocatoria.PLANILLA_COMPLETA, null, null,
                Datos.HOY.minusDays(1), null))).isInstanceOf(CamposInvalidosException.class);
        ConvocatoriaRequest sinDistrito = new ConvocatoriaRequest(TipoConvocatoria.PLANILLA_COMPLETA, "Operador",
                "Antamina", "14x7", "Desc", "Req", 2, null, null, null, "999999", null, null);
        assertThatThrownBy(() -> service.publicar(CORREO, sinDistrito)).isInstanceOf(CamposInvalidosException.class);
    }

    @Test
    void listaYCierraSusConvocatorias() {
        Convocatoria c = Datos.convocatoriaPublicada(50L, empresa, usuario);
        when(convocatoriaRepository.deEmpresa(1L)).thenReturn(List.of(c));
        when(convocatoriaRepository.findById(50L)).thenReturn(Optional.of(c));
        when(postulacionRepository.countByConvocatoria_Id(50L)).thenReturn(4L);

        assertThat(service.listar(CORREO)).singleElement()
                .satisfies(x -> assertThat(x.totalPostulaciones()).isEqualTo(4L));
        assertThat(service.cerrar(CORREO, 50L).estado()).isEqualTo(EstadoConvocatoria.CERRADA);
        assertThatThrownBy(() -> service.cerrar(CORREO, 50L)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void noCierraConvocatoriasAjenas() {
        Convocatoria ajena = Datos.convocatoriaPublicada(60L, Datos.empresa(2L), usuario);
        when(convocatoriaRepository.findById(60L)).thenReturn(Optional.of(ajena));
        assertThatThrownBy(() -> service.cerrar(CORREO, 60L)).isInstanceOf(ResourceNotFoundException.class);
    }

    private static ConvocatoriaRequest request(TipoConvocatoria tipo, LocalDate inicio, LocalDate fin,
                                               LocalDate cierre, Integer vacantes) {
        return new ConvocatoriaRequest(tipo, " Operador ", "Antamina", "14x7", "Desc", "Req", 2, inicio, fin,
                cierre, "150101", " ", vacantes);
    }
}
