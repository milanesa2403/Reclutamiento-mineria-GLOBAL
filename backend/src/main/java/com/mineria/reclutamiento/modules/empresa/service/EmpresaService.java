package com.mineria.reclutamiento.modules.empresa.service;

import com.mineria.reclutamiento.core.validacion.DocumentoIdentidad;
import com.mineria.reclutamiento.modules.persona.dto.IdentidadPersona;
import com.mineria.reclutamiento.core.exception.BadRequestException;
import com.mineria.reclutamiento.core.exception.DuplicateResourceException;
import com.mineria.reclutamiento.core.exception.ResourceNotFoundException;
import com.mineria.reclutamiento.modules.auth.entity.Usuario;
import com.mineria.reclutamiento.modules.auth.repository.UsuarioRepository;
import com.mineria.reclutamiento.modules.empresa.dto.request.EmpresaRegistroRequest;
import com.mineria.reclutamiento.modules.empresa.dto.response.EmpresaPerfilResponse;
import com.mineria.reclutamiento.modules.empresa.entity.Empresa;
import com.mineria.reclutamiento.modules.empresa.entity.Representante;
import com.mineria.reclutamiento.modules.empresa.entity.SectorMinero;
import com.mineria.reclutamiento.modules.empresa.repository.EmpresaRepository;
import com.mineria.reclutamiento.modules.empresa.repository.RepresentanteRepository;
import com.mineria.reclutamiento.modules.persona.entity.Persona;
import com.mineria.reclutamiento.modules.persona.service.PersonaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmpresaService {

    private static final int MAX_RAZON_SOCIAL = 200;

    private final EmpresaRepository empresaRepository;
    private final RepresentanteRepository representanteEmpresaRepository;
    private final SectorMineroService sectorMineroService;
    private final PersonaService personaService;
    private final UsuarioRepository usuarioRepository;
    private final EmpresaActual empresaActual;


    public EmpresaService(
            EmpresaRepository empresaRepository,
            RepresentanteRepository representanteRepository,
            SectorMineroService sectorMineroService,
            PersonaService personaService,
            UsuarioRepository usuarioRepository,
            EmpresaActual empresaActual) {

        this.empresaRepository = empresaRepository;
        this.representanteEmpresaRepository = representanteRepository;
        this.sectorMineroService = sectorMineroService;
        this.personaService = personaService;
        this.usuarioRepository = usuarioRepository;
        this.empresaActual = empresaActual;
    }

    @Transactional
    public void registrarDatos(
            Long idUsuario,
            String correo,
            EmpresaRegistroRequest request,
            IdentidadPersona identidadRepresentante) {

        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Usuario no encontrado con ID: " + idUsuario));

        String pais = DocumentoIdentidad.normalizar(request.pais());
        String identificador = DocumentoIdentidad.normalizar(request.identificadorFiscal());
        String razonSocial = request.razonSocial().trim();

        if (existeIdentificadorFiscal(pais, identificador)) {
            throw new DuplicateResourceException(
                    "Ya existe una empresa registrada con ese identificador fiscal");
        }

        if (razonSocial.length() > MAX_RAZON_SOCIAL) {
            throw new BadRequestException("La razón social excede el largo admitido por el sistema");
        }

        SectorMinero sectorMinero =
                sectorMineroService.obtenerActivo(request.idSectorMinero());

        String telefono = request.telefono() == null || request.telefono().isBlank()
                ? null
                : request.telefono().trim();

        String direccion = textoOpcional(request.direccion());
        if (direccion != null && direccion.length() > 255) {
            direccion = direccion.substring(0, 255);
        }

        Empresa empresa = new Empresa(
                identificador,
                razonSocial,
                direccion,
                telefono,
                correo,
                sectorMinero
        );

        empresa.setPais(pais);
        empresaRepository.save(empresa);


        Persona representante = personaService.crearPersonaOficial(
                identidadRepresentante,
                request.telefonoRepresentante(),
                request.direccionRepresentante(),
                usuario
        );

        Representante representanteEmpresa = new Representante();
        representanteEmpresa.setEmpresa(empresa);
        representanteEmpresa.setPersona(representante);
        representanteEmpresa.setCargo(request.cargoRepresentante());

        representanteEmpresaRepository.save(representanteEmpresa);
    }

    public boolean existeIdentificadorFiscal(String pais, String identificador) {
        return empresaRepository.existsByPaisAndRuc(pais, identificador);
    }

    public boolean existeDocumentoRepresentante(IdentidadPersona identidad) {
        return personaService.existeDocumento(identidad);
    }

    @Transactional(readOnly = true)
    public EmpresaPerfilResponse perfilDe(String correo) {
        EmpresaActual.Contexto ctx = empresaActual.obtener(correo);
        Empresa empresa = ctx.empresa();
        Persona rep = ctx.representante().getPersona();
        var sector = empresa.getSectorMinero();
        return new EmpresaPerfilResponse(
                empresa.getId(),
                empresa.getPais(),
                empresa.getRuc(),
                empresa.getRazonSocial(),
                empresa.getDireccion(),
                empresa.getTelefono(),
                empresa.getCorreoCorporativo(),
                sector != null ? sector.getNombre() : null,
                rep.getNombres(),
                rep.getApellidos(),
                ctx.representante().getCargo());
    }

    private static String textoOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }
}
