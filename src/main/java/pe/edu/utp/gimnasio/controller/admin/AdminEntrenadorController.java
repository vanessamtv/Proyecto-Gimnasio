package pe.edu.utp.gimnasio.controller.admin;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.utp.gimnasio.controller.Acciones;
import pe.edu.utp.gimnasio.dto.PersonalForm;
import pe.edu.utp.gimnasio.service.EntrenadorService;

/** RF-03.1 y RF-03.2: gestion de entrenadores. Usa las plantillas compartidas admin/personal/*. */
@Controller
@RequestMapping("/admin/entrenadores")
public class AdminEntrenadorController {

    private static final String RUTA = "/admin/entrenadores";
    private final EntrenadorService service;
    private final pe.edu.utp.gimnasio.service.AsignacionService asignacionService;

    public AdminEntrenadorController(EntrenadorService service, pe.edu.utp.gimnasio.service.AsignacionService asignacionService) {
        this.service = service;
        this.asignacionService = asignacionService;
    }

    @ModelAttribute
    public void comunes(Model model) {
        model.addAttribute("tipo", "Entrenador");
        model.addAttribute("tipoPlural", "Entrenadores");
        model.addAttribute("ruta", RUTA);
    }

    @GetMapping
    public String listar(Model model) {
        var personas = service.listar();
        model.addAttribute("personas", personas);
        // Cantidad de clientes / pacientes asignados vigentes de cada uno
        java.util.Map<Long, Integer> asignados = new java.util.HashMap<>();
        personas.forEach(p -> asignados.put(p.getId(), asignacionService.clientesDeEntrenador(p.getId()).size()));
        model.addAttribute("asignados", asignados);
        return "admin/personal/listar";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("persona", new PersonalForm());
        return "admin/personal/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("persona", service.aFormulario(service.buscarPorId(id)));
        return "admin/personal/form";
    }

    @PostMapping
    public String guardar(@Valid @ModelAttribute("persona") PersonalForm form, BindingResult br,
                          Model model, RedirectAttributes ra) {
        if (br.hasErrors()) return "admin/personal/form";
        try {
            if (form.getId() == null) service.registrar(form); else service.actualizar(form.getId(), form);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            model.addAttribute("error", ex.getMessage());
            return "admin/personal/form";
        }
        ra.addFlashAttribute("mensaje", "Entrenador " + form.getNombres() + " guardado.");
        return "redirect:" + RUTA;
    }

    @PostMapping("/{id}/estado")
    public String estado(@PathVariable Long id, @RequestParam boolean activo, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, RUTA, () -> {
            service.cambiarEstado(id, activo);
            return activo ? "Reactivado." : "Desactivado. Su historial se conserva.";
        });
    }
}
