package pe.edu.utp.gimnasio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.gimnasio.model.*;

import java.time.LocalDate;
import java.util.List;

public interface WodRepository extends JpaRepository<Wod, Long> {

    List<Wod> findByEntrenadorIdOrderByFechaDescIdDesc(Long entrenadorId);

    List<Wod> findByEstadoOrderByFechaDescIdDesc(Wod.EstadoWod estado);

    List<Wod> findAllByOrderByFechaDescIdDesc();

    List<Wod> findByEstadoAndFecha(Wod.EstadoWod estado, LocalDate fecha);
}
