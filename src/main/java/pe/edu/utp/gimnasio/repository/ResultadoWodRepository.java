package pe.edu.utp.gimnasio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.gimnasio.model.*;

import java.util.List;
import java.util.Optional;

public interface ResultadoWodRepository extends JpaRepository<ResultadoWod, Long> {

    Optional<ResultadoWod> findByWodIdAndClienteId(Long wodId, Long clienteId);

    List<ResultadoWod> findByWodIdOrderByPuntuacionDescFechaRegistroAsc(Long wodId);

    List<ResultadoWod> findByClienteIdOrderByFechaRegistroDesc(Long clienteId);

    /** Resultados recientes en los WOD de un entrenador. */
    List<ResultadoWod> findTop8ByWodEntrenadorIdOrderByFechaRegistroDesc(Long entrenadorId);
}
