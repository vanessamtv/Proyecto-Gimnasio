package pe.edu.utp.gimnasio.dto;

import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import pe.edu.utp.gimnasio.model.*;

import java.time.LocalTime;

/** Agregar una comida al plan nutricional. */
public class DetallePlanForm {

    @NotNull(message = "Selecciona el tipo de comida")
    private DetallePlanNutricional.TipoComida tipoComida;

    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horario;

    @NotBlank(message = "Describe la comida")
    @Size(max = 500)
    private String descripcion;

    @Size(max = 300)
    private String observaciones;

    public DetallePlanNutricional.TipoComida getTipoComida() { return tipoComida; }
    public void setTipoComida(DetallePlanNutricional.TipoComida tipoComida) { this.tipoComida = tipoComida; }

    public LocalTime getHorario() { return horario; }
    public void setHorario(LocalTime horario) { this.horario = horario; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }

}
