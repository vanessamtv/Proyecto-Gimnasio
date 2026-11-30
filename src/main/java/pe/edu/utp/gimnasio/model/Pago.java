package pe.edu.utp.gimnasio.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** PAGO: de una membresia O de un pedido, nunca de ambos (RN-14). */
@Entity
@Table(name = "pago")
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pago")
    private Long id;

    @ManyToOne(optional = true)
    @JoinColumn(name = "id_membresia")
    private Membresia membresia;

    @ManyToOne(optional = true)
    @JoinColumn(name = "id_pedido")
    private Pedido pedido;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    @Column(name = "fecha_pago", nullable = false)
    private LocalDateTime fechaPago = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", nullable = false, length = 20)
    private MetodoPago metodoPago;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoPago estado = EstadoPago.PENDIENTE;

    @Column(name = "referencia_operacion", length = 60)
    private String referenciaOperacion;

    public Pago() {
    }

    public enum MetodoPago { EFECTIVO, YAPE, PLIN, TRANSFERENCIA }

    public enum EstadoPago { PENDIENTE, CONFIRMADO, ANULADO }

    /** RN-14: un pago corresponde a una sola operacion. */
    @PrePersist
    @PreUpdate
    void validarOperacionUnica() {
        if ((membresia == null) == (pedido == null)) {
            throw new IllegalStateException("Un pago debe asociarse a una membresia o a un pedido, no a ambos");
        }
    }

    @Transient
    public String getConcepto() {
        return membresia != null
                ? "Membresia " + membresia.getPlan().getNombre()
                : "Pedido #" + pedido.getId();
    }

    @Transient
    public Cliente getCliente() {
        return membresia != null ? membresia.getCliente() : pedido.getCliente();
    }

    // ---------- Getters y setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Membresia getMembresia() { return membresia; }
    public void setMembresia(Membresia membresia) { this.membresia = membresia; }

    public Pedido getPedido() { return pedido; }
    public void setPedido(Pedido pedido) { this.pedido = pedido; }

    public BigDecimal getMonto() { return monto; }
    public void setMonto(BigDecimal monto) { this.monto = monto; }

    public LocalDateTime getFechaPago() { return fechaPago; }
    public void setFechaPago(LocalDateTime fechaPago) { this.fechaPago = fechaPago; }

    public MetodoPago getMetodoPago() { return metodoPago; }
    public void setMetodoPago(MetodoPago metodoPago) { this.metodoPago = metodoPago; }

    public EstadoPago getEstado() { return estado; }
    public void setEstado(EstadoPago estado) { this.estado = estado; }

    public String getReferenciaOperacion() { return referenciaOperacion; }
    public void setReferenciaOperacion(String referenciaOperacion) { this.referenciaOperacion = referenciaOperacion; }

}
