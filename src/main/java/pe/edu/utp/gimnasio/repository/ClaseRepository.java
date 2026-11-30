package pe.edu.utp.gimnasio.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.edu.utp.gimnasio.model.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ClaseRepository extends JpaRepository<Clase, Long> {

    /** Bloquea la fila de la clase mientras se reserva, para no superar el cupo (RN-08). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Clase c WHERE c.id = :id")
    Optional<Clase> findByIdParaReservar(@Param("id") Long id);

    List<Clase> findByFechaGreaterThanEqualOrderByFechaAscHoraInicioAsc(LocalDate fecha);

    List<Clase> findByFechaLessThanOrderByFechaDescHoraInicioDesc(LocalDate fecha, Pageable pageable);

    List<Clase> findByEstadoAndFechaGreaterThanEqualOrderByFechaAscHoraInicioAsc(Clase.EstadoClase estado, LocalDate fecha);

    List<Clase> findByEntrenadorIdAndFechaGreaterThanEqualOrderByFechaAscHoraInicioAsc(Long entrenadorId, LocalDate fecha);

    List<Clase> findByEntrenadorIdAndFechaLessThanOrderByFechaDescHoraInicioDesc(Long entrenadorId, LocalDate fecha, Pageable pageable);

    List<Clase> findByEntrenadorIdOrderByFechaDescHoraInicioDesc(Long entrenadorId);

    long countByFecha(LocalDate fecha);

    long countByEstadoAndFechaGreaterThanEqual(Clase.EstadoClase estado, LocalDate fecha);

    List<Clase> findByFechaBetweenOrderByFechaAscHoraInicioAsc(LocalDate desde, LocalDate hasta);
}
