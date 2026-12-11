package com.mineria.reclutamiento.modules.postulacion.service;

import com.mineria.reclutamiento.core.exception.BadRequestException;
import com.mineria.reclutamiento.core.exception.DuplicateResourceException;
import com.mineria.reclutamiento.core.exception.ResourceNotFoundException;
import com.mineria.reclutamiento.modules.convocatoria.entity.Convocatoria;
import com.mineria.reclutamiento.modules.convocatoria.repository.ConvocatoriaRepository;
import com.mineria.reclutamiento.modules.convocatoria.service.ConvocatoriaPublicaService;
import com.mineria.reclutamiento.modules.postulacion.dto.request.PostularRequest;
import com.mineria.reclutamiento.modules.postulacion.dto.response.MiPostulacionResponse;
import com.mineria.reclutamiento.modules.postulacion.entity.Postulacion;
import com.mineria.reclutamiento.modules.postulacion.repository.PostulacionRepository;
import com.mineria.reclutamiento.modules.postulante.entity.Postulante;
import com.mineria.reclutamiento.modules.postulante.service.CvService;
import com.mineria.reclutamiento.modules.postulante.service.PostulanteService;
import com.mineria.reclutamiento.modules.ubigeo.dto.UbicacionResponse;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostulacionService {

    private final PostulanteService postulanteService;
    private final ConvocatoriaRepository convocatoriaRepository;
    private final PostulacionRepository postulacionRepository;
    private final Clock clock;

    public PostulacionService(PostulanteService postulanteService, ConvocatoriaRepository convocatoriaRepository,
                              PostulacionRepository postulacionRepository, Clock clock) {
        this.postulanteService = postulanteService;
        this.convocatoriaRepository = convocatoriaRepository;
        this.postulacionRepository = postulacionRepository;
        this.clock = clock;
    }

    @Transactional
    public MiPostulacionResponse postular(String correo, PostularRequest request) {
        Postulante postulante = postulanteService.postulanteDe(correo);
        Convocatoria convocatoria = convocatoriaRepository.findById(request.idConvocatoria())
                .orElseThrow(() -> new ResourceNotFoundException("Convocatoria no encontrada"));
        if (!ConvocatoriaPublicaService.disponible(convocatoria, LocalDate.now(clock))) {
            throw new BadRequestException("Esta convocatoria no está disponible para postular.");
        }
        if (CvService.claveVigente(postulante).isEmpty()) {
            throw new BadRequestException("Sube tu CV en PDF antes de postular.");
        }
        if (postulacionRepository.existe(convocatoria.getId(), postulante.getIdPostulante())) {
            throw new DuplicateResourceException("Ya postulaste a esta convocatoria.");
        }
        return mapear(postulacionRepository.saveAndFlush(new Postulacion(convocatoria, postulante)));
    }

    @Transactional(readOnly = true)
    public List<MiPostulacionResponse> misPostulaciones(String correo) {
        return postulacionRepository.delPostulante(postulanteService.postulanteDe(correo).getIdPostulante())
                .stream().map(PostulacionService::mapear).toList();
    }

    static MiPostulacionResponse mapear(Postulacion p) {
        Convocatoria c = p.getConvocatoria();
        return new MiPostulacionResponse(
                p.getId(), c.getId(), c.getPuesto(), c.getEmpresa().getRazonSocial(), c.getTipo(), c.getCampamento(),
                c.getTurno(), UbicacionResponse.de(c.getUbigeo()), c.getEstado(), p.getEstado(),
                p.getFechaPostulacion(), p.getFechaCambioEstado());
    }
}
