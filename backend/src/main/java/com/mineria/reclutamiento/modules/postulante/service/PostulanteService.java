package com.mineria.reclutamiento.modules.postulante.service;

import com.mineria.reclutamiento.core.exception.DuplicateResourceException;
import com.mineria.reclutamiento.core.exception.ResourceNotFoundException;
import com.mineria.reclutamiento.modules.auth.entity.Usuario;
import com.mineria.reclutamiento.modules.auth.repository.UsuarioRepository;
import com.mineria.reclutamiento.modules.persona.dto.IdentidadPersona;
import com.mineria.reclutamiento.modules.persona.entity.Persona;
import com.mineria.reclutamiento.modules.persona.repository.PersonaRepository;
import com.mineria.reclutamiento.modules.postulante.dto.request.ActualizarPostulanteRequest;
import com.mineria.reclutamiento.modules.postulante.dto.request.PostulanteRequest;
import com.mineria.reclutamiento.modules.postulante.dto.response.PerfilPostulanteResponse;
import com.mineria.reclutamiento.modules.postulante.entity.Postulante;
import com.mineria.reclutamiento.modules.postulante.repository.PostulanteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostulanteService {

    private final PostulanteRepository postulanteRepository;
    private final PersonaRepository personaRepository;
    private final UsuarioRepository usuarioRepository;

    public PostulanteService(PostulanteRepository postulanteRepository,
                             PersonaRepository personaRepository,
                             UsuarioRepository usuarioRepository) {
        this.postulanteRepository = postulanteRepository;
        this.personaRepository = personaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public void registrarDatos(Long usuarioId, PostulanteRequest request, IdentidadPersona identidad) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + usuarioId));

        Persona persona = new Persona();
        persona.setUsuario(usuario);
        persona.setPais(identidad.pais());
        persona.setTipoDocumento(identidad.tipoDocumento());
        persona.setDni(identidad.numeroDocumento());
        persona.setNombres(identidad.nombres());
        persona.setApellidos(identidad.apellidos());
        persona.setTelefono(request.telefono().trim());

        Postulante postulante = new Postulante();
        postulante.setPersona(personaRepository.save(persona));
        postulante.setResumenProfesional(textoOpcional(request.resumenProfesional()));
        postulanteRepository.save(postulante);
    }

    @Transactional(readOnly = true)
    public PerfilPostulanteResponse obtenerMiPerfil(String correo) {
        return aPerfil(postulanteDe(correo));
    }

    @Transactional
    public PerfilPostulanteResponse actualizarMiPerfil(String correo, ActualizarPostulanteRequest request) {
        Postulante postulante = postulanteDe(correo);
        Persona persona = postulante.getPersona();

        String telefono = request.telefono().trim();
        if (personaRepository.existsByTelefonoAndIdPersonaNot(telefono, persona.getIdPersona())) {
            throw new DuplicateResourceException("Ese teléfono ya está registrado por otra persona.");
        }

        persona.setTelefono(telefono);
        persona.setDireccion(textoOpcional(request.direccion()));
        postulante.setResumenProfesional(textoOpcional(request.resumenProfesional()));
        return aPerfil(postulante);
    }

    public Postulante postulanteDe(String correo) {
        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
        Persona persona = personaRepository.findByUsuarioId(usuario.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Tu cuenta no tiene datos personales registrados"));
        return postulanteRepository.findByPersonaIdPersona(persona.getIdPersona())
                .orElseThrow(() -> new ResourceNotFoundException("Tu cuenta no tiene un perfil de postulante"));
    }

    private PerfilPostulanteResponse aPerfil(Postulante postulante) {
        Persona persona = postulante.getPersona();
        return new PerfilPostulanteResponse(
                persona.getPais(),
                persona.getTipoDocumento() != null ? persona.getTipoDocumento().name() : null,
                persona.getDni(),
                persona.getNombres(),
                persona.getApellidos(),
                persona.getUsuario().getCorreo(),
                persona.getTelefono(),
                persona.getDireccion(),
                postulante.getResumenProfesional(),
                CvService.claveVigente(postulante).isPresent());
    }

    private static String textoOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }
}
