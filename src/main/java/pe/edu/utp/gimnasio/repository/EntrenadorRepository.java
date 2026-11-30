package pe.edu.utp.gimnasio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.gimnasio.model.*;

import java.util.List;
import java.util.Optional;

public interface EntrenadorRepository extends JpaRepository<Entrenador, Long> {

    boolean existsByDni(String dni);

    long countByActivoTrue();

    Optional<Entrenador> findByUsuarioId(Long usuarioId);

    List<Entrenador> findAllByOrderByActivoDescApellidosAsc();

    List<Entrenador> findByActivoTrueOrderByApellidosAsc();
}
