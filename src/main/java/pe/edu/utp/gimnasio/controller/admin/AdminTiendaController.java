package pe.edu.utp.gimnasio.controller.admin;

import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.utp.gimnasio.controller.Acciones;
import pe.edu.utp.gimnasio.dto.PagoForm;
import pe.edu.utp.gimnasio.dto.ProductoForm;
import pe.edu.utp.gimnasio.dto.Reporte;
import pe.edu.utp.gimnasio.model.Categoria;
import pe.edu.utp.gimnasio.model.Pago;
import pe.edu.utp.gimnasio.model.Pedido;
import pe.edu.utp.gimnasio.service.CatalogoService;
import pe.edu.utp.gimnasio.service.PedidoService;
import pe.edu.utp.gimnasio.service.ReportePdfService;
import pe.edu.utp.gimnasio.service.ReporteService;

import java.time.LocalDate;

/** RF-10 (tienda: productos, categorias, pedidos) y RF-12 (reportes y PDF). */
@Controller
@RequestMapping("/admin")
public class AdminTiendaController {

    private final CatalogoService catalogoService;
    private final PedidoService pedidoService;
    private final ReporteService reporteService;
    private final ReportePdfService reportePdfService;

    public AdminTiendaController(CatalogoService catalogoService, PedidoService pedidoService,
                                 ReporteService reporteService, ReportePdfService reportePdfService) {
        this.catalogoService = catalogoService;
        this.pedidoService = pedidoService;
        this.reporteService = reporteService;
        this.reportePdfService = reportePdfService;
    }

    // ---------------- Productos ----------------

    @GetMapping("/productos")
    public String productos(Model model) {
        model.addAttribute("productos", catalogoService.productos());
        model.addAttribute("umbral", CatalogoService.UMBRAL_STOCK_BAJO);
        return "admin/productos/listar";
    }

    @GetMapping("/productos/nuevo")
    public String nuevoProducto(Model model) {
        model.addAttribute("producto", new ProductoForm());
        model.addAttribute("categorias", catalogoService.categoriasActivas());
        return "admin/productos/form";
    }

    @GetMapping("/productos/{id}/editar")
    public String editarProducto(@PathVariable Long id, Model model) {
        model.addAttribute("producto", catalogoService.aFormulario(catalogoService.producto(id)));
        model.addAttribute("categorias", catalogoService.categorias());
        return "admin/productos/form";
    }

    @PostMapping("/productos")
    public String guardarProducto(@Valid @ModelAttribute("producto") ProductoForm form, BindingResult br,
                                  Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("categorias", catalogoService.categorias());
            return "admin/productos/form";
        }
        return Acciones.ejecutar(ra, "/admin/productos",
                () -> "Producto " + catalogoService.guardarProducto(form).getNombre() + " guardado.");
    }

    @PostMapping("/productos/{id}/estado")
    public String estadoProducto(@PathVariable Long id, @RequestParam boolean activo, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/productos", () -> {
            catalogoService.cambiarEstadoProducto(id, activo);
            return activo ? "Producto reactivado." : "Producto desactivado.";
        });
    }

    // ---------------- Categorias (RF-10.3) ----------------

    @GetMapping("/categorias")
    public String categorias(Model model) {
        model.addAttribute("categorias", catalogoService.categorias());
        if (!model.containsAttribute("categoria")) model.addAttribute("categoria", new Categoria());
        return "admin/categorias";
    }

    @GetMapping("/categorias/{id}/editar")
    public String editarCategoria(@PathVariable Long id, Model model) {
        model.addAttribute("categoria", catalogoService.categoria(id));
        return categorias(model);
    }

    @PostMapping("/categorias")
    public String guardarCategoria(@Valid @ModelAttribute("categoria") Categoria categoria, BindingResult br,
                                   Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("categorias", catalogoService.categorias());
            return "admin/categorias";
        }
        return Acciones.ejecutar(ra, "/admin/categorias",
                () -> "Categoria " + catalogoService.guardarCategoria(categoria).getNombre() + " guardada.");
    }

    @PostMapping("/categorias/{id}/estado")
    public String estadoCategoria(@PathVariable Long id, @RequestParam boolean activo, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/categorias", () -> {
            catalogoService.cambiarEstadoCategoria(id, activo);
            return activo ? "Categoria activada." : "Categoria desactivada: sus productos no se muestran en el catalogo.";
        });
    }

    // ---------------- Pedidos (RF-10.10) ----------------

    @GetMapping("/pedidos")
    public String pedidos(@RequestParam(required = false) Pedido.EstadoPedido estado, Model model) {
        model.addAttribute("pedidos", pedidoService.listar(estado));
        model.addAttribute("estado", estado);
        model.addAttribute("estados", Pedido.EstadoPedido.values());
        return "admin/pedidos/listar";
    }

    @GetMapping("/pedidos/{id}")
    public String pedido(@PathVariable Long id, Model model) {
        Pedido p = pedidoService.buscarPorId(id);
        model.addAttribute("pedido", p);
        PagoForm pago = new PagoForm();
        pago.setPedidoId(id);
        pago.setMonto(p.getSaldo());
        model.addAttribute("pago", pago);
        model.addAttribute("metodos", Pago.MetodoPago.values());
        return "admin/pedidos/detalle";
    }

    @PostMapping("/pedidos/{id}/estado")
    public String estadoPedido(@PathVariable Long id, @RequestParam Pedido.EstadoPedido estado, RedirectAttributes ra) {
        return Acciones.ejecutar(ra, "/admin/pedidos/" + id, () -> {
            pedidoService.cambiarEstado(id, estado);
            return "Pedido #" + id + " ahora esta " + estado.name().toLowerCase() + ".";
        });
    }

    // ---------------- Reportes (RF-12) ----------------

    @GetMapping("/reportes")
    public String reportes(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                           Model model) {
        try {
            model.addAttribute("reporte", reporteService.generar(desde, hasta));
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("reporte", reporteService.generar(null, null));
        }
        return "admin/reportes";
    }

    /** RF-12.8: descarga del informe en PDF. */
    @GetMapping("/reportes/pdf")
    public ResponseEntity<byte[]> pdf(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        Reporte r = reporteService.generar(desde, hasta);
        byte[] pdf = reportePdfService.generar(r);
        String nombre = "reporte-imperium-" + r.getDesde() + "-al-" + r.getHasta() + ".pdf";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
