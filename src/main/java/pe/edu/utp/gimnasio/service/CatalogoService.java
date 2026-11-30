package pe.edu.utp.gimnasio.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.dto.ProductoForm;
import pe.edu.utp.gimnasio.model.Categoria;
import pe.edu.utp.gimnasio.model.Producto;
import pe.edu.utp.gimnasio.repository.CategoriaRepository;
import pe.edu.utp.gimnasio.repository.ProductoRepository;

import java.util.List;

/** RF-10.1 a RF-10.5: categorias, productos y stock. */
@Service
@Transactional(readOnly = true)
public class CatalogoService {

    public static final int UMBRAL_STOCK_BAJO = 5;

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    public CatalogoService(CategoriaRepository categoriaRepository, ProductoRepository productoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
    }

    // ---------------- Categorias (RF-10.3) ----------------

    public List<Categoria> categorias() {
        return categoriaRepository.findAllByOrderByNombreAsc();
    }

    public List<Categoria> categoriasActivas() {
        return categoriaRepository.findByActivoTrueOrderByNombreAsc();
    }

    public Categoria categoria(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe la categoria " + id));
    }

    public long productosEnCategoria(Long categoriaId) {
        return productoRepository.countByCategoriaId(categoriaId);
    }

    @Transactional
    public Categoria guardarCategoria(Categoria datos) {
        Categoria c = datos.getId() == null ? new Categoria() : categoria(datos.getId());
        String nombre = datos.getNombre().trim();
        if (!nombre.equalsIgnoreCase(c.getNombre() == null ? "" : c.getNombre())
                && categoriaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new IllegalArgumentException("Ya existe la categoria " + nombre);
        }
        c.setNombre(nombre);
        c.setDescripcion(ClienteService.vacioANulo(datos.getDescripcion()));
        return categoriaRepository.save(c);
    }

    @Transactional
    public void cambiarEstadoCategoria(Long id, boolean activo) {
        Categoria c = categoria(id);
        c.setActivo(activo);
        categoriaRepository.save(c);
    }

    // ---------------- Productos ----------------

    public List<Producto> productos() {
        return productoRepository.findAllByOrderByNombreAsc();
    }

    /** RF-10.5: catalogo (solo productos activos de categorias activas). */
    public List<Producto> catalogo(Long categoriaId) {
        List<Producto> base = categoriaId == null
                ? productoRepository.findByActivoTrueOrderByNombreAsc()
                : productoRepository.findByActivoTrueAndCategoriaIdOrderByNombreAsc(categoriaId);
        return base.stream().filter(p -> p.getCategoria().isActivo()).toList();
    }

    public Producto producto(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe el producto " + id));
    }

    public List<Producto> stockBajo() {
        return productoRepository.findByActivoTrueAndStockLessThanEqualOrderByStockAsc(UMBRAL_STOCK_BAJO);
    }

    public long contarStockBajo() {
        return productoRepository.countByActivoTrueAndStockLessThanEqual(UMBRAL_STOCK_BAJO);
    }

    @Transactional
    public Producto guardarProducto(ProductoForm form) {
        Producto p = form.getId() == null ? new Producto() : producto(form.getId());
        p.setCategoria(categoria(form.getCategoriaId()));
        p.setNombre(form.getNombre().trim());
        p.setDescripcion(ClienteService.vacioANulo(form.getDescripcion()));
        p.setPrecio(form.getPrecio());
        p.setStock(form.getStock());
        p.setImagen(ClienteService.vacioANulo(form.getImagen()));
        return productoRepository.save(p);
    }

    public ProductoForm aFormulario(Producto p) {
        ProductoForm f = new ProductoForm();
        f.setId(p.getId());
        f.setCategoriaId(p.getCategoria().getId());
        f.setNombre(p.getNombre());
        f.setDescripcion(p.getDescripcion());
        f.setPrecio(p.getPrecio());
        f.setStock(p.getStock());
        f.setImagen(p.getImagen());
        return f;
    }

    /** Los productos con ventas no se borran: se desactivan. */
    @Transactional
    public void cambiarEstadoProducto(Long id, boolean activo) {
        Producto p = producto(id);
        p.setActivo(activo);
        productoRepository.save(p);
    }
}
