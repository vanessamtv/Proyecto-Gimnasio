package pe.edu.utp.gimnasio.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.dto.PagoForm;
import pe.edu.utp.gimnasio.model.Membresia;
import pe.edu.utp.gimnasio.model.Pago;
import pe.edu.utp.gimnasio.model.Pago.EstadoPago;
import pe.edu.utp.gimnasio.model.Pedido;
import pe.edu.utp.gimnasio.repository.PagoRepository;

import java.math.BigDecimal;
import java.util.List;

/**
 * RF-05: pagos de membresias y de pedidos.
 *  - Metodos: efectivo, Yape, Plin y transferencia (RF-05.2).
 *  - Abonos parciales (RF-05.4) y pagos pendientes de verificacion / anulados (RF-05.6).
 *  - Un pago pertenece a una membresia O a un pedido (RN-14).
 */
@Service
@Transactional(readOnly = true)
public class PagoService {

    public static final int POR_PAGINA = 20;

    private final PagoRepository pagoRepository;
    private final MembresiaService membresiaService;
    private final PedidoService pedidoService;

    public PagoService(PagoRepository pagoRepository, MembresiaService membresiaService, PedidoService pedidoService) {
        this.pagoRepository = pagoRepository;
        this.membresiaService = membresiaService;
        this.pedidoService = pedidoService;
    }

    public Page<Pago> listar(EstadoPago estado, int pagina) {
        PageRequest page = PageRequest.of(Math.max(pagina, 0), POR_PAGINA);
        return estado == null
                ? pagoRepository.findAllByOrderByFechaPagoDesc(page)
                : pagoRepository.findByEstadoOrderByFechaPagoDesc(estado, page);
    }

    /** RF-05.8 y RF-02.6: historial de pagos de un cliente. */
    public List<Pago> deCliente(Long clienteId) {
        return pagoRepository.findByClienteId(clienteId);
    }

    public List<Pago> ultimos() {
        return pagoRepository.findTop6ByOrderByFechaPagoDesc();
    }

    public long contar(EstadoPago estado) {
        return pagoRepository.countByEstado(estado);
    }

    @Transactional
    public Pago registrar(PagoForm form) {
        boolean esMembresia = form.getMembresiaId() != null;
        boolean esPedido = form.getPedidoId() != null;
        if (esMembresia == esPedido) {
            throw new IllegalArgumentException("El pago debe corresponder a una membresia o a un pedido, no a ambos.");
        }

        Pago pago = new Pago();
        pago.setMonto(form.getMonto());
        pago.setMetodoPago(form.getMetodoPago());
        pago.setReferenciaOperacion(ClienteService.vacioANulo(form.getReferenciaOperacion()));
        // El efectivo se recibe en caja: siempre confirmado. Yape/Plin/transferencia pueden quedar por verificar.
        boolean confirmado = form.isConfirmado() || form.getMetodoPago() == Pago.MetodoPago.EFECTIVO;
        pago.setEstado(confirmado ? EstadoPago.CONFIRMADO : EstadoPago.PENDIENTE);

        if (form.getMetodoPago() != Pago.MetodoPago.EFECTIVO && pago.getReferenciaOperacion() == null) {
            throw new IllegalArgumentException("Ingresa el numero de operacion de " + form.getMetodoPago().name() + ".");
        }

        // No se permiten pagos duplicados por una misma operacion (mismo metodo y numero de operacion)
        if (pago.getReferenciaOperacion() != null
                && pagoRepository.existsByMetodoPagoAndReferenciaOperacionIgnoreCaseAndEstadoNot(
                        pago.getMetodoPago(), pago.getReferenciaOperacion(), EstadoPago.ANULADO)) {
            throw new IllegalArgumentException("La operacion " + pago.getReferenciaOperacion() + " de "
                    + pago.getMetodoPago() + " ya fue registrada.");
        }

        if (esMembresia) {
            Membresia m = membresiaService.buscarPorId(form.getMembresiaId());
            if (m.getEstado() != Membresia.EstadoMembresia.PENDIENTE_PAGO
                    && m.getEstado() != Membresia.EstadoMembresia.ACTIVA) {
                throw new IllegalStateException("No se puede pagar una membresia " + m.getEstado().name().toLowerCase() + ".");
            }
            validarMonto(form.getMonto(), m.getSaldo().subtract(pendientes(m.getPagos())));
            pago.setMembresia(m);
            pago = pagoRepository.save(pago);
            m.getPagos().add(pago);
            membresiaService.evaluarActivacion(m);
        } else {
            Pedido p = pedidoService.buscarPorId(form.getPedidoId());
            if (p.getEstado() != Pedido.EstadoPedido.PENDIENTE) {
                throw new IllegalStateException("Solo se registran pagos de pedidos pendientes.");
            }
            validarMonto(form.getMonto(), p.getSaldo().subtract(pendientes(p.getPagos())));
            pago.setPedido(p);
            pago = pagoRepository.save(pago);
            p.getPagos().add(pago);
            pedidoService.evaluarPago(p);
        }
        return pago;
    }

    /** Verificar un Yape / Plin / transferencia pendiente. */
    @Transactional
    public void confirmar(Long id) {
        Pago pago = buscar(id);
        if (pago.getEstado() != EstadoPago.PENDIENTE) {
            throw new IllegalStateException("Solo se confirman pagos pendientes.");
        }
        pago.setEstado(EstadoPago.CONFIRMADO);
        pagoRepository.save(pago);
        reevaluar(pago);
    }

    /** Anula sin borrar: queda en el historial (RF-05.6). */
    @Transactional
    public void anular(Long id) {
        Pago pago = buscar(id);
        if (pago.getEstado() == EstadoPago.ANULADO) {
            throw new IllegalStateException("El pago ya esta anulado.");
        }
        pago.setEstado(EstadoPago.ANULADO);
        pagoRepository.save(pago);
        reevaluar(pago);
    }

    private void reevaluar(Pago pago) {
        if (pago.getMembresia() != null) {
            membresiaService.evaluarActivacion(pago.getMembresia());
        } else {
            pedidoService.evaluarPago(pago.getPedido());
        }
    }

    private Pago buscar(Long id) {
        return pagoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe el pago " + id));
    }

    private static BigDecimal pendientes(List<Pago> pagos) {
        return pagos.stream().filter(p -> p.getEstado() == EstadoPago.PENDIENTE)
                .map(Pago::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static void validarMonto(BigDecimal monto, BigDecimal maximo) {
        if (maximo.signum() <= 0) {
            throw new IllegalStateException("No hay saldo pendiente por pagar.");
        }
        if (monto.compareTo(maximo) > 0) {
            throw new IllegalArgumentException("El monto supera el saldo pendiente (S/ " + maximo + ").");
        }
    }
}
