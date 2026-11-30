package pe.edu.utp.gimnasio.dto;

import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Registro de una evaluacion fisica (RF-09.1). */
public class ProgresoForm {

    @NotNull(message = "Indica la fecha")
    @PastOrPresent(message = "No puede ser futura")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaEvaluacion = LocalDate.now();

    @NotNull(message = "Indica el peso")
    @DecimalMin(value = "20.0", message = "Peso minimo 20 kg")
    @DecimalMax(value = "350.0", message = "Peso maximo 350 kg")
    private BigDecimal peso;

    @NotNull(message = "Indica la estatura")
    @DecimalMin(value = "1.00", message = "Estatura minima 1.00 m")
    @DecimalMax(value = "2.50", message = "Estatura maxima 2.50 m")
    private BigDecimal estatura;

    @DecimalMin(value = "2.0", message = "Minimo 2 %")
    @DecimalMax(value = "70.0", message = "Maximo 70 %")
    private BigDecimal porcentajeGrasa;

    @Size(max = 500)
    private String observaciones;

    public LocalDate getFechaEvaluacion() { return fechaEvaluacion; }
    public void setFechaEvaluacion(LocalDate fechaEvaluacion) { this.fechaEvaluacion = fechaEvaluacion; }

    public BigDecimal getPeso() { return peso; }
    public void setPeso(BigDecimal peso) { this.peso = peso; }

    public BigDecimal getEstatura() { return estatura; }
    public void setEstatura(BigDecimal estatura) { this.estatura = estatura; }

    public BigDecimal getPorcentajeGrasa() { return porcentajeGrasa; }
    public void setPorcentajeGrasa(BigDecimal porcentajeGrasa) { this.porcentajeGrasa = porcentajeGrasa; }

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }

}
