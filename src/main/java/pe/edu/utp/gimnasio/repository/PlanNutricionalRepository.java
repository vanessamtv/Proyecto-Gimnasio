package pe.edu.utp.gimnasio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.gimnasio.model.*;

import java.util.List;

public interface PlanNutricionalRepository extends JpaRepository<PlanNutricional, Long> {

    List<PlanNutricional> findByClienteIdOrderByFechaInicioDescIdDesc(Long clienteId);

    long countByNutricionistaIdAndEstado(Long nutricionistaId, PlanNutricional.EstadoPlanNutricional estado);

    List<PlanNutricional> findByClienteIdAndEstadoOrderByFechaInicioDesc(Long clienteId, PlanNutricional.EstadoPlanNutricional estado);
}
