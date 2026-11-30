package pe.edu.utp.gimnasio.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.model.*;
import pe.edu.utp.gimnasio.model.Pedido.EstadoPedido;
import pe.edu.utp.gimnasio.repository.CarritoRepository;
import pe.edu.utp.gimnasio.repository.PedidoRepository;
import pe.edu.utp.gimnasio.repository.ProductoRepository;

import java.math.BigDecimal;
import java.util.List;

/**
 * RF-10.6 a RF-10.12: carrito y pedidos.
 * El stock se descuenta al confirmar el pedido (RF-10.11) y nunca puede quedar negativo (RN-13).
 * Cada detalle guarda el precio del momento de la compra (RN-12).
 */
@Service
@Transactional(readOnly = true)
public class PedidoService {

    public static final int MAX_POR_PRODUCTO = 20;

    private final CarritoRepository carritoRepository;
    private final PedidoRepository pedidoRepository;
    private final ProductoRepository productoRepository;
    private final CatalogoService catalogoService;

    public PedidoService(CarritoRepository carritoRepository,
                         PedidoRepository pedidoRepository,
                         ProductoRepository productoRepository,
                         CatalogoService catalogoService) {
        this.carritoRepository = carritoRepository;
        this.pedidoRepository = pedidoRepository;
        this.productoRepository = productoRepository;
        this.catalogoService = catalogoService;
    }

    // ---------------- Carrito ----------------

    /** Devuelve el carrito activo sin crearlo (para mostrar el contador). */
    public Carrito carritoDe(Long clienteId) {
        return carritoRepository.findFirstByClienteIdAndEstadoOrderByIdDesc(clienteId, Carrito.EstadoCarrito.ACTIVO)
                .orElse(null);
    }

    @Transactional
    public Carrito carritoActivo(Cliente cliente) {
        return carritoRepository.findFirstByClienteIdAndEstadoOrderByIdDesc(cliente.getId(), Carrito.EstadoCarrito.ACTIVO)
                .orElseGet(() -> {
                    Carrito c = new Carrito();
                    c.setCliente(cliente);
                    return carritoRepository.save(c);
                });
    }

    /** RF-10.6: agrega o suma cantidad, validando stock (RN-13). */
    @Transactional
    public void agregar(Cliente cliente, Long productoId, int cantidad) {
        if (cantidad < 1) throw new IllegalArgumentException("La cantidad minima es 1.");
        Producto producto = catalogoService.producto(productoId);
        if (!producto.isActivo() || !producto.getCategoria().isActivo()) {
            throw new IllegalStateException("El producto no esta disponible.");
        }
        Carrito carrito = carritoActivo(cliente);
        DetalleCarrito linea = carrito.getDetalles().stream()
                .filter(d -> d.getProducto().getId().equals(productoId)).findFirst().orElse(null);
        int nueva = (linea == null ? 0 : linea.getCantidad()) + cantidad;
        validarCantidad(producto, nueva);
        if (linea == null) {
            linea = new DetalleCarrito();
            linea.setCarrito(carrito);
            linea.setProducto(producto);
            carrito.getDetalles().add(linea);
        }
        linea.setCantidad(nueva);
        carritoRepository.save(carrito);
    }

    /** RF-10.7: cambiar cantidad (0 = quitar). */
    @Transactional
    public void actualizarCantidad(Cliente cliente, Long detalleId, int cantidad) {
        Carrito carrito = carritoActivo(cliente);
        DetalleCarrito linea = carrito.getDetalles().stream()
                .filter(d -> d.getId().equals(detalleId)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("El producto no esta en tu carrito."));
        if (cantidad <= 0) {
            carrito.getDetalles().remove(linea);
        } else {
            validarCantidad(linea.getProducto(), cantidad);
            linea.setCantidad(cantidad);
        }
        carritoRepository.save(carrito);
    }

    /** RF-10.8 y RF-10.9: convierte el carrito en pedido y descuenta stock. */
    @Transactional
    public Pedido confirmar(Cliente cliente, String direccionEntrega) {
        Carrito carrito = carritoActivo(cliente);
        if (carrito.getDetalles().isEmpty()) {
            throw new IllegalStateException("Tu carrito esta vacio.");
        }
        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedido.setDireccionEntrega(ClienteService.vacioANulo(direccionEntrega));

        BigDecimal subtotal = BigDecimal.ZERO;
        for (DetalleCarrito linea : carrito.getDetalles()) {
            Producto p = productoRepository.findByIdParaActualizarStock(linea.getProducto().getId())
                    .orElseThrow(() -> new IllegalStateException("Producto no encontrado"));
            if (!p.isActivo()) {
                throw new IllegalStateException(p.getNombre() + " ya no esta disponible. Quitalo del carrito.");
            }
            if (linea.getCantidad() > p.getStock()) {
                throw new IllegalStateException("Solo quedan " + p.getStock() + " unidades de " + p.getNombre() + ".");
            }
            p.setStock(p.getStock() - linea.getCantidad());

            DetallePedido d = new DetallePedido();
            d.setPedido(pedido);
            d.setProducto(p);
            d.setCantidad(linea.getCantidad());
            d.setPrecioUnitario(p.getPrecio());
            d.setSubtotal(p.getPrecio().multiply(BigDecimal.valueOf(linea.getCantidad())));
            pedido.getDetalles().add(d);
            subtotal = subtotal.add(d.getSubtotal());
        }
        pedido.setSubtotal(subtotal);
        pedido.setTotal(subtotal); // recojo en el box: sin costo de envio
        pedido = pedidoRepository.save(pedido);

        carrito.setEstado(Carrito.EstadoCarrito.CONVERTIDO);
        carritoRepository.save(carrito);
        return pedido;
    }

    // ---------------- Pedidos ----------------

    public Pedido buscarPorId(Long id) {
        return pedidoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe el pedido " + id));
    }

    public List<Pedido> listar(EstadoPedido estado) {
        return estado == null ? pedidoRepository.findAllByOrderByFechaPedidoDesc()
                : pedidoRepository.findByEstadoOrderByFechaPedidoDesc(estado);
    }

    /** RF-10.12. */
    public List<Pedido> deCliente(Long clienteId) {
        return pedidoRepository.findByClienteIdOrderByFechaPedidoDesc(clienteId);
    }

    public long contar(EstadoPedido estado) {
        return pedidoRepository.countByEstado(estado);
    }

    /** RF-10.10: el administrador avanza el estado. */
    @Transactional
    public void cambiarEstado(Long id, EstadoPedido nuevo) {
        Pedido p = buscarPorId(id);
        EstadoPedido actual = p.getEstado();
        if (nuevo == EstadoPedido.CANCELADO) {
            cancelar(p);
            return;
        }
        boolean valido = (actual == EstadoPedido.PENDIENTE && nuevo == EstadoPedido.PAGADO)
                || (actual == EstadoPedido.PAGADO && nuevo == EstadoPedido.ENTREGADO);
        if (!valido) {
            throw new IllegalStateException("No se puede pasar de " + actual + " a " + nuevo + ".");
        }
        if (nuevo == EstadoPedido.PAGADO && p.getSaldo().signum() > 0) {
            throw new IllegalStateException("El pedido tiene saldo pendiente: registra el pago primero.");
        }
        p.setEstado(nuevo);
        pedidoRepository.save(p);
    }

    /** El cliente puede cancelar su pedido mientras este pendiente. */
    @Transactional
    public void cancelarPorCliente(Long id, Cliente cliente) {
        Pedido p = buscarPorId(id);
        if (!p.getCliente().getId().equals(cliente.getId())) {
            throw new IllegalArgumentException("No se encontro el pedido.");
        }
        if (p.getEstado() != EstadoPedido.PENDIENTE) {
            throw new IllegalStateException("Solo puedes cancelar pedidos pendientes.");
        }
        cancelar(p);
    }

    /** Devuelve el stock de un pedido cancelado. */
    private void cancelar(Pedido p) {
        if (p.getEstado() == EstadoPedido.CANCELADO || p.getEstado() == EstadoPedido.ENTREGADO) {
            throw new IllegalStateException("El pedido ya esta " + p.getEstado().name().toLowerCase() + ".");
        }
        if (p.getMontoPagado().signum() > 0) {
            throw new IllegalStateException("El pedido tiene pagos confirmados: anulalos antes de cancelarlo.");
        }
        for (DetallePedido d : p.getDetalles()) {
            Producto prod = productoRepository.findByIdParaActualizarStock(d.getProducto().getId()).orElseThrow();
            prod.setStock(prod.getStock() + d.getCantidad());
        }
        p.setEstado(EstadoPedido.CANCELADO);
        pedidoRepository.save(p);
    }

    /** Llamado por PagoService: pagado por completo -> PAGADO; si se anula un pago -> vuelve a PENDIENTE. */
    @Transactional
    public void evaluarPago(Pedido p) {
        boolean pagado = p.getSaldo().signum() == 0;
        if (p.getEstado() == EstadoPedido.PENDIENTE && pagado) {
            p.setEstado(EstadoPedido.PAGADO);
        } else if (p.getEstado() == EstadoPedido.PAGADO && !pagado) {
            p.setEstado(EstadoPedido.PENDIENTE);
        }
        pedidoRepository.save(p);
    }

    private static void validarCantidad(Producto p, int cantidad) {
        if (cantidad > MAX_POR_PRODUCTO) {
            throw new IllegalArgumentException("Maximo " + MAX_POR_PRODUCTO + " unidades por producto.");
        }
        if (cantidad > p.getStock()) {
            throw new IllegalStateException("Solo hay " + p.getStock() + " unidades de " + p.getNombre() + ".");
        }
    }
}
