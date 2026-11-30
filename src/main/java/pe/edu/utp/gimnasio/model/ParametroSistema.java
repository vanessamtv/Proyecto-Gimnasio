package pe.edu.utp.gimnasio.model;

import jakarta.persistence.*;

/** Complemento: parametros configurables (p. ej. habilitar el servicio de nutricion). */
@Entity
@Table(name = "parametro_sistema")
public class ParametroSistema {

    @Id
    @Column(length = 60)
    private String clave;

    @Column(nullable = false, length = 200)
    private String valor;

    public ParametroSistema() {
    }

    public static final String NUTRICION_HABILITADA = "nutricion.habilitada";

    public ParametroSistema(String clave, String valor) {
        this.clave = clave;
        this.valor = valor;
    }

    // ---------- Getters y setters ----------

    public String getClave() { return clave; }
    public void setClave(String clave) { this.clave = clave; }

    public String getValor() { return valor; }
    public void setValor(String valor) { this.valor = valor; }

}
