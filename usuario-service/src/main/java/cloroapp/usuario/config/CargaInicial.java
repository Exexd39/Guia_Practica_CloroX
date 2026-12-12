package cloroapp.usuario.config;

import cloroapp.usuario.model.Rol;
import cloroapp.usuario.model.Usuario;
import cloroapp.usuario.repository.UsuarioRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class CargaInicial implements CommandLineRunner {

    private final UsuarioRepository repo;

    public CargaInicial(UsuarioRepository repo) {
        this.repo = repo;
    }

    @Override
    public void run(String... args) {
        cargar(new Usuario("u1", "Ana Pérez", "operario@cloro.cl", "1234", Rol.OPERARIO, List.of("g1")));
        cargar(new Usuario("u2", "Luis Soto", "supervisor@cloro.cl", "1234", Rol.SUPERVISOR, List.of("g1", "g2")));
        cargar(new Usuario("u3", "Carla Mora", "jefatura@cloro.cl", "1234", Rol.JEFATURA, List.of("g1", "g2", "g3")));
        cargar(new Usuario("u4", "Diego Rojas", "admin@cloro.cl", "1234", Rol.ADMINISTRADOR, List.of("g1", "g2", "g3")));
    }

    // Crea el usuario de prueba solo si no existe. Se revisa también el id para no
    // sobrescribir a alguien que cambió su correo desde "Mi perfil".
    private void cargar(Usuario prueba) {
        Optional<Usuario> existente = repo.findByCorreoIgnoreCase(prueba.getCorreo());
        if (existente.isEmpty()) {
            if (repo.existsById(prueba.getId())) return;
            conPregunta(prueba);
        } else if (existente.get().getPregunta() == null) {
            conPregunta(existente.get());
        }
    }

    private void conPregunta(Usuario u) {
        u.setPregunta("¿Cómo se llamaba tu primera mascota?");
        u.setRespuesta("firulais");
        repo.save(u);
    }
}
