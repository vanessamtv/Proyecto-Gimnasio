package pe.edu.utp.gimnasio.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** WOD: entrenamiento del dia creado por un entrenador. */
@Entity
@Table(name = "wod")
public class Wod {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_wod")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_entrenador", nullable = false)
    private Entrenador entrenador;

    @ManyToOne(optional = true)
    @JoinColumn(name = "id_clase")
    private Clase clase;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 80)
    @Column(nullable = false, length = 80)
    private String nombre;

    @Size(max = 500)
    @Column(length = 500)
    private String descripcion;

    @NotNull(message = "Selecciona el tipo")
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_entrenamiento", nullable = false, length = 20)
    private TipoEntrenamiento tipoEntrenamiento;

    @NotNull(message = "Indica la fecha")
    @Column(nullable = false)
    private LocalDate fecha;

    /** Minutos. */
    @Min(value = 1, message = "Minimo 1 minuto")
    @Max(value = 180, message = "Maximo 180 minutos")
    @Column(name = "tiempo_objetivo")
    private Integer tiempoObjetivo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoWod estado = EstadoWod.BORRADOR;

    @OneToMany(mappedBy = "wod", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<DetalleWod> detalles = new ArrayList<>();

    @OneToMany(mappedBy = "wod")
    private List<ResultadoWod> resultados = new ArrayList<>();

    public Wod() {
    }

    public enum TipoEntrenamiento { FOR_TIME, AMRAP, EMOM, TABATA, CHIPPER, FUERZA }

    public enum EstadoWod { BORRADOR, PUBLICADO }

    @Transient
    public boolean isPublicado() {
        return estado == EstadoWod.PUBLICADO;
    }

    // ---------- Getters y setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Entrenador getEntrenador() { return entrenador; }
    public void setEntrenador(Entrenador entrenador) { this.entrenador = entrenador; }

    public Clase getClase() { return clase; }
    public void setClase(Clase clase) { this.clase = clase; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public TipoEntrenamiento getTipoEntrenamiento() { return tipoEntrenamiento; }
    public void setTipoEntrenamiento(TipoEntrenamiento tipoEntrenamiento) { this.tipoEntrenamiento = tipoEntrenamiento; }

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }

    public Integer getTiempoObjetivo() { return tiempoObjetivo; }
    public void setTiempoObjetivo(Integer tiempoObjetivo) { this.tiempoObjetivo = tiempoObjetivo; }

    public EstadoWod getEstado() { return estado; }
    public void setEstado(EstadoWod estado) { this.estado = estado; }

    public List<DetalleWod> getDetalles() { return detalles; }
    public void setDetalles(List<DetalleWod> detalles) { this.detalles = detalles; }

    public List<ResultadoWod> getResultados() { return resultados; }
    public void setResultados(List<ResultadoWod> resultados) { this.resultados = resultados; }

}
