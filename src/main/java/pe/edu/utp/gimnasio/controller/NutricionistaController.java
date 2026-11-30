package pe.edu.utp.gimnasio.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.utp.gimnasio.dto.DetallePlanForm;
import pe.edu.utp.gimnasio.dto.EvaluacionForm;
import pe.edu.utp.gimnasio.dto.PlanNutricionalForm;
import pe.edu.utp.gimnasio.model.DetallePlanNutricional;
import pe.edu.utp.gimnasio.model.Nutricionista;
import pe.edu.utp.gimnasio.model.PlanNutricional;
import pe.edu.utp.gimnasio.service.*;

/** Zona del nutricionista (permisos 4.4). No administra pagos, membresias, inventario ni usuarios. */
@Controller
@RequestMapping("/nutricionista")
public class NutricionistaController {

    private final PerfilActualService perfilActual;
    private final AsignacionService asignacionService;
    private final NutricionService nutricionService;
    private final ParametroService parametroService;

    public NutricionistaController(PerfilActualService perfilActual, AsignacionService asignacionService,
                                   NutricionService nutricionService, ParametroService parametroService) {
        this.perfilActual = perfilActual;
        this.asignacionService = asignacionService;
        this.nutricionService = nutricionService;
        this.parametroService = parametroService;
    }

    @GetMapping("/inicio")
    public String inicio(Authentication auth, Model model) {
        Nutricionista n = perfilActual.nutricionista(auth);
        boolean habilitada = parametroService.nutricionHabilitada();
        model.addAttribute("nutricionista", n);
        model.addAttribute("habilitada", habilitada);
        model.addAttribute("pacientes", habilitada ? asignacionService.pacientesDe(n.getId()) : java.util.List.of());
        model.addAttribute("evaluaciones", habilitada
                ? nutricionService.evaluacionesDe(n.getId()).stream().limit(8).toList() : java.util.List.of());
        model.addAttribute("totalEvaluaciones", habilitada ? nutricionService.contarEvaluaciones(n.getId()) : 0L);
        model.addAttribute("planesActivos", habilitada ? nutricionService.contarPlanesActivos(n.getId()) : 0L);
        model.addAttribute("pendientes", habilitada ? nutricionService.seguimientosPendientes(n.getId()) : java.util.List.of());
        return "nutricionista/inicio";
    }

    @GetMapping("/pacientes/{id}")
    public String paciente(@PathVariable Long id, Authentication auth, Model model) {
        Nutricionista n = perfilActual.nutricionista(auth);
        model.addAttribute("cliente", nutricionService.pacienteAutorizado(id, n));
        var evaluaciones = nutricionService.evaluaciones(id); // de la mas reciente a la mas antigua
        model.addAttribute("evaluaciones", evaluaciones);
        // Para el grafico de evolucion: orden cronologico
        var cronologico = new java.util.ArrayList<>(evaluaciones);
        java.util.Collections.reverse(cronologico); // compatible con Java 17
        model.addAttribute("historial", cronologico);
        model.addAttribute("asignacion", asignacionService.pacientesDe(n.getId()).stream()
                .filter(a -> a.getCliente().getId().equals(id)).findFirst().orElse(null));
        model.addAttribute("planes", nutricionService.planes(id));
        if (!model.containsAttribute("evaluacion")) model.addAttribute("evaluacion", new EvaluacionForm());
        if (!model.containsAttribute("plan")) model.addAttribute("plan", new PlanNutricionalForm());
        return "nutricionista/paciente";
    }

    @PostMapping("/pacientes/{id}/evaluaciones")
    public String evaluar(@PathVariable Long id, @Valid @ModelAttribute("evaluacion") EvaluacionForm form,
                          BindingResult br, Authentication auth, Model model, RedirectAttributes ra) {
        Nutricionista n = perfilActual.nutricionista(auth);
        if (br.hasErrors()) return paciente(id, auth, model);
        return Acciones.ejecutar(ra, "/nutricionista/pacientes/" + id, () -> {
            nutricionService.registrarEvaluacion(id, n, form);
            return "Evaluacion registrada.";
        });
    }

    @PostMapping("/pacientes/{id}/planes")
    public String crearPlan(@PathVariable Long id, @Valid @ModelAttribute("plan") PlanNutricionalForm form,
                            BindingResult br, Authentication auth, Model model, RedirectAttributes ra) {
        Nutricionista n = perfilActual.nutricionista(auth);
        if (br.hasErrors()) return paciente(id, auth, model);
        try {
            PlanNutricional p = nutricionService.guardarPlan(id, n, form);
            ra.addFlashAttribute("mensaje", "Plan creado. Agrega las comidas.");
            return "redirect:/nutricionista/planes/" + p.getId();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/nutricionista/pacientes/" + id;
        }
    }

    @GetMapping("/planes/{id}")
    public String plan(@PathVariable Long id, Authentication auth, Model model) {
        PlanNutricional p = nutricionService.plan(id, perfilActual.nutricionista(auth));
        model.addAttribute("planNutricional", p);
        if (!model.containsAttribute("plan")) model.addAttribute("plan", nutricionService.aFormulario(p));
        model.addAttribute("comida", new DetallePlanForm());
        model.addAttribute("tiposComida", DetallePlanNutricional.TipoComida.values());
        return "nutricionista/plan";
    }

    @PostMapping("/planes/{id}")
    public String actualizarPlan(@PathVariable Long id, @Valid @ModelAttribute("plan") PlanNutricionalForm form,
                                 BindingResult br, Authentication auth, Model model, RedirectAttributes ra) {
        Nutricionista n = perfilActual.nutricionista(auth);
        if (br.hasErrors()) return plan(id, auth, model);
        PlanNutricional p = nutricionService.plan(id, n);
        form.setId(id);
        return Acciones.ejecutar(ra, "/nutricionista/planes/" + id, () -> {
            nutricionService.guardarPlan(p.getCliente().getId(), n, form);
            return "Plan actualizado.";
        });
    }

    @PostMapping("/planes/{id}/comidas")
    public String agregarComida(@PathVariable Long id, @Valid @ModelAttribute("comida") DetallePlanForm form,
                                BindingResult br, Authentication auth, RedirectAttributes ra) {
        if (br.hasErrors()) {
            ra.addFlashAttribute("error", br.getFieldErrors().get(0).getDefaultMessage());
            return "redirect:/nutricionista/planes/" + id;
        }
        Nutricionista n = perfilActual.nutricionista(auth);
        return Acciones.ejecutar(ra, "/nutricionista/planes/" + id, () -> {
            nutricionService.agregarComida(id, n, form);
            return "Comida agregada.";
        });
    }

    @PostMapping("/planes/{id}/comidas/{detalleId}/eliminar")
    public String quitarComida(@PathVariable Long id, @PathVariable Long detalleId, Authentication auth, RedirectAttributes ra) {
        Nutricionista n = perfilActual.nutricionista(auth);
        return Acciones.ejecutar(ra, "/nutricionista/planes/" + id, () -> {
            nutricionService.quitarComida(id, detalleId, n);
            return "Comida quitada.";
        });
    }

    @PostMapping("/planes/{id}/estado")
    public String estadoPlan(@PathVariable Long id, @RequestParam boolean activo, Authentication auth, RedirectAttributes ra) {
        Nutricionista n = perfilActual.nutricionista(auth);
        return Acciones.ejecutar(ra, "/nutricionista/planes/" + id, () -> {
            nutricionService.cambiarEstadoPlan(id, n, activo);
            return activo ? "Plan reactivado." : "Plan finalizado.";
        });
    }
}
