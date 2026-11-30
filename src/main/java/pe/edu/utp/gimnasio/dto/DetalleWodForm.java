package pe.edu.utp.gimnasio.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/** Agregar un ejercicio a un WOD con rondas, repeticiones y peso. */
public class DetalleWodForm {

    @NotNull(message = "Selecciona un ejercicio")
    private Long ejercicioId;

    @Min(value = 1, message = "Minimo 1")
    @Max(value = 100, message = "Maximo 100")
    private Integer rondas;

    @Min(value = 1, message = "Minimo 1")
    @Max(value = 1000, message = "Maximo 1000")
    private Integer repeticiones;

    @DecimalMin(value = "0.0", message = "No puede ser negativo")
    @DecimalMax(value = "500.0", message = "Maximo 500 kg")
    private BigDecimal pesoReferencia;

    @Size(max = 200)
    private String observacion;

    public Long getEjercicioId() { return ejercicioId; }
    public void setEjercicioId(Long ejercicioId) { this.ejercicioId = ejercicioId; }

    public Integer getRondas() { return rondas; }
    public void setRondas(Integer rondas) { this.rondas = rondas; }

    public Integer getRepeticiones() { return repeticiones; }
    public void setRepeticiones(Integer repeticiones) { this.repeticiones = repeticiones; }

    public BigDecimal getPesoReferencia() { return pesoReferencia; }
    public void setPesoReferencia(BigDecimal pesoReferencia) { this.pesoReferencia = pesoReferencia; }

    public String getObservacion() { return observacion; }
    public void setObservacion(String observacion) { this.observacion = observacion; }

}
