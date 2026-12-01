package pe.edu.utp.gimnasio.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.edu.utp.gimnasio.model.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    long countByRolNombreAndActivoTrue(String rol);

    /*
     * Filtro del modulo Usuarios y roles: rol + rango de fecha de registro (fecha_creacion).
     * rol = '' significa "todos" y el rango siempre llega con valores (nunca null) para que
     * PostgreSQL no tenga que adivinar el tipo de un parametro nulo.
     */
    String FILTRO = " WHERE (:rol = '' OR r.nombre = :rol)"
            + " AND u.fechaCreacion >= :desde AND u.fechaCreacion < :hasta";

    @Query(value = "SELECT u FROM Usuario u JOIN FETCH u.rol r" + FILTRO + " ORDER BY u.fechaCreacion DESC, u.correo",
           countQuery = "SELECT COUNT(u) FROM Usuario u JOIN u.rol r" + FILTRO)
    Page<Usuario> filtrar(@Param("rol") String rol, @Param("desde") LocalDateTime desde,
                          @Param("hasta") LocalDateTime hasta, Pageable pageable);

    /** Cantidad por rol con los mismos filtros: una sola consulta con GROUP BY. Filas: [nombreRol, cantidad]. */
    @Query("SELECT r.nombre, COUNT(u) FROM Usuario u JOIN u.rol r" + FILTRO + " GROUP BY r.nombre")
    List<Object[]> contarPorRol(@Param("rol") String rol, @Param("desde") LocalDateTime desde,
                                @Param("hasta") LocalDateTime hasta);

    // ----- Solo datos de demostracion: fecha de registro coherente (fecha_creacion no se actualiza desde JPA) -----

    @Modifying
    @Query(value = "UPDATE usuario u SET fecha_creacion = c.fecha_registro + TIME '09:00' FROM cliente c"
            + " WHERE c.id_usuario = u.id_usuario AND u.correo LIKE '%@demo.imperiumcross.pe'", nativeQuery = true)
    int alinearFechasClientesDemo();

    @Modifying
    @Query(value = "UPDATE usuario SET fecha_creacion = :fecha WHERE correo IN (:correos)", nativeQuery = true)
    int cambiarFechaCreacion(@Param("correos") List<String> correos, @Param("fecha") LocalDateTime fecha);
}
