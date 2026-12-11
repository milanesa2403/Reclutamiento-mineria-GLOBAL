package com.mineria.reclutamiento.modules.postulante.service;

import com.mineria.reclutamiento.core.exception.ResourceNotFoundException;
import com.mineria.reclutamiento.modules.documento.dto.UrlTemporalResponse;
import com.mineria.reclutamiento.modules.documento.entity.TipoDocumento;
import com.mineria.reclutamiento.modules.documento.service.ColaCvService;
import com.mineria.reclutamiento.modules.documento.service.DocumentoService;
import com.mineria.reclutamiento.modules.postulante.entity.Postulante;
import com.mineria.reclutamiento.modules.postulante.repository.PostulanteRepository;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CvService {

    private static final Pattern RUTA_CV =
            Pattern.compile("^cvs/cv/(\\d+)/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.pdf$");

    private final PostulanteService postulanteService;
    private final PostulanteRepository postulanteRepository;
    private final DocumentoService documentoService;
    private final ColaCvService colaCv;
    private final TransactionTemplate transaccion;
    private final TransactionTemplate lectura;

    public CvService(PostulanteService postulanteService, PostulanteRepository postulanteRepository,
                     DocumentoService documentoService, ColaCvService colaCv,
                     PlatformTransactionManager transactionManager) {
        this.postulanteService = postulanteService;
        this.postulanteRepository = postulanteRepository;
        this.documentoService = documentoService;
        this.colaCv = colaCv;
        this.transaccion = new TransactionTemplate(transactionManager);
        this.lectura = new TransactionTemplate(transactionManager);
        this.lectura.setReadOnly(true);
    }

    public void subir(String correo, MultipartFile archivo) {
        Contexto ctx = lectura.execute(status -> contexto(correo));
        DocumentoService.ArchivoValidado validado = documentoService.validar(archivo, Set.of(DocumentoService.PDF));
        String clave = documentoService.subirAlAlmacenamiento(ctx.idUsuario(), TipoDocumento.CV, validado);

        String anterior;
        try {
            anterior = transaccion.execute(status -> {
                Postulante postulante = postulanteRepository.bloquear(ctx.idPostulante())
                        .orElseThrow(() -> new ResourceNotFoundException("Tu cuenta no tiene un perfil de postulante"));
                String previo = postulante.getUrlCv();
                postulante.setUrlCv(clave);
                return previo;
            });
        } catch (RuntimeException e) {
            documentoService.borrarArchivo(clave);
            throw e;
        }
        if (esRutaPropia(anterior, ctx.idUsuario()) && !anterior.equals(clave)) {
            documentoService.borrarArchivo(anterior);
        }
        colaCv.enviar(documentoService.bucket(), clave, "postulante-" + ctx.idPostulante());
    }

    public UrlTemporalResponse url(String correo) {
        String clave = lectura.execute(status -> claveVigente(postulanteService.postulanteDe(correo)).orElse(null));
        if (clave == null) {
            throw new ResourceNotFoundException("Aún no subiste tu CV.");
        }
        return urlTemporal(clave);
    }

    public UrlTemporalResponse urlTemporal(String clave) {
        return new UrlTemporalResponse(documentoService.urlFirmada(clave), documentoService.segundosUrlFirmada());
    }

    public static Optional<String> claveVigente(Postulante postulante) {
        String clave = postulante.getUrlCv();
        Long idUsuario = postulante.getPersona().getUsuario().getId();
        return esRutaPropia(clave, idUsuario) ? Optional.of(clave) : Optional.empty();
    }

    static boolean esRutaPropia(String clave, Long idUsuario) {
        if (clave == null || idUsuario == null) {
            return false;
        }
        var m = RUTA_CV.matcher(clave);
        return m.matches() && m.group(1).equals(idUsuario.toString());
    }

    private record Contexto(Long idPostulante, Long idUsuario) {
    }

    private Contexto contexto(String correo) {
        Postulante postulante = postulanteService.postulanteDe(correo);
        return new Contexto(postulante.getIdPostulante(), postulante.getPersona().getUsuario().getId());
    }
}
