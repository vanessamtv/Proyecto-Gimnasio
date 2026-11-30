package pe.edu.utp.gimnasio.dto;

import jakarta.validation.constraints.*;

/** Datos personales que el cliente puede actualizar por su cuenta. */
public class PerfilForm {

    @Pattern(regexp = "^$|\\d{9}", message = "El telefono debe tener 9 digitos")
    private String telefono;

    @Size(max = 200, message = "Maximo 200 caracteres")
    private String direccion;

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }

}
