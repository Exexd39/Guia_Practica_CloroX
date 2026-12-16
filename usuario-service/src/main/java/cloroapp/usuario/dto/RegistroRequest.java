package cloroapp.usuario.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// No trae rol: quien se registra siempre queda como OPERARIO
public record RegistroRequest(
        @NotBlank @Size(max = 120) String nombre,
        @NotBlank @Email @Size(max = 160) String correo,
        @NotBlank @Size(min = 4, max = 120) String clave,
        @NotBlank @Size(max = 160) String pregunta,
        @NotBlank @Size(max = 120) String respuesta
) {}
