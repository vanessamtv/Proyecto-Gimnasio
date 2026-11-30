package pe.edu.utp.gimnasio.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import pe.edu.utp.gimnasio.dto.CambioPasswordDTO;
import pe.edu.utp.gimnasio.dto.RegistroDTO;
import pe.edu.utp.gimnasio.dto.RestablecerDTO;
import pe.edu.utp.gimnasio.service.ClienteService;
import pe.edu.utp.gimnasio.service.UsuarioService;

/** RF-01: inicio de sesion, registro, recuperacion de contrasena y cuenta propia. */
@Controller
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final ClienteService clienteService;
    private final UsuarioService usuarioService;

    public AuthController(ClienteService clienteService, UsuarioService usuarioService) {
        this.clienteService = clienteService;
        this.usuarioService = usuarioService;
    }

    @GetMapping("/")
    public String raiz() {
        return "redirect:/dashboard";
    }

    /** Envia a cada usuario a su panel segun su rol. */
    @GetMapping("/dashboard")
    public String dashboard(Authentication auth) {
        if (tiene(auth, "ROLE_ADMIN")) return "redirect:/admin/dashboard";
        if (tiene(auth, "ROLE_ENTRENADOR")) return "redirect:/entrenador/inicio";
        if (tiene(auth, "ROLE_NUTRICIONISTA")) return "redirect:/nutricionista/inicio";
        return "redirect:/cliente/inicio";
    }

    @GetMapping("/login")
    public String login(Authentication auth) {
        return autenticado(auth) ? "redirect:/dashboard" : "login";
    }

    // ---------------- Registro publico de clientes ----------------

    @GetMapping("/registro")
    public String registroForm(Authentication auth, Model model) {
        if (autenticado(auth)) return "redirect:/dashboard";
        model.addAttribute("registro", new RegistroDTO());
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("registro") RegistroDTO dto, BindingResult br,
                            Model model, RedirectAttributes ra) {
        if (dto.getPassword() != null && !dto.getPassword().equals(dto.getConfirmarPassword())) {
            br.rejectValue("confirmarPassword", "noCoincide", "Las contrasenas no coinciden");
        }
        if (br.hasErrors()) return "registro";
        try {
            clienteService.registrarPublico(dto);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            model.addAttribute("error", ex.getMessage());
            return "registro";
        }
        ra.addFlashAttribute("mensaje", "Cuenta creada. Ya puedes iniciar sesion con tu correo.");
        return "redirect:/login";
    }

    // ---------------- Recuperar contrasena (RF-01.5) ----------------

    @GetMapping("/recuperar")
    public String recuperarForm() {
        return "recuperar";
    }

    /**
     * Genera un enlace de un solo uso valido 30 minutos. Como el proyecto no tiene servidor de correo,
     * el enlace se escribe en la consola del servidor (en produccion se enviaria por email).
     * El mensaje es el mismo exista o no el correo, para no revelar que cuentas existen.
     */
    @PostMapping("/recuperar")
    public String recuperar(@RequestParam String correo, HttpServletRequest request, RedirectAttributes ra) {
        usuarioService.solicitarRecuperacion(correo).ifPresent(token -> {
            String enlace = ServletUriComponentsBuilder.fromContextPath(request)
                    .path("/restablecer").queryParam("token", token).toUriString();
            log.warn("\n=== RECUPERAR CONTRASENA ({}) ===\n{}\nValido {} minutos.\n",
                    correo.trim(), enlace, UsuarioService.MINUTOS_TOKEN);
        });
        ra.addFlashAttribute("mensaje",
                "Si el correo esta registrado, se genero un enlace para restablecer la contrasena (valido 30 minutos).");
        return "redirect:/login";
    }

    @GetMapping("/restablecer")
    public String restablecerForm(@RequestParam(required = false) String token, Model model, RedirectAttributes ra) {
        if (!usuarioService.tokenValido(token)) {
            ra.addFlashAttribute("error", "El enlace no es valido o ya vencio. Solicita uno nuevo.");
            return "redirect:/recuperar";
        }
        RestablecerDTO dto = new RestablecerDTO();
        dto.setToken(token);
        model.addAttribute("restablecer", dto);
        return "restablecer";
    }

    @PostMapping("/restablecer")
    public String restablecer(@Valid @ModelAttribute("restablecer") RestablecerDTO dto, BindingResult br,
                              Model model, RedirectAttributes ra) {
        if (dto.getNueva() != null && !dto.getNueva().equals(dto.getConfirmar())) {
            br.rejectValue("confirmar", "noCoincide", "Las contrasenas no coinciden");
        }
        if (br.hasErrors()) return "restablecer";
        try {
            usuarioService.restablecerConToken(dto.getToken(), dto.getNueva());
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            return "restablecer";
        }
        ra.addFlashAttribute("mensaje", "Contrasena actualizada. Ya puedes iniciar sesion.");
        return "redirect:/login";
    }

    // ---------------- Mi cuenta: cambiar contrasena ----------------

    @GetMapping("/cuenta")
    public String cuenta(Model model) {
        model.addAttribute("cambio", new CambioPasswordDTO());
        return "cuenta";
    }

    @PostMapping("/cuenta/password")
    public String cambiarPassword(@Valid @ModelAttribute("cambio") CambioPasswordDTO dto, BindingResult br,
                                  Authentication auth, Model model, RedirectAttributes ra) {
        if (dto.getNueva() != null && !dto.getNueva().equals(dto.getConfirmar())) {
            br.rejectValue("confirmar", "noCoincide", "Las contrasenas no coinciden");
        }
        if (br.hasErrors()) return "cuenta";
        try {
            usuarioService.cambiarPassword(auth.getName(), dto.getActual(), dto.getNueva());
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            return "cuenta";
        }
        ra.addFlashAttribute("mensaje", "Tu contrasena se actualizo.");
        return "redirect:/cuenta";
    }

    private static boolean autenticado(Authentication auth) {
        return auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken);
    }

    private static boolean tiene(Authentication auth, String rol) {
        return auth.getAuthorities().stream().anyMatch(a -> rol.equals(a.getAuthority()));
    }
}
