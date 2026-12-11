package com.mineria.reclutamiento.modules.postulante.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mineria.reclutamiento.core.exception.DuplicateResourceException;
import com.mineria.reclutamiento.core.exception.ResourceNotFoundException;
import com.mineria.reclutamiento.modules.auth.entity.Rol;
import com.mineria.reclutamiento.modules.auth.entity.Usuario;
import com.mineria.reclutamiento.modules.auth.repository.UsuarioRepository;
import com.mineria.reclutamiento.modules.persona.dto.IdentidadPersona;
import com.mineria.reclutamiento.modules.persona.entity.Persona;
import com.mineria.reclutamiento.modules.persona.entity.TipoDocumentoIdentidad;
import com.mineria.reclutamiento.modules.persona.repository.PersonaRepository;
import com.mineria.reclutamiento.modules.postulante.dto.request.ActualizarPostulanteRequest;
import com.mineria.reclutamiento.modules.postulante.dto.request.PostulanteRequest;
import com.mineria.reclutamiento.modules.postulante.dto.response.PerfilPostulanteResponse;
import com.mineria.reclutamiento.modules.postulante.entity.Postulante;
import com.mineria.reclutamiento.modules.postulante.repository.PostulanteRepository;
import com.mineria.reclutamiento.soporte.Datos;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PostulanteServiceTest {

    static final String CORREO = "ana@prueba.pe";

    @Mock PostulanteRepository postulanteRepository;
    @Mock PersonaRepository personaRepository;
    @Mock UsuarioRepository usuarioRepository;

    PostulanteService service;
    Usuario usuario;
    Postulante postulante;

    @BeforeEach
    void setUp() {
        service = new PostulanteService(postulanteRepository, personaRepository, usuarioRepository);
        usuario = Datos.usuario(7L, CORREO, Rol.POSTULANTE);
        postulante = Datos.postulante(3L, usuario, Datos.CV);
        when(usuarioRepository.findByCorreo(CORREO)).thenReturn(Optional.of(usuario));
        when(personaRepository.findByUsuarioId(7L)).thenReturn(Optional.of(postulante.getPersona()));
        when(postulanteRepository.findByPersonaIdPersona(10L)).thenReturn(Optional.of(postulante));
    }

    @Test
    void registraConLaIdentidadValidada() {
        when(usuarioRepository.findById(7L)).thenReturn(Optional.of(usuario));
        when(personaRepository.save(any(Persona.class))).thenAnswer(inv -> inv.getArgument(0));

        service.registrarDatos(7L,
                new PostulanteRequest("BO", TipoDocumentoIdentidad.CEDULA, "1234567", "X", "Y", " 987654321 ", " "),
                new IdentidadPersona("BO", TipoDocumentoIdentidad.CEDULA, "1234567", "JUAN", "PEREZ"));

        ArgumentCaptor<Persona> persona = ArgumentCaptor.forClass(Persona.class);
        verify(personaRepository).save(persona.capture());
        assertThat(persona.getValue().getNombres()).isEqualTo("JUAN");
        assertThat(persona.getValue().getPais()).isEqualTo("BO");
        assertThat(persona.getValue().getTelefono()).isEqualTo("987654321");
        ArgumentCaptor<Postulante> nuevo = ArgumentCaptor.forClass(Postulante.class);
        verify(postulanteRepository).save(nuevo.capture());
        assertThat(nuevo.getValue().getUrlCv()).isNull();
        assertThat(nuevo.getValue().getResumenProfesional()).isNull();
    }

    @Test
    void registroConUsuarioInexistente() {
        PostulanteRequest req = new PostulanteRequest("PE", TipoDocumentoIdentidad.DNI, "12345678", "A", "B",
                "987654321", null);
        IdentidadPersona id = new IdentidadPersona("PE", TipoDocumentoIdentidad.DNI, "12345678", "A", "B");
        assertThatThrownBy(() -> service.registrarDatos(99L, req, id))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void miPerfilIndicaSiTieneCv() {
        PerfilPostulanteResponse r = service.obtenerMiPerfil(CORREO);
        assertThat(r.nombres()).isEqualTo("ANA");
        assertThat(r.correo()).isEqualTo(CORREO);
        assertThat(r.tieneCv()).isTrue();

        postulante.setUrlCv(null);
        assertThat(service.obtenerMiPerfil(CORREO).tieneCv()).isFalse();
    }

    @Test
    void actualizaTelefonoDireccionYResumen() {
        PerfilPostulanteResponse r = service.actualizarMiPerfil(CORREO,
                new ActualizarPostulanteRequest(" 999888777 ", " Av. Sol 1 ", "Operador con 5 años"));
        assertThat(r.telefono()).isEqualTo("999888777");
        assertThat(r.direccion()).isEqualTo("Av. Sol 1");
        assertThat(r.resumenProfesional()).isEqualTo("Operador con 5 años");
    }

    @Test
    void noPermiteUnTelefonoDeOtraPersona() {
        when(personaRepository.existsByTelefonoAndIdPersonaNot("999888777", 10L)).thenReturn(true);
        assertThatThrownBy(() -> service.actualizarMiPerfil(CORREO,
                new ActualizarPostulanteRequest("999888777", null, null)))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void cuentaSinPerfilDePostulante() {
        when(postulanteRepository.findByPersonaIdPersona(10L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.postulanteDe(CORREO)).isInstanceOf(ResourceNotFoundException.class);
        when(personaRepository.findByUsuarioId(7L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.postulanteDe(CORREO)).isInstanceOf(ResourceNotFoundException.class);
        when(usuarioRepository.findByCorreo(CORREO)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.postulanteDe(CORREO)).isInstanceOf(ResourceNotFoundException.class);
    }
}
