package com.mineria.reclutamiento.modules.postulante.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mineria.reclutamiento.core.exception.ResourceNotFoundException;
import com.mineria.reclutamiento.modules.auth.entity.Rol;
import com.mineria.reclutamiento.modules.documento.entity.TipoDocumento;
import com.mineria.reclutamiento.modules.documento.service.ColaCvService;
import com.mineria.reclutamiento.modules.documento.service.DocumentoService;
import com.mineria.reclutamiento.modules.documento.dto.UrlTemporalResponse;
import com.mineria.reclutamiento.modules.postulante.entity.Postulante;
import com.mineria.reclutamiento.modules.postulante.repository.PostulanteRepository;
import com.mineria.reclutamiento.soporte.Datos;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.PlatformTransactionManager;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CvServiceTest {

    static final String CORREO = "ana@prueba.pe";
    static final String NUEVA = "cvs/cv/7/22222222-2222-2222-2222-222222222222.pdf";

    @Mock PostulanteService postulanteService;
    @Mock PostulanteRepository postulanteRepository;
    @Mock DocumentoService documentoService;
    @Mock ColaCvService colaCv;

    CvService service;
    Postulante postulante;
    MockMultipartFile archivo = new MockMultipartFile("archivo", "cv.pdf", "application/pdf", "%PDF-1.7".getBytes());
    DocumentoService.ArchivoValidado validado =
            new DocumentoService.ArchivoValidado("cv.pdf", DocumentoService.PDF, "pdf", new byte[]{1}, "hash");

    @BeforeEach
    void setUp() {
        service = new CvService(postulanteService, postulanteRepository, documentoService, colaCv,
                mock(PlatformTransactionManager.class));
        postulante = Datos.postulante(3L, Datos.usuario(7L, CORREO, Rol.POSTULANTE), Datos.CV);
        when(postulanteService.postulanteDe(CORREO)).thenReturn(postulante);
        when(postulanteRepository.bloquear(3L)).thenReturn(Optional.of(postulante));
        when(documentoService.validar(eq(archivo), any())).thenReturn(validado);
        when(documentoService.subirAlAlmacenamiento(7L, TipoDocumento.CV, validado)).thenReturn(NUEVA);
        when(documentoService.bucket()).thenReturn("bucket-cv");
    }

    @Test
    void subeElCvBorraElAnteriorYAvisaALaCola() {
        service.subir(CORREO, archivo);

        assertThat(postulante.getUrlCv()).isEqualTo(NUEVA);
        verify(documentoService).borrarArchivo(Datos.CV);
        verify(colaCv).enviar("bucket-cv", NUEVA, "postulante-3");
    }

    @Test
    void siFallaLaBaseBorraElArchivoSubidoYNoAvisaALaCola() {
        when(postulanteRepository.bloquear(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.subir(CORREO, archivo)).isInstanceOf(ResourceNotFoundException.class);
        verify(documentoService).borrarArchivo(NUEVA);
        verify(colaCv, never()).enviar(anyString(), anyString(), anyString());
    }

    @Test
    void noBorraUnaRutaAnteriorQueNoEsDelUsuario() {
        postulante.setUrlCv("https://otro-sitio/cv.pdf");
        service.subir(CORREO, archivo);
        verify(documentoService, never()).borrarArchivo("https://otro-sitio/cv.pdf");
    }

    @Test
    void entregaUrlTemporalDelCvPropio() {
        when(documentoService.urlFirmada(Datos.CV)).thenReturn("https://s3/firmada");
        when(documentoService.segundosUrlFirmada()).thenReturn(300);

        UrlTemporalResponse r = service.url(CORREO);

        assertThat(r.url()).isEqualTo("https://s3/firmada");
        assertThat(r.expiraEnSegundos()).isEqualTo(300);
    }

    @Test
    void sinCvAvisaQueAunNoLoSubio() {
        postulante.setUrlCv(null);
        assertThatThrownBy(() -> service.url(CORREO)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void soloAceptaRutasDelPropioUsuario() {
        assertThat(CvService.esRutaPropia(Datos.CV, 7L)).isTrue();
        assertThat(CvService.esRutaPropia(Datos.CV, 8L)).isFalse();
        assertThat(CvService.esRutaPropia("cvs/cv/7/../8/x.pdf", 7L)).isFalse();
        assertThat(CvService.esRutaPropia(null, 7L)).isFalse();
        assertThat(CvService.esRutaPropia(Datos.CV, null)).isFalse();
    }
}
