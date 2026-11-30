package pe.edu.utp.gimnasio.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.utp.gimnasio.dto.DetalleWodForm;
import pe.edu.utp.gimnasio.dto.ProgresoForm;
import pe.edu.utp.gimnasio.dto.WodForm;
import pe.edu.utp.gimnasio.model.Cliente;
import pe.edu.utp.gimnasio.model.Entrenador;
import pe.edu.utp.gimnasio.model.Wod;
import pe.edu.utp.gimnasio.service.*;

/** Zona del entrenador: clientes asignados, clases, WOD, resultados y progreso (RF-03, RF-07, RF-08, RF-09). */
@Controller
@RequestMapping("/entrenador")
public class EntrenadorController {

    private final PerfilActualService perfilActual;
    private final AsignacionService asignacionService;
    private final ClaseService claseService;
    private final WodService wodService;
    private final ProgresoService progresoService;
    private final ClienteService clienteService;
    private final MembresiaService membresiaService;
    private final AsistenciaService asistenciaService;

    public EntrenadorController(PerfilActualService perfilActual, AsignacionService asignacionService,
                                ClaseService claseService, WodService wodService,
                                ProgresoService progresoService, ClienteService clienteService,
                                MembresiaService membresiaService, AsistenciaService asistenciaService) {
        this.membresiaService = membresiaService;
        this.asistenciaService = asistenciaService;
        this.perfilActual = perfilActual;
        this.asignacionService = asignacionService;
        this.claseService = claseService;
        this.wodService = wodService;
        this.progresoService = progresoService;
        this.clienteService = clienteService;
    }

    @GetMapping("/inicio")
    public String inicio(Authentication auth, Model model) {
        Entrenador e = perfilActual.entrenador(auth);
        model.addAttribute("entrenador", e);
        model.addAttribute("clases", claseService.proximasDeEntrenador(e.getId()).stream().limit(6).toList());
        model.addAttribute("asignados", asignacionService.clientesDeEntrenador(e.getId()));
        var wods = wodService.deEntrenador(e.getId());
        model.addAttribute("wods", wods.stream().limit(5).toList());
        model.addAttribute("wodsPublicados", wods.stream().filter(Wod::isPublicado).count());
        model.addAttribute("resultados", wodService.resultadosRecientesDe(e.getId()));
        // Participantes de la proxima sesion
        var proximas = claseService.proximasDeEntrenador(e.getId());
        var siguiente = proximas.stream().filter(c -> c.getEstado() == pe.edu.utp.gimnasio.model.Clase.EstadoClase.PROGRAMADA)
                .findFirst().orElse(null);
        model.addAttribute("siguiente", siguiente);
        model.addAttribute("participantes", siguiente == null ? java.util.List.of() : claseService.participantes(siguiente.getId()));
        return "entrenador/inicio";
    }

    // ---------------- Clientes asignados (RF-03.5, RF-09.2) ----------------

    @GetMapping("/clientes")
    public String clientes(Authentication auth, Model model) {
        var asignados = asignacionService.clientesDeEntrenador(perfilActual.entrenador(auth).getId());
        model.addAttribute("asignados", asignados);
        // Membresia vigente de cada cliente asignado (para el listado)
        java.util.Map<Long, pe.edu.utp.gimnasio.model.Membresia> membresias = new java.util.HashMap<>();
        asignados.forEach(a -> membresiaService.vigenteDe(a.getCliente().getId())
                .ifPresent(m -> membresias.put(a.getCliente().getId(), m)));
        model.addAttribute("membresias", membresias);
        return "entrenador/clientes";
    }

    @GetMapping("/clientes/{id}")
    public String progreso(@PathVariable Long id, Authentication auth, Model model) {
        Cliente c = clienteAsignado(id, auth);
        model.addAttribute("cliente", c);
        model.addAttribute("historial", progresoService.historial(id));
        model.addAttribute("resultados", wodService.resultadosDeCliente(id));
        // Datos basicos, membresia e historial de asistencias del cliente asignado
        model.addAttribute("membresia", membresiaService.vigenteDe(id).orElse(null));
        model.addAttribute("asistencias", asistenciaService.deCliente(id).stream().limit(10).toList());
        model.addAttribute("asistenciasMes", asistenciaService.contarDelMes(id));
        if (!model.containsAttribute("progreso")) model.addAttribute("progreso", new ProgresoForm());
        model.addAttribute("accion", "/entrenador/clientes/" + id + "/progreso");
        model.addAttribute("volver", "/entrenador/clientes");
        return "progreso";
    }

    @PostMapping("/clientes/{id}/progreso")
    public String registrarProgreso(@PathVariable Long id, @Valid @ModelAttribute("progreso") ProgresoForm form,
                                    BindingResult br, Authentication auth, Model model, RedirectAttributes ra) {
        Cliente c = clienteAsignado(id, auth);
        if (br.hasErrors()) return progreso(id, auth, model);
        progresoService.registrar(c, perfilActual.usuario(auth), form);
        ra.addFlashAttribute("mensaje", "Evaluacion registrada.");
        return "redirect:/entrenador/clientes/" + id;
    }

    private Cliente clienteAsignado(Long clienteId, Authentication auth) {
        if (!asignacionService.entrenadorAtiende(perfilActual.entrenador(auth).getId(), clienteId)) {
            throw new IllegalStateException("Este cliente no esta asignado a ti.");
        }
        return clienteService.buscarPorId(clienteId);
    }

    // ---------------- Clases (RF-03.6, RF-07.9, RF-07.10) ----------------

    @GetMapping("/clases")
    public String clases(Authentication auth, Model model) {
        Long id = perfilActual.entrenador(auth).getId();
        model.addAttribute("proximas", claseService.proximasDeEntrenador(id));
        model.addAttribute("anteriores", claseService.anterioresDeEntrenador(id));
        return "entrenador/clases";
    }

    @GetMapping("/clases/{id}")
    public String clase(@PathVariable Long id, Authentication auth, Model model) {
        var clase = claseService.buscarPorId(id);
        claseService.validarDueno(clase, perfilActual.entrenador(auth).getId());
        model.addAttribute("clase", clase);
        model.addAttribute("participantes", claseService.participantes(id));
        model.addAttribute("base", "/entrenador/clases");
        return "clases/detalle";
    }

    @PostMapping("/clases/{id}/reservas/{reservaId}")
    public String marcar(@PathVariable Long id, @PathVariable Long reservaId, @RequestParam boolean asistio,
                         Authentication auth, RedirectAttributes ra) {
        Long entrenadorId = perfilActual.entrenador(auth).getId();
        return Acciones.ejecutar(ra, "/entrenador/clases/" + id, () -> {
            claseService.marcarAsistencia(reservaId, asistio, entrenadorId);
            return "Asistencia actualizada.";
        });
    }

    @PostMapping("/clases/{id}/finalizar")
    public String finalizar(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        Long entrenadorId = perfilActual.entrenador(auth).getId();
        return Acciones.ejecutar(ra, "/entrenador/clases/" + id, () -> {
            claseService.finalizar(id, entrenadorId);
            return "Clase finalizada.";
        });
    }

    // ---------------- WOD (RF-08) ----------------

    @GetMapping("/wods")
    public String wods(Authentication auth, Model model) {
        model.addAttribute("wods", wodService.deEntrenador(perfilActual.entrenador(auth).getId()));
        return "entrenador/wods";
    }

    @GetMapping("/wods/nuevo")
    public String nuevoWod(Authentication auth, Model model) {
        WodForm f = new WodForm();
        f.setFecha(java.time.LocalDate.now());
        model.addAttribute("wodForm", f);
        return formularioWod(auth, model);
    }

    @GetMapping("/wods/{id}/editar")
    public String editarWod(@PathVariable Long id, Authentication auth, Model model) {
        model.addAttribute("wodForm", wodService.aFormulario(wodPropio(id, auth)));
        return formularioWod(auth, model);
    }

    @PostMapping("/wods")
    public String guardarWod(@Valid @ModelAttribute("wodForm") WodForm form, BindingResult br,
                             Authentication auth, Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                Wod w = wodService.guardar(form, perfilActual.entrenador(auth));
                ra.addFlashAttribute("mensaje", "WOD guardado. Agrega los ejercicios y publicalo.");
                return "redirect:/entrenador/wods/" + w.getId();
            } catch (IllegalArgumentException | IllegalStateException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        return formularioWod(auth, model);
    }

    @GetMapping("/wods/{id}")
    public String wod(@PathVariable Long id, Authentication auth, Model model) {
        model.addAttribute("wod", wodPropio(id, auth));
        model.addAttribute("resultados", wodService.resultados(id));
        model.addAttribute("ejercicios", wodService.ejercicios());
        model.addAttribute("detalle", new DetalleWodForm());
        model.addAttribute("editable", true);
        model.addAttribute("base", "/entrenador/wods");
        return "wods/detalle";
    }

    @PostMapping("/wods/{id}/detalles")
    public String agregarDetalle(@PathVariable Long id, @Valid @ModelAttribute("detalle") DetalleWodForm form,
                                 BindingResult br, Authentication auth, RedirectAttributes ra) {
        if (br.hasErrors()) {
            ra.addFlashAttribute("error", br.getFieldErrors().get(0).getDefaultMessage());
            return "redirect:/entrenador/wods/" + id;
        }
        Long entrenadorId = perfilActual.entrenador(auth).getId();
        return Acciones.ejecutar(ra, "/entrenador/wods/" + id, () -> {
            wodService.agregarDetalle(id, form, entrenadorId);
            return "Ejercicio agregado.";
        });
    }

    @PostMapping("/wods/{id}/detalles/{detalleId}/eliminar")
    public String quitarDetalle(@PathVariable Long id, @PathVariable Long detalleId, Authentication auth, RedirectAttributes ra) {
        Long entrenadorId = perfilActual.entrenador(auth).getId();
        return Acciones.ejecutar(ra, "/entrenador/wods/" + id, () -> {
            wodService.quitarDetalle(id, detalleId, entrenadorId);
            return "Ejercicio quitado.";
        });
    }

    @PostMapping("/wods/{id}/publicacion")
    public String publicar(@PathVariable Long id, @RequestParam boolean publicar, Authentication auth, RedirectAttributes ra) {
        Long entrenadorId = perfilActual.entrenador(auth).getId();
        return Acciones.ejecutar(ra, "/entrenador/wods/" + id, () -> {
            wodService.cambiarPublicacion(id, publicar, entrenadorId);
            return publicar ? "WOD publicado: los clientes ya lo ven." : "WOD oculto (borrador).";
        });
    }

    @PostMapping("/ejercicios")
    public String ejercicio(@RequestParam String nombre, @RequestParam(required = false) String grupoMuscular,
                            @RequestParam Long wodId, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/entrenador/wods/" + wodId, () ->
                "Ejercicio " + wodService.crearEjercicio(nombre, grupoMuscular, null).getNombre() + " creado.");
    }

    private Wod wodPropio(Long id, Authentication auth) {
        Wod w = wodService.buscarPorId(id);
        if (!w.getEntrenador().getId().equals(perfilActual.entrenador(auth).getId())) {
            throw new IllegalStateException("Este WOD pertenece a otro entrenador.");
        }
        return w;
    }

    private String formularioWod(Authentication auth, Model model) {
        model.addAttribute("tipos", Wod.TipoEntrenamiento.values());
        model.addAttribute("clases", claseService.todasDeEntrenador(perfilActual.entrenador(auth).getId()));
        return "entrenador/wod-form";
    }
}
