package com.mineria.reclutamiento.modules.postulacion.service;

import com.mineria.reclutamiento.core.exception.ResourceNotFoundException;
import com.mineria.reclutamiento.modules.convocatoria.entity.Convocatoria;
import com.mineria.reclutamiento.modules.convocatoria.repository.ConvocatoriaRepository;
import com.mineria.reclutamiento.modules.documento.dto.UrlTemporalResponse;
import com.mineria.reclutamiento.modules.empresa.service.EmpresaActual;
import com.mineria.reclutamiento.modules.persona.entity.Persona;
import com.mineria.reclutamiento.modules.postulacion.dto.response.CandidatoResponse;
import com.mineria.reclutamiento.modules.postulacion.entity.EstadoPostulacion;
import com.mineria.reclutamiento.modules.postulacion.entity.Postulacion;
import com.mineria.reclutamiento.modules.postulacion.repository.PostulacionRepository;
import com.mineria.reclutamiento.modules.postulante.entity.Postulante;
import com.mineria.reclutamiento.modules.postulante.service.CvService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class CandidatoService {

    private final EmpresaActual empresaActual;
    private final ConvocatoriaRepository convocatoriaRepository;
    private final PostulacionRepository postulacionRepository;
    private final CvService cvService;
    private final Clock clock;
    private final TransactionTemplate lectura;

    public CandidatoService(EmpresaActual empresaActual, ConvocatoriaRepository convocatoriaRepository,
                            PostulacionRepository postulacionRepository, CvService cvService, Clock clock,
                            PlatformTransactionManager transactionManager) {
        this.empresaActual = empresaActual;
        this.convocatoriaRepository = convocatoriaRepository;
        this.postulacionRepository = postulacionRepository;
        this.cvService = cvService;
        this.clock = clock;
        this.lectura = new TransactionTemplate(transactionManager);
        this.lectura.setReadOnly(true);
    }

    @Transactional(readOnly = true)
    public List<CandidatoResponse> candidatos(String correo, Long idConvocatoria) {
        Long idEmpresa = empresaActual.obtener(correo).empresa().getId();
        Convocatoria convocatoria = convocatoriaRepository.findById(idConvocatoria)
                .filter(c -> c.getEmpresa().getId().equals(idEmpresa))
                .orElseThrow(() -> new ResourceNotFoundException("Convocatoria no encontrada"));
        return postulacionRepository.deConvocatoria(convocatoria.getId()).stream()
                .map(CandidatoService::candidato)
                .toList();
    }

    @Transactional
    public CandidatoResponse cambiarEstado(String correo, Long idPostulacion, EstadoPostulacion nuevo) {
        Postulacion postulacion = buscarPropia(idPostulacion, empresaActual.obtener(correo).empresa().getId());
        postulacion.cambiarEstado(nuevo, LocalDateTime.now(clock));
        return candidato(postulacion);
    }

    public UrlTemporalResponse urlCv(String correo, Long idPostulacion) {
        String clave = lectura.execute(status -> {
            Postulacion p = buscarPropia(idPostulacion, empresaActual.obtener(correo).empresa().getId());
            return CvService.claveVigente(p.getPostulante())
                    .orElseThrow(() -> new ResourceNotFoundException("El candidato no tiene CV."));
        });
        return cvService.urlTemporal(clave);
    }

    private Postulacion buscarPropia(Long idPostulacion, Long idEmpresa) {
        return postulacionRepository.findById(idPostulacion)
                .filter(p -> p.getConvocatoria().getEmpresa().getId().equals(idEmpresa))
                .orElseThrow(() -> new ResourceNotFoundException("Postulación no encontrada"));
    }

    static CandidatoResponse candidato(Postulacion p) {
        Postulante postulante = p.getPostulante();
        Persona persona = postulante.getPersona();
        return new CandidatoResponse(
                p.getId(), persona.getNombres(), persona.getApellidos(), persona.getUsuario().getCorreo(),
                persona.getTelefono(), persona.getPais(), postulante.getResumenProfesional(),
                CvService.claveVigente(postulante).isPresent(),
                p.getEstado(), p.getFechaPostulacion(), p.getFechaCambioEstado());
    }
}
