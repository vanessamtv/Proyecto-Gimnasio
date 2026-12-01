package pe.edu.utp.gimnasio.controller.admin;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.utp.gimnasio.controller.Acciones;
import pe.edu.utp.gimnasio.dto.AdminForm;
import pe.edu.utp.gimnasio.model.Membresia;
import pe.edu.utp.gimnasio.model.Pago;
import pe.edu.utp.gimnasio.model.Pedido;
import pe.edu.utp.gimnasio.model.Rol;
import pe.edu.utp.gimnasio.service.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Panel del administrador, usuarios y roles (RF-01.3, RF-01.6) y configuracion. */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final ClienteService clienteService;
    private final MembresiaService membresiaService;
    private final AsistenciaService asistenciaService;
    private final PagoService pagoService;
    private final PedidoService pedidoService;
    private final ClaseService claseService;
    private final CatalogoService catalogoService;
    private final ReporteService reporteService;
    private final UsuarioService usuarioService;
    private final ParametroService parametroService;
    private final DashboardService dashboardService;

    public AdminController(ClienteService clienteService, MembresiaService membresiaService,
                           AsistenciaService asistenciaService, PagoService pagoService,
                           PedidoService pedidoService, ClaseService claseService,
                           CatalogoService catalogoService, ReporteService reporteService,
                           UsuarioService usuarioService, ParametroService parametroService,
                           DashboardService dashboardService) {
        this.dashboardService = dashboardService;
        this.clienteService = clienteService;
        this.membresiaService = membresiaService;
        this.asistenciaService = asistenciaService;
        this.pagoService = pagoService;
        this.pedidoService = pedidoService;
        this.claseService = claseService;
        this.catalogoService = catalogoService;
        this.reporteService = reporteService;
        this.usuarioService = usuarioService;
        this.parametroService = parametroService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        BigDecimal ingresosMes = reporteService.generar(LocalDate.now().withDayOfMonth(1), LocalDate.now()).getIngresosTotales();
        model.addAttribute("clientesActivos", clienteService.contarActivos());
        model.addAttribute("membresiasActivas", membresiaService.contar(Membresia.EstadoMembresia.ACTIVA));
        model.addAttribute("membresiasPendientes", membresiaService.contar(Membresia.EstadoMembresia.PENDIENTE_PAGO));
        model.addAttribute("asistenciasHoy", asistenciaService.contarHoy());
        model.addAttribute("entrenandoAhora", asistenciaService.contarEnCurso());
        model.addAttribute("ingresosMes", ingresosMes);
        model.addAttribute("pagosPendientes", pagoService.contar(Pago.EstadoPago.PENDIENTE));
        model.addAttribute("pedidosPendientes", pedidoService.contar(Pedido.EstadoPedido.PENDIENTE));
        model.addAttribute("clasesHoy", claseService.contarHoy());
        model.addAttribute("proximasAVencer", membresiaService.proximasAVencer());
        model.addAttribute("stockBajo", catalogoService.stockBajo());
        model.addAttribute("enCurso", asistenciaService.enCurso());
        model.addAttribute("proximasClases", claseService.proximas().stream().limit(5).toList());
        // Indicadores adicionales (guia 4.1)
        long totalClientes = dashboardService.totalClientes();
        long activos = clienteService.contarActivos();
        model.addAttribute("totalClientes", totalClientes);
        model.addAttribute("clientesInactivos", totalClientes - activos);
        model.addAttribute("totalEntrenadores", dashboardService.totalEntrenadores());
        model.addAttribute("totalNutricionistas", dashboardService.totalNutricionistas());
        model.addAttribute("membresiasVencidas", membresiaService.contar(Membresia.EstadoMembresia.VENCIDA));
        model.addAttribute("clasesProgramadas", dashboardService.clasesProgramadas());
        model.addAttribute("reservasActivas", dashboardService.reservasActivas());
        model.addAttribute("ultimosPagos", pagoService.ultimos());
        model.addAttribute("ultimosClientes", dashboardService.ultimosClientes());
        model.addAttribute("pedidosRecientes", dashboardService.pedidosRecientes());
        model.addAttribute("ingresosMembresias", dashboardService.ingresosPorMes("M"));
        model.addAttribute("ingresosTienda", dashboardService.ingresosPorMes("P"));
        model.addAttribute("asistenciasDias", dashboardService.asistenciasUltimosDias(14));
        return "admin/dashboard";
    }

    // ---------------- Usuarios y roles ----------------

    /**
     * Listado con filtros combinables: rol y rango de fecha de registro (fecha_creacion del usuario).
     * Los conteos salen de PostgreSQL con los mismos filtros que el listado.
     */
    @GetMapping("/usuarios")
    public String usuarios(@RequestParam(required = false) String rol,
                           @RequestParam(required = false)
                           @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
                           java.time.LocalDate desde,
                           @RequestParam(required = false)
                           @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
                           java.time.LocalDate hasta,
                           @RequestParam(defaultValue = "0") int page, Model model) {
        // Solo se aceptan los 4 roles del sistema; cualquier otro valor equivale a "todos"
        String filtroRol = java.util.List.of(Rol.ADMIN, Rol.ENTRENADOR, Rol.CLIENTE, Rol.NUTRICIONISTA)
                .contains(rol == null ? "" : rol.toUpperCase()) ? rol.toUpperCase() : "";
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            java.time.LocalDate t = desde; desde = hasta; hasta = t;   // rango invertido: se corrige
            model.addAttribute("avisoFiltro", "La fecha inicial era posterior a la final; se invirtió el rango.");
        }
        var pagina = usuarioService.filtrar(filtroRol, desde, hasta, page);
        var encontrados = usuarioService.contarPorRol(filtroRol, desde, hasta);

        model.addAttribute("usuarios", pagina.getContent());
        model.addAttribute("pagina", pagina);
        model.addAttribute("encontrados", encontrados);
        model.addAttribute("totalEncontrados", pagina.getTotalElements());
        model.addAttribute("filtroRol", filtroRol);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("hayFiltros", !filtroRol.isEmpty() || desde != null || hasta != null);
        // La paginacion conserva los filtros
        model.addAttribute("rutaUsuarios", org.springframework.web.util.UriComponentsBuilder.fromPath("/admin/usuarios")
                .queryParamIfPresent("rol", java.util.Optional.of(filtroRol).filter(r -> !r.isEmpty()))
                .queryParamIfPresent("desde", java.util.Optional.ofNullable(desde))
                .queryParamIfPresent("hasta", java.util.Optional.ofNullable(hasta))
                .build().toUriString());

        model.addAttribute("roles", usuarioService.roles());
        // Totales del sistema (sin filtros) para la tabla de roles: misma consulta agrupada
        model.addAttribute("conteo", usuarioService.contarPorRol("", null, null));
        if (!model.containsAttribute("admin")) {
            model.addAttribute("admin", new AdminForm());
        }
        return "admin/usuarios";
    }

    /** RF-01.3: alta de otro administrador (los demas roles se crean desde su modulo). */
    @PostMapping("/usuarios/admins")
    public String crearAdmin(@Valid @ModelAttribute("admin") AdminForm form, BindingResult br, RedirectAttributes ra) {
        if (br.hasErrors()) {
            ra.addFlashAttribute("org.springframework.validation.BindingResult.admin", br);
            ra.addFlashAttribute("admin", form);
            ra.addFlashAttribute("error", "Revisa los datos del nuevo administrador.");
            return "redirect:/admin/usuarios";
        }
        return Acciones.ejecutar(ra, "/admin/usuarios", () -> {
            usuarioService.crearCuenta(form.getCorreo(), form.getPassword(), Rol.ADMIN);
            return "Administrador " + form.getCorreo() + " creado.";
        });
    }

    @PostMapping("/usuarios/{id}/estado")
    public String estadoUsuario(@PathVariable Long id, @RequestParam boolean activo,
                                Authentication auth, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/usuarios", () -> {
            var u = usuarioService.cambiarEstado(id, activo, auth.getName());
            return "Cuenta " + u.getCorreo() + (activo ? " activada." : " desactivada.");
        });
    }

    /** RF-01.5 (via administrador): genera una contrasena temporal que se muestra una sola vez. */
    @PostMapping("/usuarios/{id}/restablecer")
    public String restablecer(@PathVariable Long id, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/usuarios", () -> {
            String temporal = usuarioService.restablecerPorAdministrador(id);
            return "Contrasena temporal de " + usuarioService.buscarPorId(id).getCorreo() + ": " + temporal
                    + "  (entregala al usuario y pidele que la cambie en Mi cuenta).";
        });
    }

    @PostMapping("/roles/{id}")
    public String descripcionRol(@PathVariable Long id, @RequestParam String descripcion, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/usuarios", () -> {
            usuarioService.actualizarDescripcionRol(id, descripcion);
            return "Descripcion del rol actualizada.";
        });
    }

    // ---------------- Configuracion ----------------

    @GetMapping("/configuracion")
    public String configuracion(Model model) {
        model.addAttribute("nutricionHabilitada", parametroService.nutricionHabilitada());
        return "admin/configuracion";
    }

    /** Habilitar o deshabilitar el servicio de nutricion (permiso del administrador). */
    @PostMapping("/configuracion/nutricion")
    public String nutricion(@RequestParam boolean habilitada, RedirectAttributes ra) {
        parametroService.cambiarNutricion(habilitada);
        ra.addFlashAttribute("mensaje", habilitada ? "Servicio de nutricion habilitado." : "Servicio de nutricion deshabilitado.");
        return "redirect:/admin/configuracion";
    }
}
