package com.mineria.reclutamiento.modules.postulacion.controller;

import com.mineria.reclutamiento.core.response.ApiResponse;
import com.mineria.reclutamiento.modules.documento.dto.UrlTemporalResponse;
import com.mineria.reclutamiento.modules.postulacion.dto.request.EstadoRequest;
import com.mineria.reclutamiento.modules.postulacion.dto.response.CandidatoResponse;
import com.mineria.reclutamiento.modules.postulacion.service.CandidatoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/empresa")
@PreAuthorize("hasRole('EMPRESA')")
public class CandidatoController {

    private final CandidatoService service;

    public CandidatoController(CandidatoService service) {
        this.service = service;
    }

    @GetMapping("/convocatorias/{idConvocatoria}/postulaciones")
    public ApiResponse<List<CandidatoResponse>> candidatos(Authentication authentication, @PathVariable Long idConvocatoria) {
        return ApiResponse.ok(service.candidatos(authentication.getName(), idConvocatoria));
    }

    @PatchMapping("/postulaciones/{id}/estado")
    public ApiResponse<CandidatoResponse> cambiarEstado(Authentication authentication, @PathVariable Long id,
                                                        @Valid @RequestBody EstadoRequest request) {
        return ApiResponse.ok("Estado actualizado", service.cambiarEstado(authentication.getName(), id, request.estado()));
    }

    @GetMapping("/postulaciones/{id}/cv/url")
    public ApiResponse<UrlTemporalResponse> urlCv(Authentication authentication, @PathVariable Long id) {
        return ApiResponse.ok(service.urlCv(authentication.getName(), id));
    }
}
