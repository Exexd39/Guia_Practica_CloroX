package cloroapp.usuario.service;

import cloroapp.usuario.dto.PerfilRequest;
import cloroapp.usuario.dto.RecuperarRequest;
import cloroapp.usuario.dto.RegistroRequest;
import cloroapp.usuario.dto.UsuarioRequest;
import cloroapp.usuario.model.Rol;
import cloroapp.usuario.model.Usuario;
import cloroapp.usuario.repository.UsuarioRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UsuarioService {

    private final UsuarioRepository repo;

    public UsuarioService(UsuarioRepository repo) {
        this.repo = repo;
    }

    public Usuario login(String correo, String clave) {
        return repo.findByCorreoIgnoreCase(correo.trim())
                .filter(u -> u.getClave().equals(clave))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Correo o clave incorrectos"));
    }

    public Usuario obtener(String id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    public List<Usuario> listar() {
        return repo.findAll();
    }

    public Usuario crear(UsuarioRequest datos) {
        if (datos.clave() == null || datos.clave().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "La clave es obligatoria");
        }
        validarCorreoLibre(datos.correo(), null);
        Usuario u = new Usuario(
                UUID.randomUUID().toString(),
                datos.nombre().trim(),
                datos.correo().trim(),
                datos.clave(),
                datos.rol(),
                datos.granjasAsignadas());
        return repo.save(u);
    }

    public Usuario registrar(RegistroRequest datos) {
        validarCorreoLibre(datos.correo(), null);
        Usuario u = new Usuario(
                UUID.randomUUID().toString(),
                datos.nombre().trim(),
                datos.correo().trim(),
                datos.clave(),
                Rol.OPERARIO,
                List.of());
        u.setPregunta(datos.pregunta().trim());
        u.setRespuesta(normalizar(datos.respuesta()));
        return repo.save(u);
    }

    public String preguntaDe(String correo) {
        String pregunta = buscarPorCorreo(correo).getPregunta();
        if (pregunta == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Esta cuenta no tiene pregunta secreta");
        }
        return pregunta;
    }

    public void recuperar(RecuperarRequest datos) {
        Usuario u = buscarPorCorreo(datos.correo());
        if (u.getRespuesta() == null || !u.getRespuesta().equals(normalizar(datos.respuesta()))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La respuesta no es correcta");
        }
        u.setClave(datos.nuevaClave());
        repo.save(u);
    }

    public Usuario actualizar(String id, UsuarioRequest datos) {
        Usuario u = obtener(id);
        validarCorreoLibre(datos.correo(), id);
        u.setNombre(datos.nombre().trim());
        u.setCorreo(datos.correo().trim());
        if (datos.clave() != null && !datos.clave().isBlank()) {
            u.setClave(datos.clave());
        }
        u.setRol(datos.rol());
        u.setGranjasAsignadas(new ArrayList<>(datos.granjasAsignadas()));
        return repo.save(u);
    }

    public Usuario actualizarPerfil(String idSolicitante, String id, PerfilRequest datos) {
        if (!id.equals(idSolicitante)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes modificar tu propio perfil");
        }
        Usuario u = obtener(id);
        if (!u.getClave().equals(datos.claveActual())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La contraseña actual no es correcta");
        }
        validarCorreoLibre(datos.correo(), id);
        u.setNombre(datos.nombre().trim());
        u.setCorreo(datos.correo().trim());
        if (datos.nuevaClave() != null && !datos.nuevaClave().isBlank()) {
            u.setClave(datos.nuevaClave());
        }
        return repo.save(u);
    }

    public void eliminar(String id) {
        obtener(id);
        repo.deleteById(id);
    }

    // Verifica que quien hace la petición exista y sea ADMINISTRADOR
    public void exigirAdministrador(String idSolicitante) {
        Usuario solicitante = repo.findById(idSolicitante)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Usuario no autenticado"));
        if (solicitante.getRol() != Rol.ADMINISTRADOR) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el administrador puede gestionar usuarios");
        }
    }

    private Usuario buscarPorCorreo(String correo) {
        return repo.findByCorreoIgnoreCase(correo.trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No existe una cuenta con ese correo"));
    }

    private String normalizar(String respuesta) {
        return respuesta.trim().toLowerCase(Locale.ROOT);
    }

    private void validarCorreoLibre(String correo, String idActual) {
        repo.findByCorreoIgnoreCase(correo.trim()).ifPresent(otro -> {
            if (!otro.getId().equals(idActual)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado");
            }
        });
    }
}