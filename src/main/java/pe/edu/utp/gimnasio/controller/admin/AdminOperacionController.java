package pe.edu.utp.gimnasio.controller.admin;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.utp.gimnasio.controller.Acciones;
import pe.edu.utp.gimnasio.dto.ClaseForm;
import pe.edu.utp.gimnasio.model.Clase;
import pe.edu.utp.gimnasio.service.*;

/** RF-06 (asistencias), RF-07 (clases y reservas) y supervision de WOD (RF-08). */
@Controller
@RequestMapping("/admin")
public class AdminOperacionController {

    private final AsistenciaService asistenciaService;
    private final ClienteService clienteService;
    private final ClaseService claseService;
    private final EntrenadorService entrenadorService;
    private final WodService wodService;
    private final PerfilActualService perfilActual;

    public AdminOperacionController(AsistenciaService asistenciaService, ClienteService clienteService,
                                    ClaseService claseService, EntrenadorService entrenadorService,
                                    WodService wodService, PerfilActualService perfilActual) {
        this.asistenciaService = asistenciaService;
        this.clienteService = clienteService;
        this.claseService = claseService;
        this.entrenadorService = entrenadorService;
        this.wodService = wodService;
        this.perfilActual = perfilActual;
    }

    // ---------------- Asistencias ----------------

    @GetMapping("/asistencias")
    public String asistencias(@RequestParam(required = false) Long clienteId,
                              @RequestParam(required = false) Long filtroCliente,
                              @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(
                                      iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate filtroFecha,
                              Model model) {
        model.addAttribute("clientes", clienteService.activos());
        model.addAttribute("clienteSeleccionado", clienteId);
        // Historial filtrable por cliente y fecha
        model.addAttribute("filtroCliente", filtroCliente);
        model.addAttribute("filtroFecha", filtroFecha);
        model.addAttribute("historial", asistenciaService.historial(filtroCliente, filtroFecha));
        model.addAttribute("enCurso", asistenciaService.enCurso());
        model.addAttribute("hoy", asistenciaService.deHoy());
        return "admin/asistencias";
    }

    @PostMapping("/asistencias/entrada")
    public String entrada(@RequestParam Long clienteId, @RequestParam(required = false) String observacion,
                          Authentication auth, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/asistencias", () -> {
            var a = asistenciaService.registrarEntrada(clienteId, perfilActual.usuario(auth), observacion);
            return "Entrada de " + a.getCliente().getNombreCompleto() + " registrada a las " + a.getHoraEntrada() + ".";
        });
    }

    @PostMapping("/asistencias/salida")
    public String salida(@RequestParam Long clienteId, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/asistencias", () -> {
            var a = asistenciaService.registrarSalida(clienteId);
            return "Salida de " + a.getCliente().getNombreCompleto() + " registrada (" + a.getMinutosEntrenados() + " min).";
        });
    }

    // ---------------- Clases y reservas ----------------

    @GetMapping("/clases")
    public String clases(Model model) {
        model.addAttribute("proximas", claseService.proximas());
        model.addAttribute("anteriores", claseService.anteriores());
        return "admin/clases/listar";
    }

    @GetMapping("/clases/nueva")
    public String nuevaClase(Model model) {
        model.addAttribute("clase", new ClaseForm());
        model.addAttribute("entrenadores", entrenadorService.activos());
        return "admin/clases/form";
    }

    @GetMapping("/clases/{id}/editar")
    public String editarClase(@PathVariable Long id, Model model) {
        model.addAttribute("clase", claseService.aFormulario(claseService.buscarPorId(id)));
        model.addAttribute("entrenadores", entrenadorService.activos());
        return "admin/clases/form";
    }

    @PostMapping("/clases")
    public String guardarClase(@Valid @ModelAttribute("clase") ClaseForm form, BindingResult br,
                               Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                Clase c = claseService.guardar(form);
                ra.addFlashAttribute("mensaje", "Clase " + c.getNombre() + " programada.");
                return "redirect:/admin/clases/" + c.getId();
            } catch (IllegalArgumentException | IllegalStateException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        model.addAttribute("entrenadores", entrenadorService.activos());
        return "admin/clases/form";
    }

    @GetMapping("/clases/{id}")
    public String detalleClase(@PathVariable Long id, Model model) {
        model.addAttribute("clase", claseService.buscarPorId(id));
        model.addAttribute("participantes", claseService.participantes(id));
        model.addAttribute("base", "/admin/clases");
        return "clases/detalle";
    }

    @PostMapping("/clases/{id}/cancelar")
    public String cancelarClase(@PathVariable Long id, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/clases/" + id, () -> {
            claseService.cancelar(id);
            return "Clase cancelada y reservas liberadas.";
        });
    }

    @PostMapping("/clases/{id}/finalizar")
    public String finalizarClase(@PathVariable Long id, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/clases/" + id, () -> {
            claseService.finalizar(id, null);
            return "Clase finalizada.";
        });
    }

    @PostMapping("/clases/{id}/reservas/{reservaId}")
    public String marcar(@PathVariable Long id, @PathVariable Long reservaId, @RequestParam boolean asistio,
                         RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/clases/" + id, () -> {
            claseService.marcarAsistencia(reservaId, asistio, null);
            return "Asistencia actualizada.";
        });
    }

    // ---------------- Supervision de WOD ----------------

    @GetMapping("/wods")
    public String wods(Model model) {
        model.addAttribute("wods", wodService.todos());
        model.addAttribute("ejercicios", wodService.ejercicios());
        return "admin/wods";
    }

    @GetMapping("/wods/{id}")
    public String wod(@PathVariable Long id, Model model) {
        model.addAttribute("wod", wodService.buscarPorId(id));
        model.addAttribute("resultados", wodService.resultados(id));
        model.addAttribute("editable", false);
        model.addAttribute("base", "/admin/wods");
        return "wods/detalle";
    }

    @PostMapping("/ejercicios")
    public String ejercicio(@RequestParam String nombre, @RequestParam(required = false) String grupoMuscular,
                            @RequestParam(required = false) String descripcion, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/wods", () ->
                "Ejercicio " + wodService.crearEjercicio(nombre, grupoMuscular, descripcion).getNombre() + " agregado.");
    }
}
