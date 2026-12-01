package cloroapp.medicion.cliente;

import cloroapp.medicion.excepcion.ApiException;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

@Component
public class UsuarioClient {

    @Value("${usuario-service.url}")
    private String baseUrl;

    private final RestTemplate rest = new RestTemplate();

    public void exigirJefatura(String idUsuario) {
        if (idUsuario == null || idUsuario.isBlank()) {
            throw new ApiException(403, "Se requiere el header X-Usuario-Id");
        }
        Map usuario = obtener(idUsuario);
        if (!"JEFATURA".equals(usuario.get("rol"))) {
            throw new ApiException(403, "Solo la jefatura puede administrar puntos");
        }
    }

    public Map exigirSupervisor(String idUsuario) {
        Map usuario = obtener(idUsuario);
        if (!"SUPERVISOR".equals(usuario.get("rol"))) {
            throw new ApiException(403, "Solo un supervisor puede cerrar alertas");
        }
        return usuario;
    }

    public Map obtener(String idUsuario) {
        if (idUsuario == null || idUsuario.isBlank()) {
            throw new ApiException(404, "El usuario no existe");
        }
        try {
            Map respuesta = rest.getForObject(baseUrl + "/api/usuarios/{id}", Map.class, idUsuario);
            if (respuesta == null) {
                throw new ApiException(404, "El usuario no existe");
            }
            return respuesta;
        } catch (HttpClientErrorException.NotFound e) {
            throw new ApiException(404, "El usuario no existe");
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(403, "No se pudo verificar el usuario: " + e.getMessage());
        }
    }
}