package pe.edu.utp.gimnasio.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import pe.edu.utp.gimnasio.service.CatalogoService;

/** RF-10.5: catalogo de la tienda (todos los roles lo ven; solo el cliente compra). */
@Controller
public class TiendaController {

    private final CatalogoService catalogoService;

    public TiendaController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    @GetMapping("/tienda")
    public String catalogo(@RequestParam(required = false) Long categoria, Model model) {
        model.addAttribute("productos", catalogoService.catalogo(categoria));
        model.addAttribute("categorias", catalogoService.categoriasActivas());
        model.addAttribute("categoriaActual", categoria);
        return "tienda/catalogo";
    }

    /** Detalle del producto con su imagen. */
    @GetMapping("/tienda/{id}")
    public String detalle(@org.springframework.web.bind.annotation.PathVariable Long id, Model model) {
        var producto = catalogoService.producto(id);
        if (!producto.isActivo()) throw new IllegalArgumentException("El producto no esta disponible.");
        model.addAttribute("producto", producto);
        model.addAttribute("relacionados", catalogoService.catalogo(producto.getCategoria().getId()).stream()
                .filter(p -> !p.getId().equals(id)).limit(4).toList());
        return "tienda/detalle";
    }
}
