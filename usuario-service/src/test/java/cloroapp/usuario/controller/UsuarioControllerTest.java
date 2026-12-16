package cloroapp.usuario.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cloroapp.usuario.model.Rol;
import cloroapp.usuario.model.Usuario;
import cloroapp.usuario.service.UsuarioService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.web.server.ResponseStatusException;

@WebMvcTest(UsuarioController.class)
class UsuarioControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UsuarioService service;

    private static final String LOGIN_OK = """
            {"correo":"operario@cloro.cl","clave":"1234"}""";

    private static final String LOGIN_MALO = """
            {"correo":"operario@cloro.cl","clave":"mala"}""";

    @Test
    void loginCorrectoDevuelveUsuarioSinClave() throws Exception {
        Usuario u = new Usuario("u1", "Ana Pérez", "operario@cloro.cl", "1234", Rol.OPERARIO, List.of("g1"));
        when(service.login("operario@cloro.cl", "1234")).thenReturn(u);

        mvc.perform(post("/api/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(LOGIN_OK))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("u1"))
                .andExpect(jsonPath("$.rol").value("OPERARIO"))
                .andExpect(jsonPath("$.clave").doesNotExist());
    }

    @Test
    void loginIncorrectoDevuelve401ConDetalle() throws Exception {
        when(service.login("operario@cloro.cl", "mala"))
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o clave incorrectos"));

        mvc.perform(post("/api/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(LOGIN_MALO))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Correo o clave incorrectos"));
    }

    @Test
    void listarSinEncabezadoDevuelve401() throws Exception {
        mvc.perform(get("/api/usuarios"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Falta el encabezado X-Usuario-Id"));
    }

    @Test
    void listarComoOperarioDevuelve403() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el administrador puede gestionar usuarios"))
                .when(service).exigirAdministrador("u1");

        mvc.perform(get("/api/usuarios").header("X-Usuario-Id", "u1"))
                .andExpect(status().isForbidden());
    }

    @Test
    void registroDevuelve201SinClaveNiRespuesta() throws Exception {
        Usuario u = new Usuario("u9", "Pedro Díaz", "pedro@cloro.cl", "abcd", Rol.OPERARIO, List.of());
        u.setRespuesta("toby");
        when(service.registrar(any())).thenReturn(u);

        mvc.perform(post("/api/usuarios/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Pedro Díaz","correo":"pedro@cloro.cl","clave":"abcd",
                                 "pregunta":"¿Mascota?","respuesta":"Toby"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("OPERARIO"))
                .andExpect(jsonPath("$.clave").doesNotExist())
                .andExpect(jsonPath("$.respuesta").doesNotExist());
    }

    @Test
    void registroConDatosInvalidosDevuelve422() throws Exception {
        mvc.perform(post("/api/usuarios/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Pedro","correo":"sin-arroba","clave":"ab",
                                 "pregunta":"¿Mascota?","respuesta":"Toby"}"""))
                .andExpect(status().isUnprocessableEntity());
        verifyNoInteractions(service);
    }

    @Test
    void preguntaDevuelveJson() throws Exception {
        when(service.preguntaDe("pedro@cloro.cl")).thenReturn("¿Mascota?");

        mvc.perform(get("/api/usuarios/pregunta").param("correo", "pedro@cloro.cl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pregunta").value("¿Mascota?"));
    }

    @Test
    void recuperarDevuelve204() throws Exception {
        mvc.perform(post("/api/usuarios/recuperar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"pedro@cloro.cl","respuesta":"toby","nuevaClave":"nueva1"}"""))
                .andExpect(status().isNoContent());
    }

    @Test
    void perfilConNuevaClaveCortaDevuelve422() throws Exception {
        mvc.perform(put("/api/usuarios/u1/perfil")
                        .header("X-Usuario-Id", "u1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Ana","correo":"ana@cloro.cl","claveActual":"1234","nuevaClave":"abc"}"""))
                .andExpect(status().isUnprocessableEntity());
        verifyNoInteractions(service);
    }
}
