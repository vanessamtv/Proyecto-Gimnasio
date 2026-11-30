package pe.edu.utp.gimnasio.controller.admin;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.utp.gimnasio.controller.Acciones;
import pe.edu.utp.gimnasio.dto.ClienteForm;
import pe.edu.utp.gimnasio.dto.ProgresoForm;
import pe.edu.utp.gimnasio.model.Cliente;
import pe.edu.utp.gimnasio.service.*;

/** RF-02: gestion de clientes, asignaciones y progreso fisico. */
@Controller
@RequestMapping("/admin/clientes")
public class AdminClienteController {

    private final ClienteService clienteService;
    private final MembresiaService membresiaService;
    private final PagoService pagoService;
    private final AsistenciaService asistenciaService;
    private final AsignacionService asignacionService;
    private final EntrenadorService entrenadorService;
    private final NutricionistaService nutricionistaService;
    private final ProgresoService progresoService;
    private final ParametroService parametroService;
    private final PerfilActualService perfilActual;

    public AdminClienteController(ClienteService clienteService, MembresiaService membresiaService,
                                  PagoService pagoService, AsistenciaService asistenciaService,
                                  AsignacionService asignacionService, EntrenadorService entrenadorService,
                                  NutricionistaService nutricionistaService, ProgresoService progresoService,
                                  ParametroService parametroService, PerfilActualService perfilActual) {
        this.clienteService = clienteService;
        this.membresiaService = membresiaService;
        this.pagoService = pagoService;
        this.asistenciaService = asistenciaService;
        this.asignacionService = asignacionService;
        this.entrenadorService = entrenadorService;
        this.nutricionistaService = nutricionistaService;
        this.progresoService = progresoService;
        this.parametroService = parametroService;
        this.perfilActual = perfilActual;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q,
                         @RequestParam(defaultValue = "false") boolean todos,
                         @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("pagina", clienteService.buscar(q, !todos, page));
        model.addAttribute("q", q);
        model.addAttribute("todos", todos);
        return "admin/clientes/listar";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("cliente", new ClienteForm());
        return "admin/clientes/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("cliente", clienteService.aFormulario(clienteService.buscarPorId(id)));
        return "admin/clientes/form";
    }

    @PostMapping
    public String guardar(@Valid @ModelAttribute("cliente") ClienteForm form, BindingResult br,
                          Model model, RedirectAttributes ra) {
        if (br.hasErrors()) return "admin/clientes/form";
        try {
            Cliente c = form.getId() == null ? clienteService.registrar(form) : clienteService.actualizar(form.getId(), form);
            ra.addFlashAttribute("mensaje", "Cliente " + c.getNombreCompleto() + " guardado.");
            return "redirect:/admin/clientes/" + c.getId();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            model.addAttribute("error", ex.getMessage());
            return "admin/clientes/form";
        }
    }

    /** RF-02.5 y RF-02.6: ficha con membresias, pagos, asistencias y asignaciones. */
    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model model) {
        Cliente c = clienteService.buscarPorId(id);
        model.addAttribute("cliente", c);
        model.addAttribute("membresias", membresiaService.deCliente(id));
        model.addAttribute("vigente", membresiaService.vigenteDe(id).orElse(null));
        model.addAttribute("pagos", pagoService.deCliente(id));
        model.addAttribute("asistencias", asistenciaService.deCliente(id).stream().limit(15).toList());
        model.addAttribute("asignaciones", asignacionService.historialEntrenadores(id));
        model.addAttribute("entrenadores", entrenadorService.activos());
        model.addAttribute("nutricionHabilitada", parametroService.nutricionHabilitada());
        model.addAttribute("asignacionesNutricion", asignacionService.historialNutricionistas(id));
        model.addAttribute("nutricionistas", nutricionistaService.activos());
        return "admin/clientes/detalle";
    }

    @PostMapping("/{id}/estado")
    public String estado(@PathVariable Long id, @RequestParam boolean activo, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/clientes/" + id, () -> {
            clienteService.cambiarEstado(id, activo);
            return activo ? "Cliente reactivado." : "Cliente desactivado. Su historial se conserva.";
        });
    }

    // ---------------- Asignaciones (RF-02.7, RF-03.3, RF-11.2) ----------------

    @PostMapping("/{id}/entrenadores")
    public String asignarEntrenador(@PathVariable Long id, @RequestParam Long entrenadorId,
                                    @RequestParam(defaultValue = "false") boolean principal, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/clientes/" + id, () -> {
            var a = asignacionService.asignarEntrenador(id, entrenadorId, principal);
            return "Entrenador " + a.getEntrenador().getNombreCompleto() + " asignado.";
        });
    }

    @PostMapping("/{id}/entrenadores/{asignacionId}/finalizar")
    public String finalizarEntrenador(@PathVariable Long id, @PathVariable Long asignacionId, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/clientes/" + id, () -> {
            asignacionService.finalizarEntrenador(asignacionId);
            return "Asignacion finalizada. Queda en el historial.";
        });
    }

    @PostMapping("/{id}/nutricionistas")
    public String asignarNutricionista(@PathVariable Long id, @RequestParam Long nutricionistaId, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/clientes/" + id, () -> {
            parametroService.exigirNutricion();
            var a = asignacionService.asignarNutricionista(id, nutricionistaId);
            return "Nutricionista " + a.getNutricionista().getNombreCompleto() + " asignado.";
        });
    }

    @PostMapping("/{id}/nutricionistas/{asignacionId}/finalizar")
    public String finalizarNutricionista(@PathVariable Long id, @PathVariable Long asignacionId, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/clientes/" + id, () -> {
            asignacionService.finalizarNutricionista(asignacionId);
            return "Asignacion nutricional finalizada.";
        });
    }

    // ---------------- Progreso fisico (RF-09) ----------------

    @GetMapping("/{id}/progreso")
    public String progreso(@PathVariable Long id, Model model) {
        model.addAttribute("cliente", clienteService.buscarPorId(id));
        model.addAttribute("historial", progresoService.historial(id));
        if (!model.containsAttribute("progreso")) model.addAttribute("progreso", new ProgresoForm());
        model.addAttribute("accion", "/admin/clientes/" + id + "/progreso");
        model.addAttribute("volver", "/admin/clientes/" + id);
        return "progreso";
    }

    @PostMapping("/{id}/progreso")
    public String registrarProgreso(@PathVariable Long id, @Valid @ModelAttribute("progreso") ProgresoForm form,
                                    BindingResult br, Authentication auth, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("cliente", clienteService.buscarPorId(id));
            model.addAttribute("historial", progresoService.historial(id));
            model.addAttribute("accion", "/admin/clientes/" + id + "/progreso");
            model.addAttribute("volver", "/admin/clientes/" + id);
            return "progreso";
        }
        progresoService.registrar(clienteService.buscarPorId(id), perfilActual.usuario(auth), form);
        ra.addFlashAttribute("mensaje", "Evaluacion registrada.");
        return "redirect:/admin/clientes/" + id + "/progreso";
    }
}
