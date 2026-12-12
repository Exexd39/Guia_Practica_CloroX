package cloroapp.usuario.controller;

import cloroapp.usuario.dto.LoginRequest;
import cloroapp.usuario.dto.PerfilRequest;
import cloroapp.usuario.dto.RecuperarRequest;
import cloroapp.usuario.dto.RegistroRequest;
import cloroapp.usuario.dto.UsuarioDto;
import cloroapp.usuario.dto.UsuarioRequest;
import cloroapp.usuario.service.UsuarioService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @PostMapping("/login")
    public UsuarioDto login(@Valid @RequestBody LoginRequest datos) {
        return UsuarioDto.desde(service.login(datos.correo(), datos.clave()));
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto registrar(@Valid @RequestBody RegistroRequest datos) {
        return UsuarioDto.desde(service.registrar(datos));
    }

    @GetMapping("/pregunta")
    public Map<String, String> pregunta(@RequestParam String correo) {
        return Map.of("pregunta", service.preguntaDe(correo));
    }

    @PostMapping("/recuperar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void recuperar(@Valid @RequestBody RecuperarRequest datos) {
        service.recuperar(datos);
    }

    @GetMapping("/{id}")
    public UsuarioDto obtener(@PathVariable String id) {
        return UsuarioDto.desde(service.obtener(id));
    }

    @GetMapping
    public List<UsuarioDto> listar(@RequestHeader("X-Usuario-Id") String idSolicitante) {
        service.exigirAdministrador(idSolicitante);
        return service.listar().stream().map(UsuarioDto::desde).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto crear(@RequestHeader("X-Usuario-Id") String idSolicitante,
                            @Valid @RequestBody UsuarioRequest datos) {
        service.exigirAdministrador(idSolicitante);
        return UsuarioDto.desde(service.crear(datos));
    }

    @PutMapping("/{id}")
    public UsuarioDto actualizar(@RequestHeader("X-Usuario-Id") String idSolicitante,
                                 @PathVariable String id,
                                 @Valid @RequestBody UsuarioRequest datos) {
        service.exigirAdministrador(idSolicitante);
        return UsuarioDto.desde(service.actualizar(id, datos));
    }

    @PutMapping("/{id}/perfil")
    public UsuarioDto actualizarPerfil(@RequestHeader("X-Usuario-Id") String idSolicitante,
                                       @PathVariable String id,
                                       @Valid @RequestBody PerfilRequest datos) {
        return UsuarioDto.desde(service.actualizarPerfil(idSolicitante, id, datos));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@RequestHeader("X-Usuario-Id") String idSolicitante,
                         @PathVariable String id) {
        service.exigirAdministrador(idSolicitante);
        service.eliminar(id);
    }
}