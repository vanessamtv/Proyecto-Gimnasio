package pe.edu.utp.gimnasio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.edu.utp.gimnasio.model.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    Optional<Reserva> findByClaseIdAndClienteId(Long claseId, Long clienteId);

    List<Reserva> findByClaseIdOrderByClienteApellidosAsc(Long claseId);

    List<Reserva> findByClienteIdOrderByClaseFechaDescClaseHoraInicioDesc(Long clienteId);

    @Query("""
            SELECT r FROM Reserva r
            WHERE r.cliente.id = :clienteId
              AND r.estado = :estado
              AND r.clase.fecha >= :hoy
            ORDER BY r.clase.fecha, r.clase.horaInicio
            """)
    List<Reserva> proximasDe(@Param("clienteId") Long clienteId, @Param("hoy") LocalDate hoy,
                             @Param("estado") Reserva.EstadoReserva estado);

    long countByClaseIdAndEstadoNot(Long claseId, Reserva.EstadoReserva estado);

    long countByEstadoAndClaseFechaGreaterThanEqual(Reserva.EstadoReserva estado, LocalDate fecha);
}
