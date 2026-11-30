package pe.edu.utp.gimnasio.model;

import jakarta.persistence.*;

/** ROL: catalogo de roles del sistema (RN-01: cada usuario tiene un unico rol). */
@Entity
@Table(name = "rol")
public class Rol {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_rol")
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String nombre;

    @Column(length = 200)
    private String descripcion;

    public Rol() {
    }

    public static final String ADMIN = "ADMIN";
    public static final String ENTRENADOR = "ENTRENADOR";
    public static final String CLIENTE = "CLIENTE";
    public static final String NUTRICIONISTA = "NUTRICIONISTA";

    public Rol(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    /** Nombre legible para las vistas. */
    @Transient
    public String getEtiqueta() {
        return switch (nombre) {
            case ADMIN -> "Administrador";
            case ENTRENADOR -> "Entrenador";
            case NUTRICIONISTA -> "Nutricionista";
            default -> "Cliente";
        };
    }

    // ---------- Getters y setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

}
