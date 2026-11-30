package pe.edu.utp.gimnasio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.edu.utp.gimnasio.model.*;

import java.time.LocalDateTime;
import java.util.List;

public interface DetallePedidoRepository extends JpaRepository<DetallePedido, Long> {

    /** RF-12.5: unidades y monto vendidos por producto en un periodo (sin pedidos cancelados). */
    @Query("""
            SELECT d.producto.nombre, SUM(d.cantidad), SUM(d.subtotal) FROM DetallePedido d
            WHERE d.pedido.estado <> :cancelado
              AND d.pedido.fechaPedido >= :desde AND d.pedido.fechaPedido < :hasta
            GROUP BY d.producto.nombre
            ORDER BY SUM(d.cantidad) DESC
            """)
    List<Object[]> productosVendidos(@Param("cancelado") Pedido.EstadoPedido cancelado,
                                     @Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
