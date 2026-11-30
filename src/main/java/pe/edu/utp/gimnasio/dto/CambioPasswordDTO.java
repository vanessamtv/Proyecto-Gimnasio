package pe.edu.utp.gimnasio.dto;

import jakarta.validation.constraints.*;

/** Cambio de contrasena del propio usuario. */
public class CambioPasswordDTO {

    @NotBlank(message = "Ingresa tu contrasena actual")
    private String actual;

    @NotBlank(message = "Ingresa la nueva contrasena")
    @Size(min = 8, max = 72, message = "Entre 8 y 72 caracteres")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "Debe tener letras y numeros")
    private String nueva;

    @NotBlank(message = "Confirma la nueva contrasena")
    private String confirmar;

    public String getActual() { return actual; }
    public void setActual(String actual) { this.actual = actual; }

    public String getNueva() { return nueva; }
    public void setNueva(String nueva) { this.nueva = nueva; }

    public String getConfirmar() { return confirmar; }
    public void setConfirmar(String confirmar) { this.confirmar = confirmar; }

}
