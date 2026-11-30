package pe.edu.utp.gimnasio.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/** Alta o edicion de un producto (RF-10.1, RF-10.2). */
public class ProductoForm {

    private Long id;

    @NotNull(message = "Selecciona una categoria")
    private Long categoriaId;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100)
    private String nombre;

    @Size(max = 500)
    private String descripcion;

    @NotNull(message = "Indica el precio")
    @DecimalMin(value = "0.10", message = "El precio minimo es S/ 0.10")
    private BigDecimal precio;

    @NotNull(message = "Indica el stock")
    @Min(value = 0, message = "El stock no puede ser negativo")
    private Integer stock = 0;

    @Size(max = 500)
    @Pattern(regexp = "^$|https?://.+|/.+", message = "Usa una URL publica (https://...) o una ruta del proyecto (/img/...)")
    private String imagen;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCategoriaId() { return categoriaId; }
    public void setCategoriaId(Long categoriaId) { this.categoriaId = categoriaId; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }

    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }

    public String getImagen() { return imagen; }
    public void setImagen(String imagen) { this.imagen = imagen; }

}
