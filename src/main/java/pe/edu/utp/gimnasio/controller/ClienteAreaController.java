package pe.edu.utp.gimnasio.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.utp.gimnasio.dto.PerfilForm;
import pe.edu.utp.gimnasio.dto.ResultadoForm;
import pe.edu.utp.gimnasio.model.Cliente;
import pe.edu.utp.gimnasio.model.Pedido;
import pe.edu.utp.gimnasio.model.Wod;
import pe.edu.utp.gimnasio.service.*;

/** Zona del cliente (permisos 4.3 del documento de requisitos). */
@Controller
@RequestMapping("/cliente")
public class ClienteAreaController {

    private final PerfilActualService perfilActual;
    private final ClienteService clienteService;
    private final MembresiaService membresiaService;
    private final PagoService pagoService;
    private final AsistenciaService asistenciaService;
    private final ClaseService claseService;
    private final WodService wodService;
    private final ProgresoService progresoService;
    private final PedidoService pedidoService;
    private final NutricionService nutricionService;
    private final ParametroService parametroService;
    private final AsignacionService asignacionService;
    private final CatalogoService catalogoService;

    public ClienteAreaController(PerfilActualService perfilActual, ClienteService clienteService,
                                 MembresiaService membresiaService, PagoService pagoService,
                                 AsistenciaService asistenciaService, ClaseService claseService,
                                 WodService wodService, ProgresoService progresoService,
                                 PedidoService pedidoService, NutricionService nutricionService,
                                 ParametroService parametroService, AsignacionService asignacionService,
                                 CatalogoService catalogoService) {
        this.asignacionService = asignacionService;
        this.catalogoService = catalogoService;
        this.perfilActual = perfilActual;
        this.clienteService = clienteService;
        this.membresiaService = membresiaService;
        this.pagoService = pagoService;
        this.asistenciaService = asistenciaService;
        this.claseService = claseService;
        this.wodService = wodService;
        this.progresoService = progresoService;
        this.pedidoService = pedidoService;
        this.nutricionService = nutricionService;
        this.parametroService = parametroService;
    }

    @GetMapping("/inicio")
    public String inicio(Authentication auth, Model model) {
        Cliente c = perfilActual.cliente(auth);
        var historial = progresoService.historial(c.getId());
        model.addAttribute("cliente", c);
        model.addAttribute("vigente", membresiaService.vigenteDe(c.getId()).orElse(null));
        model.addAttribute("pendientes", membresiaService.deCliente(c.getId()).stream()
                .filter(m -> m.getEstado() == pe.edu.utp.gimnasio.model.Membresia.EstadoMembresia.PENDIENTE_PAGO).toList());
        model.addAttribute("asistenciasMes", asistenciaService.contarDelMes(c.getId()));
        model.addAttribute("reservas", claseService.proximasReservas(c.getId()));
        model.addAttribute("wodsHoy", wodService.deHoy());
        model.addAttribute("ultimoProgreso", historial.isEmpty() ? null : historial.get(historial.size() - 1));
        // Membresia actual (la vigente o, si no hay, la ultima) y entrenador asignado
        var membresias = membresiaService.deCliente(c.getId());
        model.addAttribute("membresiaActual", membresiaService.vigenteDe(c.getId())
                .orElse(membresias.isEmpty() ? null : membresias.get(0)));
        model.addAttribute("entrenador", asignacionService.entrenadorPrincipal(c.getId())
                .or(() -> asignacionService.historialEntrenadores(c.getId()).stream()
                        .filter(pe.edu.utp.gimnasio.model.AsignacionEntrenador::isVigente).findFirst())
                .map(pe.edu.utp.gimnasio.model.AsignacionEntrenador::getEntrenador).orElse(null));
        model.addAttribute("planesNutricion", parametroService.nutricionHabilitada()
                ? nutricionService.planesActivos(c.getId()) : java.util.List.of());
        // Vitrina de la tienda en el panel: productos con stock (todos los clientes pueden comprar)
        model.addAttribute("destacados", catalogoService.catalogo(null).stream()
                .filter(p -> p.getStock() > 0).limit(4).toList());
        return "cliente/inicio";
    }

    // ---------------- Datos personales ----------------

    @GetMapping("/perfil")
    public String perfil(Authentication auth, Model model) {
        Cliente c = perfilActual.cliente(auth);
        model.addAttribute("cliente", c);
        if (!model.containsAttribute("perfil")) {
            PerfilForm f = new PerfilForm();
            f.setTelefono(c.getTelefono());
            f.setDireccion(c.getDireccion());
            model.addAttribute("perfil", f);
        }
        return "cliente/perfil";
    }

    @PostMapping("/perfil")
    public String guardarPerfil(@Valid @ModelAttribute("perfil") PerfilForm form, BindingResult br,
                                Authentication auth, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("cliente", perfilActual.cliente(auth));
            return "cliente/perfil";
        }
        clienteService.actualizarPerfil(perfilActual.cliente(auth), form);
        ra.addFlashAttribute("mensaje", "Tus datos se actualizaron.");
        return "redirect:/cliente/perfil";
    }

    // ---------------- Membresia, pagos y asistencias ----------------

    @GetMapping("/membresia")
    public String membresia(Authentication auth, Model model) {
        Cliente c = perfilActual.cliente(auth);
        model.addAttribute("vigente", membresiaService.vigenteDe(c.getId()).orElse(null));
        model.addAttribute("membresias", membresiaService.deCliente(c.getId()));
        model.addAttribute("pagos", pagoService.deCliente(c.getId()));
        return "cliente/membresia";
    }

    @GetMapping("/asistencias")
    public String asistencias(Authentication auth, Model model) {
        Cliente c = perfilActual.cliente(auth);
        model.addAttribute("asistencias", asistenciaService.deCliente(c.getId()));
        model.addAttribute("asistenciasMes", asistenciaService.contarDelMes(c.getId()));
        return "cliente/asistencias";
    }

    // ---------------- Clases y reservas (RF-07.4 a RF-07.8) ----------------

    @GetMapping("/clases")
    public String clases(Authentication auth, Model model) {
        Cliente c = perfilActual.cliente(auth);
        var reservas = claseService.reservasDeCliente(c.getId());
        model.addAttribute("disponibles", claseService.disponibles());
        model.addAttribute("reservas", reservas);
        model.addAttribute("reservadas", reservas.stream().filter(r -> r.ocupaCupo())
                .map(r -> r.getClase().getId()).toList());
        model.addAttribute("horasLimite", ClaseService.HORAS_LIMITE_CANCELACION);
        return "cliente/clases";
    }

    @PostMapping("/clases/{id}/reservar")
    public String reservar(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        Cliente c = perfilActual.cliente(auth);
        return Acciones.ejecutar(ra, "/cliente/clases", () ->
                "Reserva confirmada para " + claseService.reservar(id, c).getClase().getNombre() + ".");
    }

    @PostMapping("/reservas/{id}/cancelar")
    public String cancelarReserva(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        Cliente c = perfilActual.cliente(auth);
        return Acciones.ejecutar(ra, "/cliente/clases", () -> {
            claseService.cancelarReserva(id, c);
            return "Reserva cancelada. Tu cupo quedo libre.";
        });
    }

    // ---------------- WOD y resultados (RF-08.5, RF-08.6) ----------------

    @GetMapping("/wods")
    public String wods(Authentication auth, Model model) {
        Cliente c = perfilActual.cliente(auth);
        model.addAttribute("wods", wodService.publicados());
        model.addAttribute("misResultados", wodService.resultadosDeCliente(c.getId()));
        return "cliente/wods";
    }

    @GetMapping("/wods/{id}")
    public String wod(@PathVariable Long id, Authentication auth, Model model) {
        Wod w = wodService.buscarPorId(id);
        if (!w.isPublicado()) throw new IllegalStateException("Este WOD no esta publicado.");
        Cliente c = perfilActual.cliente(auth);
        model.addAttribute("wod", w);
        model.addAttribute("resultados", wodService.resultados(id));
        model.addAttribute("editable", false);
        model.addAttribute("base", "/cliente/wods");
        if (!model.containsAttribute("resultado")) {
            var actual = wodService.resultadoDe(id, c.getId());
            ResultadoForm f = new ResultadoForm();
            if (actual != null) {
                f.setRondasCompletadas(actual.getRondasCompletadas());
                f.setRepeticionesCompletadas(actual.getRepeticionesCompletadas());
                f.setTiempoRealizado(actual.getTiempoRealizado());
                f.setPuntuacion(actual.getPuntuacion());
                f.setObservacion(actual.getObservacion());
            }
            model.addAttribute("resultado", f);
        }
        model.addAttribute("puedeRegistrar", !w.getFecha().isAfter(java.time.LocalDate.now()));
        return "wods/detalle";
    }

    @PostMapping("/wods/{id}/resultado")
    public String resultado(@PathVariable Long id, @Valid @ModelAttribute("resultado") ResultadoForm form,
                            BindingResult br, Authentication auth, RedirectAttributes ra) {
        if (br.hasErrors()) {
            ra.addFlashAttribute("org.springframework.validation.BindingResult.resultado", br);
            ra.addFlashAttribute("resultado", form);
            return "redirect:/cliente/wods/" + id;
        }
        Cliente c = perfilActual.cliente(auth);
        return Acciones.ejecutar(ra, "/cliente/wods/" + id, () -> {
            wodService.registrarResultado(id, c, form);
            return "Resultado guardado. Buen trabajo!";
        });
    }

    // ---------------- Progreso (RF-09.3, RF-09.4) ----------------

    @GetMapping("/progreso")
    public String progreso(Authentication auth, Model model) {
        Cliente c = perfilActual.cliente(auth);
        model.addAttribute("cliente", c);
        model.addAttribute("historial", progresoService.historial(c.getId()));
        model.addAttribute("resultados", wodService.resultadosDeCliente(c.getId()));
        model.addAttribute("volver", "/cliente/inicio");
        return "progreso";
    }

    // ---------------- Carrito y pedidos (RF-10.6 a RF-10.12) ----------------

    @GetMapping("/carrito")
    public String carrito(Authentication auth, Model model) {
        Cliente c = perfilActual.cliente(auth);
        model.addAttribute("carrito", pedidoService.carritoDe(c.getId()));
        model.addAttribute("cliente", c);
        return "cliente/carrito";
    }

    @PostMapping("/carrito/agregar")
    public String agregar(@RequestParam Long productoId, @RequestParam(defaultValue = "1") int cantidad,
                          @RequestParam(defaultValue = "false") boolean irAlCarrito,
                          Authentication auth, RedirectAttributes ra) {
        Cliente c = perfilActual.cliente(auth);
        return Acciones.ejecutar(ra, irAlCarrito ? "/cliente/carrito" : "/tienda", () -> {
            pedidoService.agregar(c, productoId, cantidad);
            return "Producto agregado al carrito.";
        });
    }

    @PostMapping("/carrito/{detalleId}")
    public String actualizar(@PathVariable Long detalleId, @RequestParam int cantidad,
                             Authentication auth, RedirectAttributes ra) {
        Cliente c = perfilActual.cliente(auth);
        return Acciones.ejecutar(ra, "/cliente/carrito", () -> {
            pedidoService.actualizarCantidad(c, detalleId, cantidad);
            return cantidad <= 0 ? "Producto quitado del carrito." : "Cantidad actualizada.";
        });
    }

    @PostMapping("/carrito/confirmar")
    public String confirmar(@RequestParam(required = false) String direccionEntrega,
                            Authentication auth, RedirectAttributes ra) {
        Cliente c = perfilActual.cliente(auth);
        try {
            Pedido p = pedidoService.confirmar(c, direccionEntrega);
            ra.addFlashAttribute("mensaje", "Pedido #" + p.getId() + " confirmado. Pagalo en recepcion o por Yape/Plin.");
            return "redirect:/cliente/pedidos/" + p.getId();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/cliente/carrito";
        }
    }

    @GetMapping("/pedidos")
    public String pedidos(Authentication auth, Model model) {
        model.addAttribute("pedidos", pedidoService.deCliente(perfilActual.cliente(auth).getId()));
        return "cliente/pedidos";
    }

    @GetMapping("/pedidos/{id}")
    public String pedido(@PathVariable Long id, Authentication auth, Model model) {
        Pedido p = pedidoService.buscarPorId(id);
        if (!p.getCliente().getId().equals(perfilActual.cliente(auth).getId())) {
            throw new IllegalArgumentException("No se encontro el pedido.");
        }
        model.addAttribute("pedido", p);
        return "cliente/pedido";
    }

    @PostMapping("/pedidos/{id}/cancelar")
    public String cancelarPedido(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        Cliente c = perfilActual.cliente(auth);
        return Acciones.ejecutar(ra, "/cliente/pedidos/" + id, () -> {
            pedidoService.cancelarPorCliente(id, c);
            return "Pedido cancelado.";
        });
    }

    // ---------------- Nutricion (RF-11.6, RN-15) ----------------

    @GetMapping("/nutricion")
    public String nutricion(Authentication auth, Model model) {
        parametroService.exigirNutricion();
        Cliente c = perfilActual.cliente(auth);
        model.addAttribute("planes", nutricionService.planes(c.getId()));
        model.addAttribute("evaluaciones", nutricionService.evaluaciones(c.getId()));
        return "cliente/nutricion";
    }
}
