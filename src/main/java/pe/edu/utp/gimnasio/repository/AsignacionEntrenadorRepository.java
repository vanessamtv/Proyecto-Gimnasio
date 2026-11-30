package pe.edu.utp.gimnasio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.gimnasio.model.*;

import java.util.List;

public interface AsignacionEntrenadorRepository extends JpaRepository<AsignacionEntrenador, Long> {

    List<AsignacionEntrenador> findByClienteIdOrderByFechaInicioDescIdDesc(Long clienteId);

    List<AsignacionEntrenador> findByClienteIdAndVigenteTrue(Long clienteId);

    List<AsignacionEntrenador> findByEntrenadorIdAndVigenteTrueOrderByClienteApellidosAsc(Long entrenadorId);

    boolean existsByClienteIdAndEntrenadorIdAndVigenteTrue(Long clienteId, Long entrenadorId);
}
