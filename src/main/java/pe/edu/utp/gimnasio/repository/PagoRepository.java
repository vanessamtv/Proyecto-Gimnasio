package pe.edu.utp.gimnasio.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.edu.utp.gimnasio.model.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    Page<Pago> findAllByOrderByFechaPagoDesc(Pageable pageable);

    Page<Pago> findByEstadoOrderByFechaPagoDesc(Pago.EstadoPago estado, Pageable pageable);

    long countByEstado(Pago.EstadoPago estado);

    /** Evita registrar dos veces la misma operacion de Yape / Plin / transferencia. */
    boolean existsByMetodoPagoAndReferenciaOperacionIgnoreCaseAndEstadoNot(
            Pago.MetodoPago metodoPago, String referenciaOperacion, Pago.EstadoPago estado);

    List<Pago> findTop6ByOrderByFechaPagoDesc();

    @Query("""
            SELECT p FROM Pago p LEFT JOIN p.membresia m LEFT JOIN p.pedido pe
            WHERE m.cliente.id = :clienteId OR pe.cliente.id = :clienteId
            ORDER BY p.fechaPago DESC
            """)
    List<Pago> findByClienteId(@Param("clienteId") Long clienteId);

    /** Ingresos confirmados de un periodo; tipo = 'M' membresias, 'P' pedidos. */
    @Query("""
            SELECT SUM(p.monto) FROM Pago p
            WHERE p.estado = :confirmado
              AND p.fechaPago >= :desde AND p.fechaPago < :hasta
              AND ((:tipo = 'M' AND p.membresia IS NOT NULL) OR (:tipo = 'P' AND p.pedido IS NOT NULL))
            """)
    BigDecimal sumarConfirmados(@Param("confirmado") Pago.EstadoPago confirmado,
                                @Param("tipo") String tipo,
                                @Param("desde") LocalDateTime desde,
                                @Param("hasta") LocalDateTime hasta);

    @Query("""
            SELECT p.metodoPago, SUM(p.monto) FROM Pago p
            WHERE p.estado = :confirmado
              AND p.fechaPago >= :desde AND p.fechaPago < :hasta
            GROUP BY p.metodoPago
            """)
    List<Object[]> sumarPorMetodo(@Param("confirmado") Pago.EstadoPago confirmado,
                                  @Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
