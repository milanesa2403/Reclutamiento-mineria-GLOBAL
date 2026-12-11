package com.mineria.reclutamiento.modules.postulante.controller;

import com.mineria.reclutamiento.core.response.ApiResponse;
import com.mineria.reclutamiento.modules.documento.dto.UrlTemporalResponse;
import com.mineria.reclutamiento.modules.postulante.dto.request.ActualizarPostulanteRequest;
import com.mineria.reclutamiento.modules.postulante.dto.response.PerfilPostulanteResponse;
import com.mineria.reclutamiento.modules.postulante.service.CvService;
import com.mineria.reclutamiento.modules.postulante.service.PostulanteService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/postulantes/me")
@PreAuthorize("hasRole('POSTULANTE')")
public class PostulanteController {

    private final PostulanteService postulanteService;
    private final CvService cvService;

    public PostulanteController(PostulanteService postulanteService, CvService cvService) {
        this.postulanteService = postulanteService;
        this.cvService = cvService;
    }

    @GetMapping
    public ApiResponse<PerfilPostulanteResponse> miPerfil(Authentication authentication) {
        return ApiResponse.ok(postulanteService.obtenerMiPerfil(authentication.getName()));
    }

    @PutMapping
    public ApiResponse<PerfilPostulanteResponse> actualizarMiPerfil(Authentication authentication,
                                                                    @Valid @RequestBody ActualizarPostulanteRequest request) {
        return ApiResponse.ok("Datos actualizados",
                postulanteService.actualizarMiPerfil(authentication.getName(), request));
    }

    @PostMapping(path = "/cv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<PerfilPostulanteResponse> subirCv(Authentication authentication,
                                                         @RequestParam("archivo") MultipartFile archivo) {
        cvService.subir(authentication.getName(), archivo);
        return ApiResponse.ok("CV subido correctamente", postulanteService.obtenerMiPerfil(authentication.getName()));
    }

    @GetMapping("/cv/url")
    public ApiResponse<UrlTemporalResponse> urlCv(Authentication authentication) {
        return ApiResponse.ok(cvService.url(authentication.getName()));
    }
}
