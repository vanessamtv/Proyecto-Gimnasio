package pe.edu.utp.gimnasio.model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalTime;

/** ASISTENCIA: entrada y salida del cliente. La salida queda vacia mientras sigue dentro. */
@Entity
@Table(name = "asistencia")
public class Asistencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_asistencia")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Cliente cliente;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_usuario_registro", nullable = false)
    private Usuario usuarioRegistro;

    @Column(nullable = false)
    private LocalDate fecha = LocalDate.now();

    @Column(name = "hora_entrada", nullable = false)
    private LocalTime horaEntrada = LocalTime.now().withNano(0);

    @Column(name = "hora_salida")
    private LocalTime horaSalida;

    @Column(length = 200)
    private String observacion;

    public Asistencia() {
    }

    @Transient
    public boolean estaEnCurso() {
        return horaSalida == null;
    }

    /** Tiempo de permanencia en minutos (RF-06.6). */
    @Transient
    public long getMinutosEntrenados() {
        if (horaSalida == null) return 0;
        return java.time.Duration.between(horaEntrada, horaSalida).toMinutes();
    }

    // ---------- Getters y setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public Usuario getUsuarioRegistro() { return usuarioRegistro; }
    public void setUsuarioRegistro(Usuario usuarioRegistro) { this.usuarioRegistro = usuarioRegistro; }

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }

    public LocalTime getHoraEntrada() { return horaEntrada; }
    public void setHoraEntrada(LocalTime horaEntrada) { this.horaEntrada = horaEntrada; }

    public LocalTime getHoraSalida() { return horaSalida; }
    public void setHoraSalida(LocalTime horaSalida) { this.horaSalida = horaSalida; }

    public String getObservacion() { return observacion; }
    public void setObservacion(String observacion) { this.observacion = observacion; }

}
