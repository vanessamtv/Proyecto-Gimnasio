package pe.edu.utp.gimnasio.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/**
 * Errores de reglas de negocio en las paginas web (no en /api): muestra un mensaje claro
 * en lugar de una pagina de error 500.
 */
@ControllerAdvice(basePackages = "pe.edu.utp.gimnasio.controller")
@Order(Ordered.LOWEST_PRECEDENCE)
public class ErroresWebAdvice {

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public String negocio(RuntimeException ex, Model model, HttpServletResponse response) {
        response.setStatus(ex instanceof IllegalArgumentException ? 404 : 409);
        model.addAttribute("mensajeError", ex.getMessage());
        return "error/negocio";
    }
}
