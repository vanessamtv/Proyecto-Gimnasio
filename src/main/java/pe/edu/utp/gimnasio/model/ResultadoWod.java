package pe.edu.utp.gimnasio.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** RESULTADO_WOD: marca de un cliente en un WOD (RN-11). */
@Entity
@Table(name = "resultado_wod", uniqueConstraints = @UniqueConstraint(name = "uk_resultado_wod_cliente", columnNames = {"id_wod", "id_cliente"}))
public class ResultadoWod {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_resultado")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_wod", nullable = false)
    private Wod wod;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Cliente cliente;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro = LocalDateTime.now();

    @Column(name = "rondas_completadas")
    private Integer rondasCompletadas;

    @Column(name = "repeticiones_completadas")
    private Integer repeticionesCompletadas;

    /** Formato mm:ss. */
    @Column(name = "tiempo_realizado", length = 8)
    private String tiempoRealizado;

    @Column
    private Integer puntuacion;

    @Column(length = 300)
    private String observacion;

    public ResultadoWod() {
    }

    // ---------- Getters y setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Wod getWod() { return wod; }
    public void setWod(Wod wod) { this.wod = wod; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDateTime fechaRegistro) { this.fechaRegistro = fechaRegistro; }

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
