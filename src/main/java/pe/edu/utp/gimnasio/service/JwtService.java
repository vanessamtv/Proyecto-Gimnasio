package pe.edu.utp.gimnasio.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

/** Genera los JWT. Claims: iss, sub (correo), iat, exp y rol (ADMIN / ENTRENADOR / CLIENTE / NUTRICIONISTA). */
@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final Duration expiracion;
    private final String issuer;

    public JwtService(JwtEncoder jwtEncoder,
                      @Value("${app.jwt.expiration-minutes:60}") long expirationMinutes,
                      @Value("${app.jwt.issuer:ImperiumCross}") String issuer) {
        this.jwtEncoder = jwtEncoder;
        this.expiracion = Duration.ofMinutes(expirationMinutes);
        this.issuer = issuer;
    }

    public String generarToken(Authentication authentication) {
        Instant ahora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(authentication.getName())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(expiracion))
                .claim("rol", obtenerRol(authentication))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public long getExpiracionSegundos() {
        return expiracion.toSeconds();
    }

    /** ROLE_ADMIN -> "ADMIN". */
    public String obtenerRol(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5))
                .findFirst()
                .orElse("CLIENTE");
    }
}
