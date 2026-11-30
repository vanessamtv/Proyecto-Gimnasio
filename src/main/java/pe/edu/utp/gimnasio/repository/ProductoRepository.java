package pe.edu.utp.gimnasio.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.edu.utp.gimnasio.model.*;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    List<Producto> findAllByOrderByNombreAsc();

    List<Producto> findByActivoTrueOrderByNombreAsc();

    List<Producto> findByActivoTrueAndCategoriaIdOrderByNombreAsc(Long categoriaId);

    List<Producto> findByActivoTrueAndStockLessThanEqualOrderByStockAsc(int umbral);

    long countByActivoTrueAndStockLessThanEqual(int umbral);

    long countByCategoriaId(Long categoriaId);

    /** Bloquea el producto al descontar stock (RN-13). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Producto p WHERE p.id = :id")
    Optional<Producto> findByIdParaActualizarStock(@Param("id") Long id);
}
