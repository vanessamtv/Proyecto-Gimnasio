package pe.edu.utp.gimnasio.model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** PLAN_NUTRICIONAL: plan alimenticio asignado a un cliente. */
@Entity
@Table(name = "plan_nutricional")
public class PlanNutricional {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_plan_nutricional")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Cliente cliente;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_nutricionista", nullable = false)
    private Nutricionista nutricionista;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(length = 300)
    private String objetivo;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio = LocalDate.now();

    @Column(name = "fecha_fin")
    private LocalDate fechaFin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoPlanNutricional estado = EstadoPlanNutricional.ACTIVO;

    @OneToMany(mappedBy = "planNutricional", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("horario ASC")
    private List<DetallePlanNutricional> detalles = new ArrayList<>();

    public PlanNutricional() {
    }

    public enum EstadoPlanNutricional { ACTIVO, FINALIZADO }

    // ---------- Getters y setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public Nutricionista getNutricionista() { return nutricionista; }
    public void setNutricionista(Nutricionista nutricionista) { this.nutricionista = nutricionista; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getObjetivo() { return objetivo; }
    public void setObjetivo(String objetivo) { this.objetivo = objetivo; }

    public LocalDate getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDate fechaInicio) { this.fechaInicio = fechaInicio; }

    public LocalDate getFechaFin() { return fechaFin; }
    public void setFechaFin(LocalDate fechaFin) { this.fechaFin = fechaFin; }

    public EstadoPlanNutricional getEstado() { return estado; }
    public void setEstado(EstadoPlanNutricional estado) { this.estado = estado; }

    public List<DetallePlanNutricional> getDetalles() { return detalles; }
    public void setDetalles(List<DetallePlanNutricional> detalles) { this.detalles = detalles; }

}
