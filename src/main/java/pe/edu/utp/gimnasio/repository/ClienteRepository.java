package pe.edu.utp.gimnasio.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.edu.utp.gimnasio.model.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    Optional<Cliente> findByDni(String dni);

    boolean existsByDni(String dni);

    Optional<Cliente> findByUsuarioId(Long usuarioId);

    long countByActivoTrue();

    List<Cliente> findTop5ByOrderByIdDesc();

    long countByFechaRegistroBetween(LocalDate desde, LocalDate hasta);

    List<Cliente> findByActivoTrueOrderByApellidosAscNombresAsc();

    /** RF-02.4: busqueda por DNI, nombre o correo. */
    @Query("""
            SELECT c FROM Cliente c LEFT JOIN c.usuario u
            WHERE (:q = '' OR c.dni LIKE CONCAT('%', :q, '%')
                   OR LOWER(CONCAT(c.nombres, ' ', c.apellidos)) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(u.correo) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:soloActivos = false OR c.activo = true)
            ORDER BY c.apellidos, c.nombres
            """)
    Page<Cliente> buscar(@Param("q") String q, @Param("soloActivos") boolean soloActivos, Pageable pageable);
}
