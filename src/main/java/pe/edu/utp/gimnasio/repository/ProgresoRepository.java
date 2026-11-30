package pe.edu.utp.gimnasio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.gimnasio.model.*;

import java.util.List;

public interface ProgresoRepository extends JpaRepository<Progreso, Long> {

    List<Progreso> findByClienteIdOrderByFechaEvaluacionAscIdAsc(Long clienteId);
}
