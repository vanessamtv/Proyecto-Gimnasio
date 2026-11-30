package pe.edu.utp.gimnasio.model;

import jakarta.persistence.*;

import java.math.BigDecimal;

/** DETALLE_WOD: ejercicio dentro de un WOD con rondas, repeticiones y peso. */
@Entity
@Table(name = "detalle_wod")
public class DetalleWod {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_detalle_wod")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_wod", nullable = false)
    private Wod wod;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_ejercicio", nullable = false)
    private Ejercicio ejercicio;

    @Column
    private Integer rondas;

    @Column
    private Integer repeticiones;

    /** Kilogramos. */
    @Column(name = "peso_referencia", precision = 6, scale = 2)
    private BigDecimal pesoReferencia;

    @Column(length = 200)
    private String observacion;

    public DetalleWod() {
    }

    // ---------- Getters y setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Wod getWod() { return wod; }
    public void setWod(Wod wod) { this.wod = wod; }

    public Ejercicio getEjercicio() { return ejercicio; }
    public void setEjercicio(Ejercicio ejercicio) { this.ejercicio = ejercicio; }

    public Integer getRondas() { return rondas; }
    public void setRondas(Integer rondas) { this.rondas = rondas; }

    public Integer getRepeticiones() { return repeticiones; }
    public void setRepeticiones(Integer repeticiones) { this.repeticiones = repeticiones; }

    public BigDecimal getPesoReferencia() { return pesoReferencia; }
    public void setPesoReferencia(BigDecimal pesoReferencia) { this.pesoReferencia = pesoReferencia; }

    public String getObservacion() { return observacion; }
    public void setObservacion(String observacion) { this.observacion = observacion; }

}
