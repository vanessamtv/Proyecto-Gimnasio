package pe.edu.utp.gimnasio.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import pe.edu.utp.gimnasio.service.CustomUserDetailsService;

/**
 * Dos cadenas de seguridad:
 *  1) /api/**  -> API REST sin sesion, autenticada con JWT (Authorization: Bearer ...).
 *  2) el resto -> aplicacion web con Thymeleaf, login con formulario (correo + contrasena) y sesion.
 *
 * Roles (RF-01.7 / RNF-02): ADMIN, ENTRENADOR, CLIENTE y NUTRICIONISTA (opcional).
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;

    public SecurityConfig(CustomUserDetailsService userDetailsService) {
        this.userDetailsService = userDetailsService;
    }

    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/api/**")
            .csrf(csrf -> csrf.disable()) // seguro aqui: no hay cookie de sesion, el token va en el header
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers("/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/productos", "/api/productos/**", "/api/clases").authenticated()
                .requestMatchers("/api/dashboard").hasRole("ADMIN")
                .requestMatchers("/api/asistencias/**", "/api/reservas/**").hasRole("CLIENTE")
                .requestMatchers("/api/entrenador/**").hasRole("ENTRENADOR")
                .requestMatchers("/api/nutricionista/**").hasRole("NUTRICIONISTA")
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
            );
        return http.build();
    }

    /** Convierte el claim "rol" del token en ROLE_xxx. */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("rol");
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain webFilterChain(HttpSecurity http) throws Exception {
        // El token CSRF se genera al INICIO de cada peticion (no a mitad de pintar la pagina).
        // Asi, tras cerrar sesion, el login puede crear su nueva sesion antes de enviar el HTML
        // y la pagina no se corta antes del formulario.
        CsrfTokenRequestAttributeHandler csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName(null);
        http
            .csrf(csrf -> csrf.csrfTokenRequestHandler(csrfHandler))
            .authorizeHttpRequests(authorize -> authorize
                // Publico: recursos estaticos, errores, login, registro y recuperacion de contrasena
                .requestMatchers("/css/**", "/js/**", "/img/**", "/error", "/error/**").permitAll()
                .requestMatchers("/login", "/registro", "/recuperar", "/restablecer").permitAll()

                // Cada zona solo para su rol
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/entrenador/**").hasRole("ENTRENADOR")
                .requestMatchers("/nutricionista/**").hasRole("NUTRICIONISTA")
                .requestMatchers("/cliente/**").hasRole("CLIENTE")

                // /dashboard, /tienda (catalogo) y /cuenta: cualquier usuario autenticado
                .anyRequest().authenticated()
            )
            .userDetailsService(userDetailsService)
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("correo") // RF-01.1: inicio de sesion con correo
                .passwordParameter("password")
                .defaultSuccessUrl("/dashboard", true) // redirige segun el rol
                .failureHandler((request, response, ex) -> response.sendRedirect(request.getContextPath()
                        + (ex instanceof DisabledException ? "/login?inactivo" : "/login?error")))
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")                 // POST con token CSRF (RF-01.2)
                .invalidateHttpSession(true)          // 1. termina la sesion del servidor
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")          // 2. borra la cookie de sesion
                // 3. el JWT de localStorage lo borra /js/jwt.js al enviar el logout y al abrir el login
                .logoutSuccessUrl("/login")           // 4. vuelve directo al formulario de correo y contrasena
                .permitAll()
            )
            // 5. Las paginas protegidas se envian con Cache-Control: no-store, asi el boton "Atras"
            //    no muestra una copia guardada: el navegador vuelve a pedirla y Spring Security exige login.
            .headers(headers -> headers.cacheControl(cache -> { }));
        // Un 403 muestra templates/error/403.html (manejo de errores de Spring Boot)
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
