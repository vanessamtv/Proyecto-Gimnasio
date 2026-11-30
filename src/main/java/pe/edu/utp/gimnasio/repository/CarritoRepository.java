package pe.edu.utp.gimnasio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.gimnasio.model.*;

import java.util.Optional;

public interface CarritoRepository extends JpaRepository<Carrito, Long> {

    Optional<Carrito> findFirstByClienteIdAndEstadoOrderByIdDesc(Long clienteId, Carrito.EstadoCarrito estado);
}
