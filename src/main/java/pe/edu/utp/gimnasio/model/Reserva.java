package pe.edu.utp.gimnasio.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** RESERVA: un cliente no puede reservar dos veces la misma clase (RN-09). */
@Entity
@Table(name = "reserva", uniqueConstraints = @UniqueConstraint(name = "uk_reserva_clase_cliente", columnNames = {"id_clase", "id_cliente"}))
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reserva")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_clase", nullable = false)
    private Clase clase;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Cliente cliente;

    @Column(name = "fecha_reserva", nullable = false)
    private LocalDateTime fechaReserva = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoReserva estado = EstadoReserva.RESERVADA;

    public Reserva() {
    }

    public enum EstadoReserva { RESERVADA, CANCELADA, ASISTIO, NO_ASISTIO }

    @Transient
    public boolean ocupaCupo() {
        return estado != EstadoReserva.CANCELADA;
    }

    // ---------- Getters y setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Clase getClase() { return clase; }
    public void setClase(Clase clase) { this.clase = clase; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public LocalDateTime getFechaReserva() { return fechaReserva; }
    public void setFechaReserva(LocalDateTime fechaReserva) { this.fechaReserva = fechaReserva; }

    public EstadoReserva getEstado() { return estado; }
    public void setEstado(EstadoReserva estado) { this.estado = estado; }

}
