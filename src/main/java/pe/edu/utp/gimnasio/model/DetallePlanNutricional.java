package pe.edu.utp.gimnasio.model;

import jakarta.persistence.*;

import java.time.LocalTime;

/** DETALLE_PLAN_NUTRICIONAL: una comida del plan. */
@Entity
@Table(name = "detalle_plan_nutricional")
public class DetallePlanNutricional {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_detalle")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_plan_nutricional", nullable = false)
    private PlanNutricional planNutricional;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_comida", nullable = false, length = 20)
    private TipoComida tipoComida;

    @Column
    private LocalTime horario;

    @Column(nullable = false, length = 500)
    private String descripcion;

    @Column(length = 300)
    private String observaciones;

    public DetallePlanNutricional() {
    }

    public enum TipoComida {
        DESAYUNO("Desayuno"), MEDIA_MANANA("Refrigerio de media mañana"), ALMUERZO("Almuerzo"),
        MERIENDA("Refrigerio de la tarde"), CENA("Cena");

        private final String etiqueta;

        TipoComida(String etiqueta) { this.etiqueta = etiqueta; }

        public String getEtiqueta() { return etiqueta; }
    }

    // ---------- Getters y setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public PlanNutricional getPlanNutricional() { return planNutricional; }
    public void setPlanNutricional(PlanNutricional planNutricional) { this.planNutricional = planNutricional; }

    public TipoComida getTipoComida() { return tipoComida; }
    public void setTipoComida(TipoComida tipoComida) { this.tipoComida = tipoComida; }

    public LocalTime getHorario() { return horario; }
    public void setHorario(LocalTime horario) { this.horario = horario; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }

}
