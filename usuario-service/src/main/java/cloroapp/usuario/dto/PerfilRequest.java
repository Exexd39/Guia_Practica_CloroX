package cloroapp.usuario.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// No trae rol ni granjas: desde el perfil no se pueden cambiar
public record PerfilRequest(
        @NotBlank @Size(max = 120) String nombre,
        @NotBlank @Email @Size(max = 160) String correo,
        @NotBlank String claveActual,
        @Pattern(regexp = "|.{4,120}") String nuevaClave   // vacía o null = no cambiar
) {}
