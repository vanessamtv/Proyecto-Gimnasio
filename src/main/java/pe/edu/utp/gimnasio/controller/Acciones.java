package pe.edu.utp.gimnasio.controller;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.function.Supplier;

/** Ejecuta una accion y deja el resultado como mensaje flash (exito o error de regla de negocio). */
public final class Acciones {

    private Acciones() {
    }

    public static String ejecutar(RedirectAttributes ra, String redireccion, Supplier<String> accion) {
        try {
            ra.addFlashAttribute("mensaje", accion.get());
        } catch (IllegalArgumentException | IllegalStateException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:" + redireccion;
    }
}
