package pe.edu.utp.gimnasio.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.edu.utp.gimnasio.model.*;

import java.time.LocalDate;
import java.util.List;

public interface MembresiaRepository extends JpaRepository<Membresia, Long> {

    List<Membresia> findByClienteIdOrderByFechaInicioDesc(Long clienteId);

    Page<Membresia> findAllByOrderByIdDesc(Pageable pageable);

    Page<Membresia> findByEstadoOrderByIdDesc(Membresia.EstadoMembresia estado, Pageable pageable);

    long countByEstado(Membresia.EstadoMembresia estado);

    List<Membresia> findByEstadoAndFechaVencimientoBefore(Membresia.EstadoMembresia estado, LocalDate fecha);

    /** RF-04.7: activas que vencen entre hoy y una fecha. */
    List<Membresia> findByEstadoAndFechaVencimientoBetweenOrderByFechaVencimientoAsc(
            Membresia.EstadoMembresia estado, LocalDate desde, LocalDate hasta);

    List<Membresia> findByEstadoAndFechaVencimientoBetweenOrderByFechaVencimientoDesc(
            Membresia.EstadoMembresia estado, LocalDate desde, LocalDate hasta);

    /** Ultima membresia activa o pendiente de un cliente (para encadenar renovaciones). */
    @Query("""
            SELECT MAX(m.fechaVencimiento) FROM Membresia m
            WHERE m.cliente.id = :clienteId
              AND m.estado IN :estados
            """)
    LocalDate ultimoVencimiento(@Param("clienteId") Long clienteId,
                                @Param("estados") List<Membresia.EstadoMembresia> estados);
}
