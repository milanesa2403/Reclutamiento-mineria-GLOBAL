package com.mineria.reclutamiento.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mineria.reclutamiento.core.config.CognitoProperties;
import com.mineria.reclutamiento.core.security.CognitoAutenticacion;
import com.mineria.reclutamiento.core.security.SecurityConfig;
import com.mineria.reclutamiento.modules.auth.repository.UsuarioRepository;
import com.mineria.reclutamiento.modules.convocatoria.controller.ConvocatoriaEmpresaController;
import com.mineria.reclutamiento.modules.convocatoria.controller.ConvocatoriaPublicaController;
import com.mineria.reclutamiento.modules.convocatoria.service.ConvocatoriaEmpresaService;
import com.mineria.reclutamiento.modules.convocatoria.service.ConvocatoriaPublicaService;
import com.mineria.reclutamiento.modules.documento.dto.UrlTemporalResponse;
import com.mineria.reclutamiento.modules.empresa.controller.EmpresaController;
import com.mineria.reclutamiento.modules.empresa.dto.response.EmpresaPerfilResponse;
import com.mineria.reclutamiento.modules.empresa.service.EmpresaService;
import com.mineria.reclutamiento.modules.postulacion.controller.CandidatoController;
import com.mineria.reclutamiento.modules.postulacion.controller.PostulacionController;
import com.mineria.reclutamiento.modules.postulacion.entity.EstadoPostulacion;
import com.mineria.reclutamiento.modules.postulacion.service.CandidatoService;
import com.mineria.reclutamiento.modules.postulacion.service.PostulacionService;
import com.mineria.reclutamiento.modules.postulante.controller.PostulanteController;
import com.mineria.reclutamiento.modules.postulante.dto.request.ActualizarPostulanteRequest;
import com.mineria.reclutamiento.modules.postulante.dto.response.PerfilPostulanteResponse;
import com.mineria.reclutamiento.modules.postulante.service.CvService;
import com.mineria.reclutamiento.modules.postulante.service.PostulanteService;
import com.mineria.reclutamiento.modules.ubigeo.controller.UbigeoController;
import com.mineria.reclutamiento.modules.ubigeo.repository.UbigeoRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(controllers = {
        PostulanteController.class, EmpresaController.class, PostulacionController.class,
        CandidatoController.class, ConvocatoriaEmpresaController.class, ConvocatoriaPublicaController.class,
        UbigeoController.class})
@Import({SecurityConfig.class, CognitoAutenticacion.class})
@EnableConfigurationProperties(CognitoProperties.class)
@TestPropertySource(properties = {
        "app.cognito.issuer-uri=https://cognito-idp.us-east-2.amazonaws.com/us-east-2_prueba",
        "app.cognito.client-id=cliente-prueba",
        "app.cors.allowed-origins=http://localhost:5173"
})
class AutorizacionEndpointsTest {

    private static final String CORREO_POSTULANTE = "postulante@prueba.com";
    private static final String CORREO_EMPRESA = "empresa@prueba.com";

    @Autowired MockMvc mvc;

    @MockitoBean UsuarioRepository usuarioRepository;
    @MockitoBean PostulanteService postulanteService;
    @MockitoBean CvService cvService;
    @MockitoBean EmpresaService empresaService;
    @MockitoBean PostulacionService postulacionService;
    @MockitoBean CandidatoService candidatoService;
    @MockitoBean ConvocatoriaEmpresaService convocatoriaEmpresaService;
    @MockitoBean ConvocatoriaPublicaService convocatoriaPublicaService;
    @MockitoBean UbigeoRepository ubigeoRepository;

    private MockHttpServletRequestBuilder como(MockHttpServletRequestBuilder req, String correo, String rol) {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "RS256").claim("email", correo).claim("token_use", "id")
                .build();
        return req.with(authentication(new JwtAuthenticationToken(jwt,
                List.of(new SimpleGrantedAuthority("ROLE_" + rol)), correo)));
    }

    private static PerfilPostulanteResponse perfil(String telefono) {
        return new PerfilPostulanteResponse("PE", "DNI", "12345678", "Ana", "Quispe", CORREO_POSTULANTE, telefono,
                null, null, true);
    }

    @Test
    void me_get_usaLaIdentidadDelToken() throws Exception {
        when(postulanteService.obtenerMiPerfil(CORREO_POSTULANTE)).thenReturn(perfil("987654321"));

        mvc.perform(como(get("/api/postulantes/me"), CORREO_POSTULANTE, "POSTULANTE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dni").value("12345678"))
                .andExpect(jsonPath("$.data.tieneCv").value(true));

        verify(postulanteService).obtenerMiPerfil(CORREO_POSTULANTE);
    }

    @Test
    void me_soloRolPostulante() throws Exception {
        mvc.perform(como(get("/api/postulantes/me"), CORREO_EMPRESA, "EMPRESA")).andExpect(status().isForbidden());
        mvc.perform(get("/api/postulantes/me")).andExpect(status().isUnauthorized());
        verifyNoInteractions(postulanteService);
    }

    @Test
    void me_put_actualizaSoloElPerfilDelToken() throws Exception {
        when(postulanteService.actualizarMiPerfil(eq(CORREO_POSTULANTE), any())).thenReturn(perfil("911222333"));

        mvc.perform(como(put("/api/postulantes/me"), CORREO_POSTULANTE, "POSTULANTE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"telefono\":\"911 222 333\",\"direccion\":\"Av. Minera 123\",\"dni\":\"99999999\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.telefono").value("911222333"));

        ArgumentCaptor<ActualizarPostulanteRequest> captor = ArgumentCaptor.forClass(ActualizarPostulanteRequest.class);
        verify(postulanteService).actualizarMiPerfil(eq(CORREO_POSTULANTE), captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().telefono()).isEqualTo("911 222 333");
    }

    @Test
    void me_put_validaEnBackend() throws Exception {
        mvc.perform(como(put("/api/postulantes/me"), CORREO_POSTULANTE, "POSTULANTE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"telefono\":\"abc\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.telefono").exists());
        verifyNoInteractions(postulanteService);
    }

    @Test
    void cv_soloElPostulanteDelToken() throws Exception {
        when(postulanteService.obtenerMiPerfil(CORREO_POSTULANTE)).thenReturn(perfil("987654321"));
        MockMultipartFile archivo = new MockMultipartFile("archivo", "cv.pdf", "application/pdf", "%PDF-1.4".getBytes());

        mvc.perform(como(multipart("/api/postulantes/me/cv").file(archivo), CORREO_POSTULANTE, "POSTULANTE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("CV subido correctamente"));
        verify(cvService).subir(eq(CORREO_POSTULANTE), any());

        when(cvService.url(CORREO_POSTULANTE)).thenReturn(new UrlTemporalResponse("https://s3/cv", 300));
        mvc.perform(como(get("/api/postulantes/me/cv/url"), CORREO_POSTULANTE, "POSTULANTE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.url").value("https://s3/cv"));

        mvc.perform(como(multipart("/api/postulantes/me/cv").file(archivo), CORREO_EMPRESA, "EMPRESA"))
                .andExpect(status().isForbidden());
    }

    @Test
    void empresaPerfil_soloRolEmpresa_yUsaLaEmpresaDelToken() throws Exception {
        mvc.perform(como(get("/api/empresa/perfil"), CORREO_POSTULANTE, "POSTULANTE")).andExpect(status().isForbidden());

        when(empresaService.perfilDe(CORREO_EMPRESA)).thenReturn(new EmpresaPerfilResponse(1L, "PE", "20123456789",
                "Minera", null, null, CORREO_EMPRESA, "Cobre", "Luis", "Rojas", "Gerente"));
        mvc.perform(como(get("/api/empresa/perfil"), CORREO_EMPRESA, "EMPRESA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.razonSocial").value("Minera"));
        verify(empresaService).perfilDe(CORREO_EMPRESA);
    }

    @Test
    void postular_soloPostulante_yConElCorreoDelToken() throws Exception {
        mvc.perform(como(post("/api/postulaciones"), CORREO_EMPRESA, "EMPRESA")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"idConvocatoria\":5}"))
                .andExpect(status().isForbidden());

        mvc.perform(como(post("/api/postulaciones"), CORREO_POSTULANTE, "POSTULANTE")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        mvc.perform(como(post("/api/postulaciones"), CORREO_POSTULANTE, "POSTULANTE")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"idConvocatoria\":5}"))
                .andExpect(status().isCreated());
        verify(postulacionService).postular(eq(CORREO_POSTULANTE), any());

        mvc.perform(como(get("/api/postulaciones/mias"), CORREO_POSTULANTE, "POSTULANTE")).andExpect(status().isOk());
        verify(postulacionService).misPostulaciones(CORREO_POSTULANTE);
    }

    @Test
    void candidatos_soloEmpresa_yConElCorreoDelToken() throws Exception {
        mvc.perform(como(get("/api/empresa/convocatorias/3/postulaciones"), CORREO_POSTULANTE, "POSTULANTE"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(candidatoService);

        mvc.perform(como(get("/api/empresa/convocatorias/3/postulaciones"), CORREO_EMPRESA, "EMPRESA"))
                .andExpect(status().isOk());
        verify(candidatoService).candidatos(CORREO_EMPRESA, 3L);

        mvc.perform(como(patch("/api/empresa/postulaciones/9/estado"), CORREO_EMPRESA, "EMPRESA")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"ENTREVISTA\"}"))
                .andExpect(status().isOk());
        verify(candidatoService).cambiarEstado(CORREO_EMPRESA, 9L, EstadoPostulacion.ENTREVISTA);

        when(candidatoService.urlCv(CORREO_EMPRESA, 9L)).thenReturn(new UrlTemporalResponse("https://s3/cv", 300));
        mvc.perform(como(get("/api/empresa/postulaciones/9/cv/url"), CORREO_EMPRESA, "EMPRESA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.url").value("https://s3/cv"));
    }

    @Test
    void convocatoriasDeLaEmpresa_soloEmpresa_conLaEmpresaDelToken() throws Exception {
        mvc.perform(como(get("/api/empresa/convocatorias"), CORREO_POSTULANTE, "POSTULANTE"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(convocatoriaEmpresaService);

        mvc.perform(como(get("/api/empresa/convocatorias"), CORREO_EMPRESA, "EMPRESA")).andExpect(status().isOk());
        verify(convocatoriaEmpresaService).listar(CORREO_EMPRESA);

        mvc.perform(como(post("/api/empresa/convocatorias"), CORREO_EMPRESA, "EMPRESA")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.puesto").exists());

        mvc.perform(como(post("/api/empresa/convocatorias/4/cerrar"), CORREO_EMPRESA, "EMPRESA"))
                .andExpect(status().isOk());
        verify(convocatoriaEmpresaService).cerrar(CORREO_EMPRESA, 4L);
    }

    @Test
    void convocatoriasPublicas_sinSesion() throws Exception {
        mvc.perform(get("/api/public/convocatorias")).andExpect(status().isOk());
        verify(convocatoriaPublicaService).buscar(any());
    }
}
