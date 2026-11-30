package pe.edu.utp.gimnasio.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.model.Asistencia;
import pe.edu.utp.gimnasio.model.Cliente;
import pe.edu.utp.gimnasio.model.Usuario;
import pe.edu.utp.gimnasio.repository.AsistenciaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** RF-06: control de entrada y salida al box. */
@Service
@Transactional(readOnly = true)
public class AsistenciaService {

    private final AsistenciaRepository asistenciaRepository;
    private final ClienteService clienteService;
    private final MembresiaService membresiaService;

    public AsistenciaService(AsistenciaRepository asistenciaRepository,
                             ClienteService clienteService,
                             MembresiaService membresiaService) {
        this.asistenciaRepository = asistenciaRepository;
        this.clienteService = clienteService;
        this.membresiaService = membresiaService;
    }

    public List<Asistencia> enCurso() {
        LocalDate hoy = LocalDate.now();
        return asistenciaRepository.findByHoraSalidaIsNullOrderByHoraEntradaAsc().stream()
                .filter(a -> hoy.equals(a.getFecha())).toList();
    }

    public List<Asistencia> deHoy() {
        return asistenciaRepository.findByFechaOrderByHoraEntradaDesc(LocalDate.now());
    }

    /** Historial filtrable por cliente y/o fecha (filtros opcionales). */
    public List<Asistencia> historial(Long clienteId, LocalDate fecha) {
        if (clienteId != null && fecha != null) {
            return asistenciaRepository.findByClienteIdAndFechaOrderByHoraEntradaDesc(clienteId, fecha);
        }
        if (clienteId != null) return deCliente(clienteId);
        if (fecha != null) return asistenciaRepository.findByFechaOrderByHoraEntradaDesc(fecha);
        return asistenciaRepository.findTop100ByOrderByFechaDescHoraEntradaDesc();
    }

    /** RF-06.8 y RF-02.6. */
    public List<Asistencia> deCliente(Long clienteId) {
        return asistenciaRepository.findByClienteIdOrderByFechaDescHoraEntradaDesc(clienteId);
    }

    public long contarDelMes(Long clienteId) {
        LocalDate hoy = LocalDate.now();
        return asistenciaRepository.countByClienteIdAndFechaBetween(clienteId, hoy.withDayOfMonth(1), hoy);
    }

    public long contarHoy() {
        return asistenciaRepository.countByFecha(LocalDate.now());
    }

    public long contarEnCurso() {
        return asistenciaRepository.countByFechaAndHoraSalidaIsNull(LocalDate.now());
    }

    /** RF-06.1 a RF-06.3 con RN-06 (sin doble entrada) y RN-07 (membresia vigente). */
    @Transactional
    public Asistencia registrarEntrada(Long clienteId, Usuario registradoPor, String observacion) {
        Cliente cliente = clienteService.buscarPorId(clienteId);
        if (!cliente.isActivo()) {
            throw new IllegalStateException(cliente.getNombreCompleto() + " esta inactivo.");
        }
        if (membresiaService.vigenteDe(clienteId).isEmpty()) {
            throw new IllegalStateException(cliente.getNombreCompleto()
                    + " no tiene una membresia vigente (o esta pendiente de pago).");
        }

        LocalDate hoy = LocalDate.now();
        for (Asistencia abierta : asistenciaRepository.findByClienteIdAndHoraSalidaIsNull(clienteId)) {
            if (hoy.equals(abierta.getFecha())) {
                throw new IllegalStateException(cliente.getNombreCompleto()
                        + " ya tiene una entrada sin salida registrada hoy.");
            }
            // Entrada olvidada de un dia anterior: se cierra al final de ese dia para no bloquear al cliente.
            abierta.setHoraSalida(LocalTime.of(23, 59));
            abierta.setObservacion("Salida no registrada; cerrada automaticamente.");
            asistenciaRepository.save(abierta);
        }

        Asistencia a = new Asistencia();
        a.setCliente(cliente);
        a.setUsuarioRegistro(registradoPor);
        a.setObservacion(ClienteService.vacioANulo(observacion));
        return asistenciaRepository.save(a);
    }

    /** RF-06.4 y RF-06.5. La salida nunca puede ser anterior a la entrada. */
    @Transactional
    public Asistencia registrarSalida(Long clienteId) {
        LocalDate hoy = LocalDate.now();
        Asistencia a = asistenciaRepository.findByClienteIdAndHoraSalidaIsNull(clienteId).stream()
                .filter(x -> hoy.equals(x.getFecha()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("El cliente no tiene una entrada abierta hoy."));
        LocalTime ahora = LocalTime.now().withNano(0);
        if (ahora.isBefore(a.getHoraEntrada())) {
            throw new IllegalStateException("La hora de salida no puede ser anterior a la de entrada.");
        }
        a.setHoraSalida(ahora);
        return asistenciaRepository.save(a);
    }
}
