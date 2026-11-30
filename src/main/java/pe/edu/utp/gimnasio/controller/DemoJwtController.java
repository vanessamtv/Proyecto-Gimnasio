package pe.edu.utp.gimnasio.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Pantalla tecnica de demostracion de JWT (separada de los dashboards operativos).
 * Se puede apagar con app.demo.panel-jwt=false (por ejemplo, en produccion).
 * Nunca muestra la clave secreta; la firma del token se muestra recortada.
 */
@Controller
public class DemoJwtController {

    private final boolean habilitada;

    public DemoJwtController(@Value("${app.demo.panel-jwt:true}") boolean habilitada) {
        this.habilitada = habilitada;
    }

    @GetMapping("/demo/jwt")
    public String demo(Authentication auth, Model model) {
        if (!habilitada) {
            throw new IllegalStateException("La pantalla de demostracion JWT esta deshabilitada en este entorno.");
        }
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        model.addAttribute("rolActual", auth.getAuthorities().iterator().next().getAuthority().substring(5));
        model.addAttribute("esAdmin", admin);
        return "demo/jwt";
    }
}
