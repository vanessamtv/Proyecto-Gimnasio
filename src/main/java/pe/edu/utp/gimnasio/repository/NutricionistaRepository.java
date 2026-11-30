package pe.edu.utp.gimnasio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.gimnasio.model.*;

import java.util.List;
import java.util.Optional;

public interface NutricionistaRepository extends JpaRepository<Nutricionista, Long> {

    boolean existsByDni(String dni);

    long countByActivoTrue();

    Optional<Nutricionista> findByUsuarioId(Long usuarioId);

    List<Nutricionista> findAllByOrderByActivoDescApellidosAsc();

    List<Nutricionista> findByActivoTrueOrderByApellidosAsc();
}
