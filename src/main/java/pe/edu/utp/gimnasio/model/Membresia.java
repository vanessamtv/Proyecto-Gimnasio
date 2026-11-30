package pe.edu.utp.gimnasio.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** MEMBRESIA: contrato de un cliente con un plan. Se activa al validar el pago (RN-05). */
@Entity
@Table(name = "membresia")
public class Membresia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_membresia")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Cliente cliente;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_plan", nullable = false)
    private Plan plan;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio;

    @Column(name = "fecha_vencimiento", nullable = false)
    private LocalDate fechaVencimiento;

    /** Copia del precio del plan al contratar (el plan puede cambiar de precio despues). */
    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal precio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoMembresia estado = EstadoMembresia.PENDIENTE_PAGO;

    @OneToMany(mappedBy = "membresia")
    @OrderBy("fechaPago DESC")
    private List<Pago> pagos = new ArrayList<>();

    public Membresia() {
    }

    public enum EstadoMembresia { PENDIENTE_PAGO, ACTIVA, VENCIDA, CANCELADA }

    /** Vigente = activa y hoy esta dentro del periodo (RN-07). */
    @Transient
    public boolean estaVigente() {
        LocalDate hoy = LocalDate.now();
        return estado == EstadoMembresia.ACTIVA && !hoy.isBefore(fechaInicio) && !hoy.isAfter(fechaVencimiento);
    }

    @Transient
    public long getDiasRestantes() {
        if (fechaVencimiento == null) return 0;
        return Math.max(java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), fechaVencimiento), 0);
    }

    /** Suma de pagos confirmados (permite abonos parciales, RF-05.4). */
    @Transient
    public BigDecimal getMontoPagado() {
        return pagos.stream()
                .filter(p -> p.getEstado() == Pago.EstadoPago.CONFIRMADO)
                .map(Pago::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transient
    public BigDecimal getSaldo() {
        BigDecimal saldo = precio.subtract(getMontoPagado());
        return saldo.signum() < 0 ? BigDecimal.ZERO : saldo;
    }

    // ---------- Getters y setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public Plan getPlan() { return plan; }
    public void setPlan(Plan plan) { this.plan = plan; }

    public LocalDate getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDate fechaInicio) { this.fechaInicio = fechaInicio; }

    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }

    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }

    public EstadoMembresia getEstado() { return estado; }
    public void setEstado(EstadoMembresia estado) { this.estado = estado; }

    public List<Pago> getPagos() { return pagos; }
    public void setPagos(List<Pago> pagos) { this.pagos = pagos; }

}
