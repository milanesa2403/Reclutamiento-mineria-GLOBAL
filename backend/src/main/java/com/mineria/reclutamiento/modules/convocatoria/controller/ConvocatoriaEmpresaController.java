package com.mineria.reclutamiento.modules.convocatoria.controller;

import com.mineria.reclutamiento.core.response.ApiResponse;
import com.mineria.reclutamiento.modules.convocatoria.dto.ConvocatoriaRequest;
import com.mineria.reclutamiento.modules.convocatoria.dto.ConvocatoriaResponse;
import com.mineria.reclutamiento.modules.convocatoria.service.ConvocatoriaEmpresaService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/empresa/convocatorias")
@PreAuthorize("hasRole('EMPRESA')")
public class ConvocatoriaEmpresaController {

    private final ConvocatoriaEmpresaService service;

    public ConvocatoriaEmpresaController(ConvocatoriaEmpresaService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<ConvocatoriaResponse>> listar(Authentication auth) {
        return ApiResponse.ok(service.listar(auth.getName()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ConvocatoriaResponse>> publicar(Authentication auth,
                                                                      @Valid @RequestBody ConvocatoriaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Convocatoria publicada", service.publicar(auth.getName(), request)));
    }

    @PostMapping("/{id}/cerrar")
    public ApiResponse<ConvocatoriaResponse> cerrar(Authentication auth, @PathVariable Long id) {
        return ApiResponse.ok("Convocatoria cerrada", service.cerrar(auth.getName(), id));
    }
}
