package cloroapp.usuario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecuperarRequest(
        @NotBlank String correo,
        @NotBlank String respuesta,
        @NotBlank @Size(min = 4, max = 120) String nuevaClave
) {}
