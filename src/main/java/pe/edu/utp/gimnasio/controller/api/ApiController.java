package pe.edu.utp.gimnasio.controller.api;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;
import pe.edu.utp.gimnasio.dto.ApiDtos.*;
import pe.edu.utp.gimnasio.model.*;
import pe.edu.utp.gimnasio.service.*;

import java.util.List;
import java.util.Map;

/**
 * API REST protegida con JWT (S15). Cada peticion debe traer "Authorization: Bearer <token>".
 * El rol viaja en el claim "rol" y SecurityConfig decide que endpoint puede usar.
 */
@RestController
@RequestMapping("/api")
public class ApiController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final ClienteService clienteService;
    private final MembresiaService membresiaService;
    private final AsistenciaService asistenciaService;
    private final PagoService pagoService;
    private final PedidoService pedidoService;
    private final ClaseService claseService;
    private final CatalogoService catalogoService;
    private final PerfilActualService perfilActual;

    public ApiController(AuthenticationManager authenticationManager, JwtService jwtService,
                         ClienteService clienteService, MembresiaService membresiaService,
                         AsistenciaService asistenciaService, PagoService pagoService,
                         PedidoService pedidoService, ClaseService claseService,
                         CatalogoService catalogoService, PerfilActualService perfilActual) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.clienteService = clienteService;
        this.membresiaService = membresiaService;
        this.asistenciaService = asistenciaService;
        this.pagoService = pagoService;
        this.pedidoService = pedidoService;
        this.claseService = claseService;
        this.catalogoService = catalogoService;
        this.perfilActual = perfilActual;
    }

    /** POST /api/auth/login {correo, password} -> token JWT. */
    @PostMapping("/auth/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.correo(), request.password()));
            return ResponseEntity.ok(new LoginResponse(jwtService.generarToken(auth), "Bearer",
                    jwtService.getExpiracionSegundos(), auth.getName(), jwtService.obtenerRol(auth)));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Credenciales invalidas"));
        }
    }

    /** ADMIN: indicadores del panel. */
    @GetMapping("/dashboard")
    public ResumenDashboard dashboard() {
        return new ResumenDashboard(
                clienteService.contarActivos(),
                membresiaService.contar(Membresia.EstadoMembresia.ACTIVA),
                asistenciaService.contarHoy(),
                asistenciaService.contarEnCurso(),
                pagoService.contar(Pago.EstadoPago.PENDIENTE),
                pedidoService.contar(Pedido.EstadoPedido.PENDIENTE),
                claseService.contarHoy(),
                catalogoService.contarStockBajo());
    }

    /** Cualquier rol autenticado: catalogo. */
    @GetMapping("/productos")
    public List<ProductoResumen> productos() {
        return catalogoService.catalogo(null).stream()
                .map(p -> new ProductoResumen(p.getId(), p.getNombre(), p.getCategoria().getNombre(), p.getPrecio(), p.getStock()))
                .toList();
    }

    /** Cualquier rol autenticado: clases con cupos. */
    @GetMapping("/clases")
    public List<ClaseResumen> clases() {
        return claseService.disponibles().stream()
                .map(c -> new ClaseResumen(c.getId(), c.getNombre(), c.getEntrenador().getNombreCompleto(), c.getFecha(),
                        c.getHoraInicio(), c.getHoraFin(), c.getCapacidadMaxima(), c.getCuposDisponibles()))
                .toList();
    }

    /** CLIENTE: su historial de asistencias. */
    @GetMapping("/asistencias/mias")
    public List<AsistenciaResumen> misAsistencias(Authentication auth) {
        Cliente c = perfilActual.cliente(auth);
        return asistenciaService.deCliente(c.getId()).stream()
                .map(a -> new AsistenciaResumen(a.getId(), a.getFecha(), a.getHoraEntrada(), a.getHoraSalida(),
                        a.getMinutosEntrenados()))
                .toList();
    }

    /** CLIENTE: reservar una clase (RN-08 y RN-09 aplican igual que en la web). */
    @PostMapping("/reservas/{claseId}")
    public ReservaResumen reservar(@PathVariable Long claseId, Authentication auth) {
        Reserva r = claseService.reservar(claseId, perfilActual.cliente(auth));
        return new ReservaResumen(r.getId(), r.getClase().getId(), r.getClase().getNombre(),
                r.getClase().getFecha(), r.getClase().getHoraInicio(), r.getEstado().name());
    }

    /** CLIENTE: sus reservas. */
    @GetMapping("/reservas/mias")
    public List<ReservaResumen> misReservas(Authentication auth) {
        return claseService.reservasDeCliente(perfilActual.cliente(auth).getId()).stream()
                .map(r -> new ReservaResumen(r.getId(), r.getClase().getId(), r.getClase().getNombre(),
                        r.getClase().getFecha(), r.getClase().getHoraInicio(), r.getEstado().name()))
                .toList();
    }
}
