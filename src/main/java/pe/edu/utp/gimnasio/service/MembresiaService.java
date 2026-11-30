package pe.edu.utp.gimnasio.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.dto.MembresiaForm;
import pe.edu.utp.gimnasio.model.Cliente;
import pe.edu.utp.gimnasio.model.Membresia;
import pe.edu.utp.gimnasio.model.Membresia.EstadoMembresia;
import pe.edu.utp.gimnasio.model.Plan;
import pe.edu.utp.gimnasio.repository.MembresiaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * RF-04: membresias. Ciclo de vida:
 *   PENDIENTE_PAGO --(pago completo, RN-05)--> ACTIVA --(vence)--> VENCIDA
 *   PENDIENTE_PAGO / ACTIVA --(admin)--> CANCELADA
 */
@Service
@Transactional(readOnly = true)
public class MembresiaService {

    private static final Logger log = LoggerFactory.getLogger(MembresiaService.class);

    public static final int POR_PAGINA = 20;
    /** RF-04.7: dias de anticipacion para avisar que una membresia vence. */
    public static final int DIAS_AVISO = 7;

    private final MembresiaRepository membresiaRepository;
    private final ClienteService clienteService;
    private final PlanService planService;

    public MembresiaService(MembresiaRepository membresiaRepository,
                            ClienteService clienteService,
                            PlanService planService) {
        this.membresiaRepository = membresiaRepository;
        this.clienteService = clienteService;
        this.planService = planService;
    }

    public Page<Membresia> listar(EstadoMembresia estado, int pagina) {
        PageRequest page = PageRequest.of(Math.max(pagina, 0), POR_PAGINA);
        return estado == null
                ? membresiaRepository.findAllByOrderByIdDesc(page)
                : membresiaRepository.findByEstadoOrderByIdDesc(estado, page);
    }

    public Membresia buscarPorId(Long id) {
        return membresiaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe la membresia " + id));
    }

    /** RF-04.8: historial del cliente (RN-03: puede tener varias a lo largo del tiempo). */
    public List<Membresia> deCliente(Long clienteId) {
        return membresiaRepository.findByClienteIdOrderByFechaInicioDesc(clienteId);
    }

    /** Membresia que habilita el ingreso hoy (RN-07). */
    public Optional<Membresia> vigenteDe(Long clienteId) {
        return deCliente(clienteId).stream().filter(Membresia::estaVigente).findFirst();
    }

    public long contar(EstadoMembresia estado) {
        return membresiaRepository.countByEstado(estado);
    }

    /** RF-04.7 y RF-12.4. */
    public List<Membresia> proximasAVencer() {
        LocalDate hoy = LocalDate.now();
        return membresiaRepository.findByEstadoAndFechaVencimientoBetweenOrderByFechaVencimientoAsc(
                EstadoMembresia.ACTIVA, hoy, hoy.plusDays(DIAS_AVISO));
    }

    public List<Membresia> vencidasEntre(LocalDate desde, LocalDate hasta) {
        return membresiaRepository.findByEstadoAndFechaVencimientoBetweenOrderByFechaVencimientoDesc(
                EstadoMembresia.VENCIDA, desde, hasta);
    }

    /**
     * RF-04.4 y RF-04.5: asigna un plan. Si el cliente ya tiene una membresia activa o pendiente,
     * la nueva empieza al dia siguiente de su vencimiento (renovacion sin solaparse).
     */
    @Transactional
    public Membresia contratar(MembresiaForm form) {
        Cliente cliente = clienteService.buscarPorId(form.getClienteId());
        if (!cliente.isActivo()) {
            throw new IllegalStateException("El cliente esta inactivo. Reactivalo antes de inscribirlo.");
        }
        Plan plan = planService.buscarPorId(form.getPlanId());
        if (!plan.isActivo()) {
            throw new IllegalStateException("El plan " + plan.getNombre() + " no esta disponible.");
        }

        LocalDate hoy = LocalDate.now();
        LocalDate ultimo = membresiaRepository.ultimoVencimiento(cliente.getId(),
                List.of(EstadoMembresia.ACTIVA, EstadoMembresia.PENDIENTE_PAGO));
        LocalDate minimo = (ultimo != null && !ultimo.isBefore(hoy)) ? ultimo.plusDays(1) : hoy;

        LocalDate inicio = form.getFechaInicio() != null ? form.getFechaInicio() : minimo;
        if (inicio.isBefore(minimo)) {
            throw new IllegalArgumentException("La membresia no puede empezar antes del "
                    + minimo + " (se cruzaria con la membresia actual o seria una fecha pasada).");
        }

        Membresia m = new Membresia();
        m.setCliente(cliente);
        m.setPlan(plan);
        m.setFechaInicio(inicio);
        m.setFechaVencimiento(inicio.plusDays(plan.getDuracionDias() - 1L));
        m.setPrecio(plan.getPrecio());
        m.setEstado(EstadoMembresia.PENDIENTE_PAGO); // RN-05: se activa al validar el pago
        return membresiaRepository.save(m);
    }

    @Transactional
    public void cancelar(Long id) {
        Membresia m = buscarPorId(id);
        if (m.getEstado() == EstadoMembresia.CANCELADA || m.getEstado() == EstadoMembresia.VENCIDA) {
            throw new IllegalStateException("Esta membresia ya esta " + m.getEstado().name().toLowerCase() + ".");
        }
        m.setEstado(EstadoMembresia.CANCELADA);
        membresiaRepository.save(m);
    }

    /** RN-05 / RF-04.6: tras cada pago, activa la membresia si ya no tiene saldo (o la regresa si se anulo un pago). */
    @Transactional
    public void evaluarActivacion(Membresia m) {
        boolean pagada = m.getSaldo().signum() == 0;
        if (m.getEstado() == EstadoMembresia.PENDIENTE_PAGO && pagada) {
            m.setEstado(m.getFechaVencimiento().isBefore(LocalDate.now()) ? EstadoMembresia.VENCIDA : EstadoMembresia.ACTIVA);
        } else if (m.getEstado() == EstadoMembresia.ACTIVA && !pagada) {
            m.setEstado(EstadoMembresia.PENDIENTE_PAGO);
        }
        membresiaRepository.save(m);
    }

    /** RF-04.6: cada dia a las 00:05 marca como vencidas las membresias cuyo periodo termino. */
    @Scheduled(cron = "0 5 0 * * *")
    @Transactional
    public void actualizarVencidas() {
        LocalDate hoy = LocalDate.now();
        int total = 0;
        for (EstadoMembresia estado : List.of(EstadoMembresia.ACTIVA, EstadoMembresia.PENDIENTE_PAGO)) {
            for (Membresia m : membresiaRepository.findByEstadoAndFechaVencimientoBefore(estado, hoy)) {
                m.setEstado(EstadoMembresia.VENCIDA);
                membresiaRepository.save(m);
                total++;
            }
        }
        if (total > 0) {
            log.info("Membresias marcadas como vencidas: {}", total);
        }
    }
}
