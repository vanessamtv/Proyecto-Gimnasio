package pe.edu.utp.gimnasio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.edu.utp.gimnasio.model.*;

import java.time.LocalDate;
import java.util.List;

public interface AsistenciaRepository extends JpaRepository<Asistencia, Long> {

    List<Asistencia> findByClienteIdOrderByFechaDescHoraEntradaDesc(Long clienteId);

    List<Asistencia> findByHoraSalidaIsNullOrderByHoraEntradaAsc();

    List<Asistencia> findByFechaOrderByHoraEntradaDesc(LocalDate fecha);

    List<Asistencia> findByClienteIdAndHoraSalidaIsNull(Long clienteId);

    long countByFecha(LocalDate fecha);

    List<Asistencia> findByClienteIdAndFechaOrderByHoraEntradaDesc(Long clienteId, LocalDate fecha);

    List<Asistencia> findTop100ByOrderByFechaDescHoraEntradaDesc();

    long countByFechaAndHoraSalidaIsNull(LocalDate fecha);

    long countByClienteIdAndFechaBetween(Long clienteId, LocalDate desde, LocalDate hasta);

    long countByFechaBetween(LocalDate desde, LocalDate hasta);

    @Query("""
            SELECT a.fecha, COUNT(a) FROM Asistencia a
            WHERE a.fecha BETWEEN :desde AND :hasta
            GROUP BY a.fecha ORDER BY a.fecha
            """)
    List<Object[]> contarPorDia(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);
}
