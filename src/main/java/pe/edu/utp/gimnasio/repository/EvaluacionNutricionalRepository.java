package pe.edu.utp.gimnasio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.gimnasio.model.*;

import java.util.List;

public interface EvaluacionNutricionalRepository extends JpaRepository<EvaluacionNutricional, Long> {

    List<EvaluacionNutricional> findByClienteIdOrderByFechaEvaluacionDescIdDesc(Long clienteId);

    List<EvaluacionNutricional> findByNutricionistaIdOrderByFechaEvaluacionDescIdDesc(Long nutricionistaId);

    long countByNutricionistaId(Long nutricionistaId);
}
