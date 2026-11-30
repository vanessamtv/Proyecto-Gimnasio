package pe.edu.utp.gimnasio.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

/** EJERCICIO: catalogo de movimientos. */
@Entity
@Table(name = "ejercicio")
public class Ejercicio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_ejercicio")
    private Long id;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 80)
    @Column(nullable = false, unique = true, length = 80)
    private String nombre;

    @Size(max = 300)
    @Column(length = 300)
    private String descripcion;

    @Size(max = 50)
    @Column(name = "grupo_muscular", length = 50)
    private String grupoMuscular;

    public Ejercicio() {
    }

    public Ejercicio(String nombre, String descripcion, String grupoMuscular) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.grupoMuscular = grupoMuscular;
    }

    // ---------- Getters y setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getGrupoMuscular() { return grupoMuscular; }
    public void setGrupoMuscular(String grupoMuscular) { this.grupoMuscular = grupoMuscular; }

}
