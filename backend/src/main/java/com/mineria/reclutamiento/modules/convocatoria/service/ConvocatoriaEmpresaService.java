package com.mineria.reclutamiento.modules.convocatoria.service;

import com.mineria.reclutamiento.core.exception.BadRequestException;
import com.mineria.reclutamiento.core.exception.CamposInvalidosException;
import com.mineria.reclutamiento.core.exception.ResourceNotFoundException;
import com.mineria.reclutamiento.modules.convocatoria.dto.ConvocatoriaRequest;
import com.mineria.reclutamiento.modules.convocatoria.dto.ConvocatoriaResponse;
import com.mineria.reclutamiento.modules.convocatoria.entity.Convocatoria;
import com.mineria.reclutamiento.modules.convocatoria.entity.EstadoConvocatoria;
import com.mineria.reclutamiento.modules.convocatoria.entity.TipoConvocatoria;
import com.mineria.reclutamiento.modules.convocatoria.repository.ConvocatoriaRepository;
import com.mineria.reclutamiento.modules.empresa.service.EmpresaActual;
import com.mineria.reclutamiento.modules.postulacion.repository.PostulacionRepository;
import com.mineria.reclutamiento.modules.ubigeo.entity.Ubigeo;
import com.mineria.reclutamiento.modules.ubigeo.repository.UbigeoRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConvocatoriaEmpresaService {

    private final EmpresaActual empresaActual;
    private final ConvocatoriaRepository convocatoriaRepository;
    private final UbigeoRepository ubigeoRepository;
    private final PostulacionRepository postulacionRepository;
    private final Clock clock;

    public ConvocatoriaEmpresaService(EmpresaActual empresaActual, ConvocatoriaRepository convocatoriaRepository,
                                      UbigeoRepository ubigeoRepository, PostulacionRepository postulacionRepository,
                                      Clock clock) {
        this.empresaActual = empresaActual;
        this.convocatoriaRepository = convocatoriaRepository;
        this.ubigeoRepository = ubigeoRepository;
        this.postulacionRepository = postulacionRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ConvocatoriaResponse> listar(String correo) {
        Long idEmpresa = empresaActual.obtener(correo).empresa().getId();
        return convocatoriaRepository.deEmpresa(idEmpresa).stream().map(this::respuesta).toList();
    }

    @Transactional
    public ConvocatoriaResponse publicar(String correo, ConvocatoriaRequest request) {
        EmpresaActual.Contexto ctx = empresaActual.obtener(correo);
        Ubigeo ubigeo = validar(request);
        boolean parada = request.tipo() == TipoConvocatoria.PARADA_PLANTA;

        Convocatoria c = new Convocatoria(ctx.empresa(), ctx.usuario(), request.tipo());
        c.setPuesto(request.puesto().trim());
        c.setCampamento(request.campamento().trim());
        c.setTurno(request.turno().trim());
        c.setDescripcion(request.descripcion().trim());
        c.setRequisitosObligatorios(request.requisitosObligatorios().trim());
        c.setExperienciaMinimaAnios(request.experienciaMinimaAnios() == null ? null
                : request.experienciaMinimaAnios().shortValue());
        c.setFechaInicioLabores(parada ? request.fechaInicioLabores() : null);
        c.setFechaFinLabores(parada ? request.fechaFinLabores() : null);
        c.setFechaCierre(request.fechaCierre());
        c.setUbigeo(ubigeo);
        c.setDireccion(texto(request.direccion()));
        c.setVacantes(request.vacantes() == null ? 1 : request.vacantes().shortValue());
        c.publicar(ctx.usuario(), LocalDateTime.now(clock));
        return respuesta(convocatoriaRepository.saveAndFlush(c));
    }

    @Transactional
    public ConvocatoriaResponse cerrar(String correo, Long id) {
        Long idEmpresa = empresaActual.obtener(correo).empresa().getId();
        Convocatoria c = convocatoriaRepository.findById(id)
                .filter(x -> x.getEmpresa().getId().equals(idEmpresa))
                .orElseThrow(() -> new ResourceNotFoundException("Convocatoria no encontrada"));
        if (c.getEstado() != EstadoConvocatoria.PUBLICADA) {
            throw new BadRequestException("Solo se puede cerrar una convocatoria publicada.");
        }
        c.cerrar();
        return respuesta(c);
    }

    private ConvocatoriaResponse respuesta(Convocatoria c) {
        return ConvocatoriaResponse.de(c, postulacionRepository.countByConvocatoria_Id(c.getId()));
    }

    private Ubigeo validar(ConvocatoriaRequest r) {
        Map<String, String> errores = new LinkedHashMap<>();
        if (r.tipo() == TipoConvocatoria.PARADA_PLANTA) {
            if (r.fechaInicioLabores() == null) {
                errores.put("fechaInicioLabores", "En una parada de planta indica cuándo empiezan las labores.");
            }
            if (r.fechaFinLabores() == null) {
                errores.put("fechaFinLabores", "En una parada de planta indica cuándo terminan las labores.");
            }
        }
        if (r.fechaInicioLabores() != null && r.fechaFinLabores() != null
                && r.fechaFinLabores().isBefore(r.fechaInicioLabores())) {
            errores.put("fechaFinLabores", "La fecha de fin debe ser posterior a la de inicio.");
        }
        if (r.fechaCierre() != null && r.fechaCierre().isBefore(LocalDate.now(clock))) {
            errores.put("fechaCierre", "La fecha de cierre no puede estar en el pasado.");
        }
        Ubigeo ubigeo = ubigeoRepository.findById(r.codigoUbigeo()).orElse(null);
        if (ubigeo == null) {
            errores.put("codigoUbigeo", "Distrito no válido.");
        }
        if (!errores.isEmpty()) {
            throw new CamposInvalidosException(errores);
        }
        return ubigeo;
    }

    private static String texto(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
