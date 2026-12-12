package cloroapp.usuario.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cloroapp.usuario.dto.PerfilRequest;
import cloroapp.usuario.dto.RecuperarRequest;
import cloroapp.usuario.dto.RegistroRequest;
import cloroapp.usuario.dto.UsuarioRequest;
import cloroapp.usuario.model.Rol;
import cloroapp.usuario.model.Usuario;
import cloroapp.usuario.repository.UsuarioRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class UsuarioServiceTest {

    private UsuarioRepository repo;
    private UsuarioService service;

    @BeforeEach
    void setUp() {
        repo = mock(UsuarioRepository.class);
        service = new UsuarioService(repo);
    }

    private Usuario operario() {
        return new Usuario("u1", "Ana Pérez", "operario@cloro.cl", "1234", Rol.OPERARIO, List.of("g1"));
    }

    @Test
    void loginConClaveCorrectaDevuelveUsuario() {
        when(repo.findByCorreoIgnoreCase("operario@cloro.cl")).thenReturn(Optional.of(operario()));

        Usuario u = service.login("operario@cloro.cl", "1234");

        assertEquals("u1", u.getId());
    }

    @Test
    void loginConClaveIncorrectaDa401() {
        when(repo.findByCorreoIgnoreCase("operario@cloro.cl")).thenReturn(Optional.of(operario()));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.login("operario@cloro.cl", "mala"));

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    void exigirAdministradorRechazaOperarioCon403() {
        when(repo.findById("u1")).thenReturn(Optional.of(operario()));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.exigirAdministrador("u1"));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void crearConCorreoRepetidoDa409SinGuardar() {
        when(repo.findByCorreoIgnoreCase("operario@cloro.cl")).thenReturn(Optional.of(operario()));
        UsuarioRequest datos = new UsuarioRequest("Otro", "operario@cloro.cl", "1234", Rol.OPERARIO, List.of("g1"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(datos));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(repo, never()).save(any());
    }

    private Usuario conPregunta() {
        Usuario u = operario();
        u.setPregunta("¿Mascota?");
        u.setRespuesta("toby");
        return u;
    }

    private Usuario conRol(String id, Rol rol) {
        return new Usuario(id, "Prueba", id + "@cloro.cl", "1234", rol, List.of());
    }

    private void assertEstado(HttpStatus esperado, org.junit.jupiter.api.function.Executable accion) {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, accion);
        assertEquals(esperado, ex.getStatusCode());
    }

    @Test
    void registroQuedaComoOperarioSinGranjas() {
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));

        Usuario u = service.registrar(new RegistroRequest(
                "Pedro Díaz", "pedro@cloro.cl", "abcd", "¿Mascota?", "  Toby "));

        assertEquals(Rol.OPERARIO, u.getRol());
        assertEquals(List.of(), u.getGranjasAsignadas());
        assertEquals("toby", u.getRespuesta());
    }

    @Test
    void registroConCorreoRepetidoDa409SinGuardar() {
        when(repo.findByCorreoIgnoreCase("operario@cloro.cl")).thenReturn(Optional.of(operario()));

        assertEstado(HttpStatus.CONFLICT, () -> service.registrar(new RegistroRequest(
                "Otro", "operario@cloro.cl", "abcd", "¿Mascota?", "Toby")));
        verify(repo, never()).save(any());
    }

    @Test
    void preguntaDevuelveLaPreguntaDeLaCuenta() {
        when(repo.findByCorreoIgnoreCase("operario@cloro.cl")).thenReturn(Optional.of(conPregunta()));

        assertEquals("¿Mascota?", service.preguntaDe("operario@cloro.cl"));
    }

    @Test
    void preguntaDeCorreoInexistenteOSinPreguntaDa404() {
        when(repo.findByCorreoIgnoreCase("operario@cloro.cl")).thenReturn(Optional.of(operario()));

        assertEstado(HttpStatus.NOT_FOUND, () -> service.preguntaDe("nadie@cloro.cl"));
        assertEstado(HttpStatus.NOT_FOUND, () -> service.preguntaDe("operario@cloro.cl"));
    }

    @Test
    void recuperarIgnoraMayusculasYEspaciosYCambiaLaClave() {
        Usuario u = conPregunta();
        when(repo.findByCorreoIgnoreCase("operario@cloro.cl")).thenReturn(Optional.of(u));

        service.recuperar(new RecuperarRequest("operario@cloro.cl", "  TOBY ", "nueva1"));

        assertEquals("nueva1", u.getClave());
        verify(repo).save(u);
    }

    @Test
    void recuperarConRespuestaIncorrectaDa401() {
        when(repo.findByCorreoIgnoreCase("operario@cloro.cl")).thenReturn(Optional.of(conPregunta()));

        assertEstado(HttpStatus.UNAUTHORIZED, () -> service.recuperar(
                new RecuperarRequest("operario@cloro.cl", "otra", "nueva1")));
        verify(repo, never()).save(any());
    }

    @Test
    void perfilCambiaNombreYCorreoSinTocarClaveVacia() {
        Usuario u = operario();
        when(repo.findById("u1")).thenReturn(Optional.of(u));
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));

        service.actualizarPerfil("u1", "u1",
                new PerfilRequest("Ana Pérez Soto", "ana@cloro.cl", "1234", ""));

        assertEquals("Ana Pérez Soto", u.getNombre());
        assertEquals("ana@cloro.cl", u.getCorreo());
        assertEquals("1234", u.getClave());
        assertEquals(Rol.OPERARIO, u.getRol());
    }

    @Test
    void perfilDeOtroUsuarioDa403() {
        assertEstado(HttpStatus.FORBIDDEN, () -> service.actualizarPerfil("u2", "u1",
                new PerfilRequest("Ana", "ana@cloro.cl", "1234", null)));
        verify(repo, never()).save(any());
    }

    @Test
    void perfilConClaveActualIncorrectaDa401() {
        when(repo.findById("u1")).thenReturn(Optional.of(operario()));

        assertEstado(HttpStatus.UNAUTHORIZED, () -> service.actualizarPerfil("u1", "u1",
                new PerfilRequest("Ana", "ana@cloro.cl", "mala", null)));
        verify(repo, never()).save(any());
    }

    @Test
    void administradorPuedeGestionarUsuarios() {
        when(repo.findById("u4")).thenReturn(Optional.of(conRol("u4", Rol.ADMINISTRADOR)));

        assertDoesNotThrow(() -> service.exigirAdministrador("u4"));
    }

    @Test
    void jefaturaYaNoGestionaUsuarios() {
        when(repo.findById("u3")).thenReturn(Optional.of(conRol("u3", Rol.JEFATURA)));

        assertEstado(HttpStatus.FORBIDDEN, () -> service.exigirAdministrador("u3"));
    }
}
