package pe.edu.utp.gimnasio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.gimnasio.model.*;

import java.util.List;

public interface PlanRepository extends JpaRepository<Plan, Long> {

    List<Plan> findAllByOrderByDuracionDiasAsc();

    List<Plan> findByActivoTrueOrderByDuracionDiasAsc();

    boolean existsByNombreIgnoreCase(String nombre);
}
