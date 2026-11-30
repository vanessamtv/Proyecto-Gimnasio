package pe.edu.utp.gimnasio.config;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import pe.edu.utp.gimnasio.model.Carrito;
import pe.edu.utp.gimnasio.repository.UsuarioRepository;
import pe.edu.utp.gimnasio.service.ParametroService;
import pe.edu.utp.gimnasio.service.PedidoService;

/**
 * Agrega a todas las vistas el usuario autenticado y su rol, para que el menu
 * (fragments :: nav) muestre solo los enlaces que le corresponden (RF-01.7).
 */
@ControllerAdvice(basePackages = "pe.edu.utp.gimnasio.controller")
public class NavAdvice {

    private final UsuarioRepository usuarioRepository;
    private final ParametroService parametroService;
    private final PedidoService pedidoService;

    private final boolean demoJwtHabilitada;

    public NavAdvice(UsuarioRepository usuarioRepository, ParametroService parametroService, PedidoService pedidoService,
                     @org.springframework.beans.factory.annotation.Value("${app.demo.panel-jwt:true}") boolean demoJwtHabilitada) {
        this.demoJwtHabilitada = demoJwtHabilitada;
        this.usuarioRepository = usuarioRepository;
        this.parametroService = parametroService;
        this.pedidoService = pedidoService;
    }

    @ModelAttribute
    public void datosDeNavegacion(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return;
        }
        boolean cliente = tieneRol(auth, "ROLE_CLIENTE");
        model.addAttribute("navAdmin", tieneRol(auth, "ROLE_ADMIN"));
        model.addAttribute("navEntrenador", tieneRol(auth, "ROLE_ENTRENADOR"));
        model.addAttribute("navCliente", cliente);
        model.addAttribute("navNutricionista", tieneRol(auth, "ROLE_NUTRICIONISTA"));
        model.addAttribute("navNutricion", parametroService.nutricionHabilitada());
        model.addAttribute("navDemoJwt", demoJwtHabilitada);

        usuarioRepository.findByCorreoIgnoreCase(auth.getName()).ifPresent(u -> {
            model.addAttribute("navNombre", u.getNombreMostrar());
            if (cliente && u.getCliente() != null) {
                Carrito carrito = pedidoService.carritoDe(u.getCliente().getId());
                model.addAttribute("navCarrito", carrito == null ? 0 : carrito.getCantidadItems());
            }
        });
    }

    private boolean tieneRol(Authentication auth, String rol) {
        return auth.getAuthorities().stream().anyMatch(a -> rol.equals(a.getAuthority()));
    }
}
