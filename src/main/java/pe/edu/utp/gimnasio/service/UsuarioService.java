package pe.edu.utp.gimnasio.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.model.Rol;
import pe.edu.utp.gimnasio.model.TokenRecuperacion;
import pe.edu.utp.gimnasio.model.Usuario;
import pe.edu.utp.gimnasio.repository.RolRepository;
import pe.edu.utp.gimnasio.repository.TokenRecuperacionRepository;
import pe.edu.utp.gimnasio.repository.UsuarioRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * RF-01: cuentas de usuario, roles, activacion y contrasenas.
 * Toda contrasena se guarda como hash BCrypt (RNF-01).
 */
@Service
@Transactional(readOnly = true)
public class UsuarioService {

    /** Minutos de validez del enlace de recuperacion. */
    public static final int MINUTOS_TOKEN = 30;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final TokenRecuperacionRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          RolRepository rolRepository,
                          TokenRecuperacionRepository tokenRepository,
                          PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ---------------- Consultas ----------------

    public static final int USUARIOS_POR_PAGINA = 25;
    private static final LocalDate FECHA_MINIMA = LocalDate.of(2000, 1, 1);
    private static final LocalDate FECHA_MAXIMA = LocalDate.of(2999, 12, 31);

    /** Usuarios filtrados por rol y por fecha de registro (ambos opcionales y combinables). */
    public Page<Usuario> filtrar(String rol, LocalDate desde, LocalDate hasta, int pagina) {
        return usuarioRepository.filtrar(rolONada(rol), inicio(desde), finExclusivo(hasta),
                PageRequest.of(Math.max(pagina, 0), USUARIOS_POR_PAGINA));
    }

    /**
     * Cantidad de usuarios por rol con los mismos filtros. Siempre devuelve los 4 roles (con 0 si no hay)
     * en orden fijo; sin filtros da los totales del sistema.
     */
    public Map<String, Long> contarPorRol(String rol, LocalDate desde, LocalDate hasta) {
        Map<String, Long> conteo = new LinkedHashMap<>();
        for (String r : List.of(Rol.ADMIN, Rol.ENTRENADOR, Rol.CLIENTE, Rol.NUTRICIONISTA)) conteo.put(r, 0L);
        for (Object[] fila : usuarioRepository.contarPorRol(rolONada(rol), inicio(desde), finExclusivo(hasta))) {
            conteo.put((String) fila[0], ((Number) fila[1]).longValue());
        }
        return conteo;
    }

    private static String rolONada(String rol) {
        return rol == null || rol.isBlank() ? "" : rol.trim().toUpperCase();
    }

    private static LocalDateTime inicio(LocalDate desde) {
        return (desde == null ? FECHA_MINIMA : desde).atStartOfDay();
    }

    /** Fin exclusivo: el dia siguiente a las 00:00, asi se incluye todo el dia "hasta". */
    private static LocalDateTime finExclusivo(LocalDate hasta) {
        return (hasta == null ? FECHA_MAXIMA : hasta).plusDays(1).atStartOfDay();
    }

    public List<Rol> roles() {
        return rolRepository.findAll();
    }


    public Usuario buscarPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe el usuario " + id));
    }

    // ---------------- Alta (RF-01.3, RF-01.4) ----------------

    /** Crea la cuenta con su unico rol (RN-01). La usan clientes, entrenadores, nutricionistas y admins. */
    @Transactional
    public Usuario crearCuenta(String correo, String passwordPlano, String nombreRol) {
        String correoNormalizado = normalizarCorreo(correo);
        if (usuarioRepository.existsByCorreoIgnoreCase(correoNormalizado)) {
            throw new IllegalArgumentException("Ya existe una cuenta con el correo " + correoNormalizado);
        }
        validarFortaleza(passwordPlano);

        Rol rol = rolRepository.findByNombre(nombreRol)
                .orElseThrow(() -> new IllegalStateException("No existe el rol " + nombreRol));

        Usuario usuario = new Usuario();
        usuario.setCorreo(correoNormalizado);
        usuario.setPasswordHash(passwordEncoder.encode(passwordPlano));
        usuario.setRol(rol);
        usuario.setActivo(true);
        return usuarioRepository.save(usuario);
    }

    /** Cambia el correo de una cuenta existente (al editar el perfil). */
    @Transactional
    public void cambiarCorreo(Usuario usuario, String correo) {
        String nuevo = normalizarCorreo(correo);
        if (nuevo.equalsIgnoreCase(usuario.getCorreo())) return;
        if (usuarioRepository.existsByCorreoIgnoreCase(nuevo)) {
            throw new IllegalArgumentException("Ya existe una cuenta con el correo " + nuevo);
        }
        usuario.setCorreo(nuevo);
        usuarioRepository.save(usuario);
    }

    @Transactional
    public void actualizarDescripcionRol(Long rolId, String descripcion) {
        Rol rol = rolRepository.findById(rolId)
                .orElseThrow(() -> new IllegalArgumentException("No existe el rol " + rolId));
        rol.setDescripcion(descripcion == null ? null : descripcion.trim());
        rolRepository.save(rol);
    }

    // ---------------- Activar / desactivar (RF-01.6, RN-16) ----------------

    @Transactional
    public Usuario cambiarEstado(Long id, boolean activo, String correoActor) {
        Usuario usuario = buscarPorId(id);
        if (!activo) {
            if (usuario.getCorreo().equalsIgnoreCase(correoActor)) {
                throw new IllegalArgumentException("No puedes desactivar tu propia cuenta.");
            }
            if (usuario.tieneRol(Rol.ADMIN) && usuario.isActivo()
                    && usuarioRepository.countByRolNombreAndActivoTrue(Rol.ADMIN) <= 1) {
                throw new IllegalArgumentException("Debe quedar al menos un administrador activo.");
            }
        }
        usuario.setActivo(activo);
        return usuarioRepository.save(usuario);
    }

    // ---------------- Contrasenas (RF-01.5) ----------------

    @Transactional
    public void cambiarPassword(String correo, String actual, String nueva) {
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        if (!passwordEncoder.matches(actual, usuario.getPasswordHash())) {
            throw new IllegalArgumentException("La contrasena actual no es correcta.");
        }
        if (passwordEncoder.matches(nueva, usuario.getPasswordHash())) {
            throw new IllegalArgumentException("La nueva contrasena debe ser distinta a la actual.");
        }
        validarFortaleza(nueva);
        usuario.setPasswordHash(passwordEncoder.encode(nueva));
        usuarioRepository.save(usuario);
    }

    /** El administrador genera una contrasena temporal y se la entrega al usuario en persona. */
    @Transactional
    public String restablecerPorAdministrador(Long id) {
        Usuario usuario = buscarPorId(id);
        String temporal = generarTemporal();
        usuario.setPasswordHash(passwordEncoder.encode(temporal));
        usuarioRepository.save(usuario);
        return temporal;
    }

    /**
     * Paso 1 de "olvide mi contrasena": genera un token aleatorio de un solo uso, valido 30 minutos.
     * Solo se guarda su hash SHA-256. Si el correo no existe no se revela (devuelve vacio).
     */
    @Transactional
    public Optional<String> solicitarRecuperacion(String correo) {
        Optional<Usuario> usuario = usuarioRepository.findByCorreoIgnoreCase(correo == null ? "" : correo.trim());
        if (usuario.isEmpty() || !usuario.get().isActivo()) {
            return Optional.empty();
        }
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes);

        TokenRecuperacion t = new TokenRecuperacion();
        t.setUsuario(usuario.get());
        t.setTokenHash(sha256(token));
        t.setExpiraEn(LocalDateTime.now().plusMinutes(MINUTOS_TOKEN));
        tokenRepository.save(t);
        return Optional.of(token);
    }

    public boolean tokenValido(String token) {
        return token != null && tokenRepository.findByTokenHash(sha256(token))
                .filter(t -> !t.isUsado() && t.getExpiraEn().isAfter(LocalDateTime.now()))
                .isPresent();
    }

    /** Paso 2: usa el token una sola vez para fijar la nueva contrasena. */
    @Transactional
    public void restablecerConToken(String token, String nueva) {
        TokenRecuperacion t = tokenRepository.findByTokenHash(sha256(token))
                .filter(x -> !x.isUsado() && x.getExpiraEn().isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new IllegalArgumentException("El enlace no es valido o ya vencio. Solicita uno nuevo."));
        validarFortaleza(nueva);
        Usuario usuario = t.getUsuario();
        usuario.setPasswordHash(passwordEncoder.encode(nueva));
        usuarioRepository.save(usuario);
        t.setUsado(true);
        tokenRepository.save(t);
    }

    // ---------------- Utilidades ----------------

    public static String normalizarCorreo(String correo) {
        if (correo == null || correo.isBlank()) {
            throw new IllegalArgumentException("El correo es obligatorio");
        }
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    public static void validarFortaleza(String password) {
        if (password == null || password.length() < 8 || password.length() > 72
                || !password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            throw new IllegalArgumentException("La contrasena debe tener entre 8 y 72 caracteres, con letras y numeros.");
        }
    }

    private static String generarTemporal() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            sb.append(ALFABETO.charAt(RANDOM.nextInt(ALFABETO.length())));
        }
        return sb.append(RANDOM.nextInt(10)).toString(); // garantiza al menos un numero
    }

    private static String sha256(String valor) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
