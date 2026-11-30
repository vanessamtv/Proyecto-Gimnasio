package pe.edu.utp.gimnasio.dto;

import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import pe.edu.utp.gimnasio.model.*;

import java.time.LocalDate;

/** Crear o editar un WOD (RF-08.1 a RF-08.4). */
public class WodForm {

    private Long id;

    private Long claseId;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 80)
    private String nombre;

    @Size(max = 500)
    private String descripcion;

    @NotNull(message = "Selecciona el tipo")
    private Wod.TipoEntrenamiento tipoEntrenamiento;

    @NotNull(message = "Indica la fecha")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;

    @Min(value = 1, message = "Minimo 1 minuto")
    @Max(value = 180, message = "Maximo 180 minutos")
    private Integer tiempoObjetivo;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getClaseId() { return claseId; }
    public void setClaseId(Long claseId) { this.claseId = claseId; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public Wod.TipoEntrenamiento getTipoEntrenamiento() { return tipoEntrenamiento; }
    public void setTipoEntrenamiento(Wod.TipoEntrenamiento tipoEntrenamiento) { this.tipoEntrenamiento = tipoEntrenamiento; }

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }

    public Integer getTiempoObjetivo() { return tiempoObjetivo; }
    public void setTiempoObjetivo(Integer tiempoObjetivo) { this.tiempoObjetivo = tiempoObjetivo; }

}
