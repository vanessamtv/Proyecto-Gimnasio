package pe.edu.utp.gimnasio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.gimnasio.model.*;

import java.util.List;

public interface AsignacionNutricionistaRepository extends JpaRepository<AsignacionNutricionista, Long> {

    List<AsignacionNutricionista> findByClienteIdOrderByFechaInicioDescIdDesc(Long clienteId);

    List<AsignacionNutricionista> findByClienteIdAndVigenteTrue(Long clienteId);

    List<AsignacionNutricionista> findByNutricionistaIdAndVigenteTrueOrderByClienteApellidosAsc(Long nutricionistaId);

    boolean existsByClienteIdAndNutricionistaIdAndVigenteTrue(Long clienteId, Long nutricionistaId);
}
