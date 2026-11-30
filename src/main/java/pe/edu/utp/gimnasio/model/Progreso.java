package pe.edu.utp.gimnasio.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/** PROGRESO: evaluacion fisica del cliente. */
@Entity
@Table(name = "progreso")
public class Progreso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_progreso")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Cliente cliente;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_usuario_registro", nullable = false)
    private Usuario usuarioRegistro;

    @Column(name = "fecha_evaluacion", nullable = false)
    private LocalDate fechaEvaluacion = LocalDate.now();

    /** Kg. */
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal peso;

    /** Metros. */
    @Column(nullable = false, precision = 3, scale = 2)
    private BigDecimal estatura;

    @Column(name = "porcentaje_grasa", precision = 4, scale = 1)
    private BigDecimal porcentajeGrasa;

    @Column(length = 500)
    private String observaciones;

    public Progreso() {
    }

    /** Indice de masa corporal = peso / estatura^2. */
    @Transient
    public BigDecimal getImc() {
        if (peso == null || estatura == null || estatura.signum() == 0) return null;
        return peso.divide(estatura.multiply(estatura), 1, java.math.RoundingMode.HALF_UP);
    }

    // ---------- Getters y setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public Usuario getUsuarioRegistro() { return usuarioRegistro; }
    public void setUsuarioRegistro(Usuario usuarioRegistro) { this.usuarioRegistro = usuarioRegistro; }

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
