package pe.edu.utp.gimnasio.controller.admin;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.utp.gimnasio.controller.Acciones;
import pe.edu.utp.gimnasio.dto.MembresiaForm;
import pe.edu.utp.gimnasio.dto.PagoForm;
import pe.edu.utp.gimnasio.model.Membresia;
import pe.edu.utp.gimnasio.model.Pago;
import pe.edu.utp.gimnasio.model.Plan;
import pe.edu.utp.gimnasio.service.*;

/** RF-04 (planes y membresias) y RF-05 (pagos). */
@Controller
@RequestMapping("/admin")
public class AdminMembresiaController {

    private final PlanService planService;
    private final MembresiaService membresiaService;
    private final ClienteService clienteService;
    private final PagoService pagoService;

    public AdminMembresiaController(PlanService planService, MembresiaService membresiaService,
                                    ClienteService clienteService, PagoService pagoService) {
        this.planService = planService;
        this.membresiaService = membresiaService;
        this.clienteService = clienteService;
        this.pagoService = pagoService;
    }

    // ---------------- Planes (RF-04.1 a RF-04.3) ----------------

    @GetMapping("/planes")
    public String planes(Model model) {
        model.addAttribute("planes", planService.listar());
        if (!model.containsAttribute("plan")) model.addAttribute("plan", new Plan());
        return "admin/planes";
    }

    @GetMapping("/planes/{id}/editar")
    public String editarPlan(@PathVariable Long id, Model model) {
        model.addAttribute("plan", planService.buscarPorId(id));
        return planes(model);
    }

    @PostMapping("/planes")
    public String guardarPlan(@Valid @ModelAttribute("plan") Plan plan, BindingResult br, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("planes", planService.listar());
            return "admin/planes";
        }
        return Acciones.ejecutar(ra, "/admin/planes", () -> "Plan " + planService.guardar(plan).getNombre() + " guardado.");
    }

    @PostMapping("/planes/{id}/estado")
    public String estadoPlan(@PathVariable Long id, @RequestParam boolean activo, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/planes", () -> {
            planService.cambiarEstado(id, activo);
            return activo ? "Plan habilitado." : "Plan deshabilitado: ya no se ofrece a nuevos clientes.";
        });
    }

    // ---------------- Membresias ----------------

    @GetMapping("/membresias")
    public String membresias(@RequestParam(required = false) Membresia.EstadoMembresia estado,
                             @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("pagina", membresiaService.listar(estado, page));
        model.addAttribute("estado", estado);
        model.addAttribute("estados", Membresia.EstadoMembresia.values());
        model.addAttribute("proximas", membresiaService.proximasAVencer());
        return "admin/membresias/listar";
    }

    @GetMapping("/membresias/nueva")
    public String nueva(@RequestParam(required = false) Long clienteId, Model model) {
        MembresiaForm form = new MembresiaForm();
        form.setClienteId(clienteId);
        model.addAttribute("membresia", form);
        return formulario(model);
    }

    @PostMapping("/membresias")
    public String contratar(@Valid @ModelAttribute("membresia") MembresiaForm form, BindingResult br,
                            Model model, RedirectAttributes ra) {
        if (br.hasErrors()) return formulario(model);
        try {
            Membresia m = membresiaService.contratar(form);
            ra.addFlashAttribute("mensaje", "Membresia " + m.getPlan().getNombre()
                    + " creada (pendiente de pago). Registra el pago para activarla.");
            return "redirect:/admin/membresias/" + m.getId();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            model.addAttribute("error", ex.getMessage());
            return formulario(model);
        }
    }

    @GetMapping("/membresias/{id}")
    public String detalle(@PathVariable Long id, Model model) {
        Membresia m = membresiaService.buscarPorId(id);
        model.addAttribute("m", m);
        PagoForm pago = new PagoForm();
        pago.setMembresiaId(id);
        pago.setMonto(m.getSaldo());
        model.addAttribute("pago", pago);
        model.addAttribute("metodos", Pago.MetodoPago.values());
        return "admin/membresias/detalle";
    }

    @PostMapping("/membresias/{id}/cancelar")
    public String cancelar(@PathVariable Long id, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/membresias/" + id, () -> {
            membresiaService.cancelar(id);
            return "Membresia cancelada.";
        });
    }

    private String formulario(Model model) {
        model.addAttribute("clientes", clienteService.activos());
        model.addAttribute("planes", planService.activos());
        return "admin/membresias/form";
    }

    // ---------------- Pagos (RF-05) ----------------

    @GetMapping("/pagos")
    public String pagos(@RequestParam(required = false) Pago.EstadoPago estado,
                        @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("pagina", pagoService.listar(estado, page));
        model.addAttribute("estado", estado);
        model.addAttribute("estados", Pago.EstadoPago.values());
        return "admin/pagos";
    }

    /** Registra el pago y vuelve a la pantalla de origen (membresia o pedido). */
    @PostMapping("/pagos")
    public String registrarPago(@Valid @ModelAttribute("pago") PagoForm form, BindingResult br, RedirectAttributes ra) {
        String volver = form.getMembresiaId() != null ? "/admin/membresias/" + form.getMembresiaId()
                : "/admin/pedidos/" + form.getPedidoId();
        if (br.hasErrors()) {
            ra.addFlashAttribute("error", br.getFieldErrors().get(0).getDefaultMessage());
            return "redirect:" + volver;
        }
        return Acciones.ejecutar(ra, volver, () -> {
            Pago p = pagoService.registrar(form);
            return "Pago de S/ " + p.getMonto() + " registrado como " + p.getEstado().name().toLowerCase() + ".";
        });
    }

    @PostMapping("/pagos/{id}/confirmar")
    public String confirmar(@PathVariable Long id, @RequestParam(defaultValue = "/admin/pagos") String volver, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, seguro(volver), () -> {
            pagoService.confirmar(id);
            return "Pago confirmado.";
        });
    }

    @PostMapping("/pagos/{id}/anular")
    public String anular(@PathVariable Long id, @RequestParam(defaultValue = "/admin/pagos") String volver, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, seguro(volver), () -> {
            pagoService.anular(id);
            return "Pago anulado. Queda en el historial.";
        });
    }

    /** Evita redirecciones abiertas: solo rutas internas del administrador. */
    private static String seguro(String ruta) {
        return ruta != null && ruta.startsWith("/admin/") && !ruta.contains("//") ? ruta : "/admin/pagos";
    }
}
