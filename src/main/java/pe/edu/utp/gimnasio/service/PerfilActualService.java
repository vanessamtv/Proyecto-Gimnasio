package pe.edu.utp.gimnasio.service;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.model.Cliente;
import pe.edu.utp.gimnasio.model.Entrenador;
import pe.edu.utp.gimnasio.model.Nutricionista;
import pe.edu.utp.gimnasio.model.Usuario;
import pe.edu.utp.gimnasio.repository.ClienteRepository;
import pe.edu.utp.gimnasio.repository.EntrenadorRepository;
import pe.edu.utp.gimnasio.repository.NutricionistaRepository;
import pe.edu.utp.gimnasio.repository.UsuarioRepository;

/** Obtiene el usuario autenticado y su perfil (cliente, entrenador o nutricionista). */
@Service
@Transactional(readOnly = true)
public class PerfilActualService {

    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final EntrenadorRepository entrenadorRepository;
    private final NutricionistaRepository nutricionistaRepository;

    public PerfilActualService(UsuarioRepository usuarioRepository,
                               ClienteRepository clienteRepository,
                               EntrenadorRepository entrenadorRepository,
                               NutricionistaRepository nutricionistaRepository) {
        this.usuarioRepository = usuarioRepository;
        this.clienteRepository = clienteRepository;
        this.entrenadorRepository = entrenadorRepository;
        this.nutricionistaRepository = nutricionistaRepository;
    }

    public Usuario usuario(Authentication auth) {
        return usuarioRepository.findByCorreoIgnoreCase(auth.getName())
                .orElseThrow(() -> new IllegalStateException("Sesion no valida"));
    }

    public Cliente cliente(Authentication auth) {
        return clienteRepository.findByUsuarioId(usuario(auth).getId())
                .orElseThrow(() -> new IllegalStateException("Esta cuenta no tiene perfil de cliente"));
    }

    public Entrenador entrenador(Authentication auth) {
        return entrenadorRepository.findByUsuarioId(usuario(auth).getId())
                .orElseThrow(() -> new IllegalStateException("Esta cuenta no tiene perfil de entrenador"));
    }

    public Nutricionista nutricionista(Authentication auth) {
        return nutricionistaRepository.findByUsuarioId(usuario(auth).getId())
                .orElseThrow(() -> new IllegalStateException("Esta cuenta no tiene perfil de nutricionista"));
    }
}
