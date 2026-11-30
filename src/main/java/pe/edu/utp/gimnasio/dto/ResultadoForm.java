package pe.edu.utp.gimnasio.dto;

import jakarta.validation.constraints.*;

/** Resultado del cliente en un WOD (RF-08.6). */
public class ResultadoForm {

    @Min(value = 0, message = "No puede ser negativo")
    @Max(value = 1000)
    private Integer rondasCompletadas;

    @Min(value = 0, message = "No puede ser negativo")
    @Max(value = 100000)
    private Integer repeticionesCompletadas;

    @Pattern(regexp = "^$|\\d{1,3}:[0-5]\\d$", message = "Usa el formato mm:ss, por ejemplo 12:45")
    private String tiempoRealizado;

    @Min(value = 0, message = "No puede ser negativo")
    @Max(value = 100000)
    private Integer puntuacion;

    @Size(max = 300)
    private String observacion;

    public Integer getRondasCompletadas() { return rondasCompletadas; }
    public void setRondasCompletadas(Integer rondasCompletadas) { this.rondasCompletadas = rondasCompletadas; }

    public Integer getRepeticionesCompletadas() { return repeticionesCompletadas; }
    public void setRepeticionesCompletadas(Integer repeticionesCompletadas) { this.repeticionesCompletadas = repeticionesCompletadas; }

    public String getTiempoRealizado() { return tiempoRealizado; }
    public void setTiempoRealizado(String tiempoRealizado) { this.tiempoRealizado = tiempoRealizado; }

    public Integer getPuntuacion() { return puntuacion; }
    public void setPuntuacion(Integer puntuacion) { this.puntuacion = puntuacion; }

    public String getObservacion() { return observacion; }
    public void setObservacion(String observacion) { this.observacion = observacion; }

}
