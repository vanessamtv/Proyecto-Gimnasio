package pe.edu.utp.gimnasio.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** CLASE: sesion programada con capacidad maxima (RN-08). */
@Entity
@Table(name = "clase")
public class Clase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_clase")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_entrenador", nullable = false)
    private Entrenador entrenador;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 80)
    @Column(nullable = false, length = 80)
    private String nombre;

    @Size(max = 300)
    @Column(length = 300)
    private String descripcion;

    @NotNull(message = "Indica la fecha")
    @Column(nullable = false)
    private LocalDate fecha;

    @NotNull(message = "Indica la hora de inicio")
    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @NotNull(message = "Indica la hora de fin")
    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin;

    @NotNull(message = "Indica la capacidad")
    @Min(value = 1, message = "La capacidad minima es 1")
    @Max(value = 100, message = "La capacidad maxima es 100")
    @Column(name = "capacidad_maxima", nullable = false)
    private Integer capacidadMaxima;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoClase estado = EstadoClase.PROGRAMADA;

    @OneToMany(mappedBy = "clase")
    private List<Reserva> reservas = new ArrayList<>();

    public Clase() {
    }

    public enum EstadoClase { PROGRAMADA, FINALIZADA, CANCELADA }

    /** Reservas que ocupan cupo (todas menos las canceladas). */
    @Transient
    public long getCuposOcupados() {
        return reservas.stream().filter(Reserva::ocupaCupo).count();
    }

    @Transient
    public long getCuposDisponibles() {
        return Math.max(capacidadMaxima - getCuposOcupados(), 0);
    }

    @Transient
    public LocalDateTime getInicio() {
        return LocalDateTime.of(fecha, horaInicio);
    }

    @Transient
    public boolean yaEmpezo() {
        return !LocalDateTime.now().isBefore(getInicio());
    }

    // ---------- Getters y setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Entrenador getEntrenador() { return entrenador; }
    public void setEntrenador(Entrenador entrenador) { this.entrenador = entrenador; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }

    public LocalTime getHoraInicio() { return horaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }

    public LocalTime getHoraFin() { return horaFin; }
    public void setHoraFin(LocalTime horaFin) { this.horaFin = horaFin; }

    public Integer getCapacidadMaxima() { return capacidadMaxima; }
    public void setCapacidadMaxima(Integer capacidadMaxima) { this.capacidadMaxima = capacidadMaxima; }

    public EstadoClase getEstado() { return estado; }
    public void setEstado(EstadoClase estado) { this.estado = estado; }

    public List<Reserva> getReservas() { return reservas; }
    public void setReservas(List<Reserva> reservas) { this.reservas = reservas; }

}
