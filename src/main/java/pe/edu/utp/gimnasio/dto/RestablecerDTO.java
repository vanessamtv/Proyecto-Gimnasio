package pe.edu.utp.gimnasio.dto;

import jakarta.validation.constraints.*;

/** Nueva contrasena desde el enlace de recuperacion (RF-01.5). */
public class RestablecerDTO {

    @NotBlank
    private String token;

    @NotBlank(message = "Ingresa la nueva contrasena")
    @Size(min = 8, max = 72, message = "Entre 8 y 72 caracteres")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "Debe tener letras y numeros")
    private String nueva;

    @NotBlank(message = "Confirma la nueva contrasena")
    private String confirmar;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getNueva() { return nueva; }
    public void setNueva(String nueva) { this.nueva = nueva; }

    public String getConfirmar() { return confirmar; }
    public void setConfirmar(String confirmar) { this.confirmar = confirmar; }

}
