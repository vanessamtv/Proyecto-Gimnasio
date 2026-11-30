package pe.edu.utp.gimnasio.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.dto.ClaseForm;
import pe.edu.utp.gimnasio.model.*;
import pe.edu.utp.gimnasio.model.Clase.EstadoClase;
import pe.edu.utp.gimnasio.model.Reserva.EstadoReserva;
import pe.edu.utp.gimnasio.repository.ClaseRepository;
import pe.edu.utp.gimnasio.repository.ReservaRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** RF-07: clases y reservas. */
@Service
@Transactional(readOnly = true)
public class ClaseService {

    /** RF-07.7: una reserva se puede cancelar hasta 2 horas antes del inicio. */
    public static final int HORAS_LIMITE_CANCELACION = 2;

    private final ClaseRepository claseRepository;
    private final ReservaRepository reservaRepository;
    private final EntrenadorService entrenadorService;
    private final MembresiaService membresiaService;

    public ClaseService(ClaseRepository claseRepository,
                        ReservaRepository reservaRepository,
                        EntrenadorService entrenadorService,
                        MembresiaService membresiaService) {
        this.claseRepository = claseRepository;
        this.reservaRepository = reservaRepository;
        this.entrenadorService = entrenadorService;
        this.membresiaService = membresiaService;
    }

    // ---------------- Consultas ----------------

    public Clase buscarPorId(Long id) {
        return claseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe la clase " + id));
    }

    public List<Clase> proximas() {
        return claseRepository.findByFechaGreaterThanEqualOrderByFechaAscHoraInicioAsc(LocalDate.now());
    }

    public List<Clase> anteriores() {
        return claseRepository.findByFechaLessThanOrderByFechaDescHoraInicioDesc(LocalDate.now(), PageRequest.of(0, 30));
    }

    /** RF-07.4: clases que el cliente todavia puede reservar. */
    public List<Clase> disponibles() {
        return claseRepository.findByEstadoAndFechaGreaterThanEqualOrderByFechaAscHoraInicioAsc(
                        EstadoClase.PROGRAMADA, LocalDate.now()).stream()
                .filter(c -> !c.yaEmpezo()).toList();
    }

    /** RF-03.6: programacion del entrenador. */
    public List<Clase> proximasDeEntrenador(Long entrenadorId) {
        return claseRepository.findByEntrenadorIdAndFechaGreaterThanEqualOrderByFechaAscHoraInicioAsc(entrenadorId, LocalDate.now());
    }

    public List<Clase> anterioresDeEntrenador(Long entrenadorId) {
        return claseRepository.findByEntrenadorIdAndFechaLessThanOrderByFechaDescHoraInicioDesc(
                entrenadorId, LocalDate.now(), PageRequest.of(0, 20));
    }

    public List<Clase> todasDeEntrenador(Long entrenadorId) {
        return claseRepository.findByEntrenadorIdOrderByFechaDescHoraInicioDesc(entrenadorId);
    }

    public long contarHoy() {
        return claseRepository.countByFecha(LocalDate.now());
    }

    /** RF-07.9: participantes de la clase. */
    public List<Reserva> participantes(Long claseId) {
        return reservaRepository.findByClaseIdOrderByClienteApellidosAsc(claseId);
    }

    public List<Reserva> reservasDeCliente(Long clienteId) {
        return reservaRepository.findByClienteIdOrderByClaseFechaDescClaseHoraInicioDesc(clienteId);
    }

    public List<Reserva> proximasReservas(Long clienteId) {
        return reservaRepository.proximasDe(clienteId, LocalDate.now(), EstadoReserva.RESERVADA);
    }

    // ---------------- Programacion (administrador) ----------------

    @Transactional
    public Clase guardar(ClaseForm form) {
        if (!form.getHoraFin().isAfter(form.getHoraInicio())) {
            throw new IllegalArgumentException("La hora de fin debe ser posterior a la de inicio.");
        }
        Entrenador entrenador = entrenadorService.buscarPorId(form.getEntrenadorId());
        if (!entrenador.isActivo()) {
            throw new IllegalStateException("El entrenador esta inactivo.");
        }

        Clase clase;
        if (form.getId() == null) {
            if (LocalDateTime.of(form.getFecha(), form.getHoraInicio()).isBefore(LocalDateTime.now())) {
                throw new IllegalArgumentException("No se puede programar una clase en el pasado.");
            }
            clase = new Clase();
        } else {
            clase = buscarPorId(form.getId());
            if (clase.getEstado() != EstadoClase.PROGRAMADA) {
                throw new IllegalStateException("Solo se editan clases programadas.");
            }
            if (form.getCapacidadMaxima() < clase.getCuposOcupados()) {
                throw new IllegalArgumentException("La capacidad no puede ser menor a las "
                        + clase.getCuposOcupados() + " reservas actuales.");
            }
        }
        clase.setEntrenador(entrenador);
        clase.setNombre(form.getNombre().trim());
        clase.setDescripcion(ClienteService.vacioANulo(form.getDescripcion()));
        clase.setFecha(form.getFecha());
        clase.setHoraInicio(form.getHoraInicio());
        clase.setHoraFin(form.getHoraFin());
        clase.setCapacidadMaxima(form.getCapacidadMaxima());
        return claseRepository.save(clase);
    }

    public ClaseForm aFormulario(Clase c) {
        ClaseForm f = new ClaseForm();
        f.setId(c.getId());
        f.setEntrenadorId(c.getEntrenador().getId());
        f.setNombre(c.getNombre());
        f.setDescripcion(c.getDescripcion());
        f.setFecha(c.getFecha());
        f.setHoraInicio(c.getHoraInicio());
        f.setHoraFin(c.getHoraFin());
        f.setCapacidadMaxima(c.getCapacidadMaxima());
        return f;
    }

    /** Cancela la clase y libera todas sus reservas. */
    @Transactional
    public void cancelar(Long id) {
        Clase clase = buscarPorId(id);
        if (clase.getEstado() != EstadoClase.PROGRAMADA) {
            throw new IllegalStateException("La clase ya esta " + clase.getEstado().name().toLowerCase() + ".");
        }
        clase.setEstado(EstadoClase.CANCELADA);
        clase.getReservas().stream()
                .filter(r -> r.getEstado() == EstadoReserva.RESERVADA)
                .forEach(r -> r.setEstado(EstadoReserva.CANCELADA));
        claseRepository.save(clase);
    }

    /** Cierra la clase; quien no fue marcado queda como NO_ASISTIO. entrenadorId null = administrador. */
    @Transactional
    public void finalizar(Long id, Long entrenadorId) {
        Clase clase = buscarPorId(id);
        validarDueno(clase, entrenadorId);
        if (clase.getEstado() != EstadoClase.PROGRAMADA) {
            throw new IllegalStateException("La clase ya esta " + clase.getEstado().name().toLowerCase() + ".");
        }
        if (!clase.yaEmpezo()) {
            throw new IllegalStateException("La clase aun no empieza.");
        }
        clase.setEstado(EstadoClase.FINALIZADA);
        clase.getReservas().stream()
                .filter(r -> r.getEstado() == EstadoReserva.RESERVADA)
                .forEach(r -> r.setEstado(EstadoReserva.NO_ASISTIO));
        claseRepository.save(clase);
    }

    // ---------------- Reservas (cliente) ----------------

    /** RF-07.5 y RF-07.6 con RN-08 (cupo) y RN-09 (sin duplicados). */
    @Transactional
    public Reserva reservar(Long claseId, Cliente cliente) {
        Clase clase = claseRepository.findByIdParaReservar(claseId)
                .orElseThrow(() -> new IllegalArgumentException("No existe la clase " + claseId));

        if (clase.getEstado() != EstadoClase.PROGRAMADA || clase.yaEmpezo()) {
            throw new IllegalStateException("Esta clase ya no acepta reservas.");
        }
        boolean membresiaCubreFecha = membresiaService.deCliente(cliente.getId()).stream()
                .anyMatch(m -> m.getEstado() == Membresia.EstadoMembresia.ACTIVA
                        && !clase.getFecha().isBefore(m.getFechaInicio())
                        && !clase.getFecha().isAfter(m.getFechaVencimiento()));
        if (!membresiaCubreFecha) {
            throw new IllegalStateException("Necesitas una membresia activa que cubra el " + clase.getFecha() + ".");
        }

        Reserva reserva = reservaRepository.findByClaseIdAndClienteId(claseId, cliente.getId()).orElse(null);
        if (reserva != null && reserva.ocupaCupo()) {
            throw new IllegalStateException("Ya tienes una reserva en esta clase.");
        }
        long ocupados = reservaRepository.countByClaseIdAndEstadoNot(claseId, EstadoReserva.CANCELADA);
        if (ocupados >= clase.getCapacidadMaxima()) {
            throw new IllegalStateException("La clase esta llena.");
        }

        if (reserva == null) {
            reserva = new Reserva();
            reserva.setClase(clase);
            reserva.setCliente(cliente);
        }
        reserva.setEstado(EstadoReserva.RESERVADA);
        reserva.setFechaReserva(LocalDateTime.now());
        return reservaRepository.save(reserva);
    }

    /** RF-07.7 y RF-07.8: cancelar dentro del plazo libera el cupo. */
    @Transactional
    public void cancelarReserva(Long reservaId, Cliente cliente) {
        Reserva r = reservaRepository.findById(reservaId)
                .filter(x -> x.getCliente().getId().equals(cliente.getId()))
                .orElseThrow(() -> new IllegalArgumentException("No se encontro la reserva."));
        if (r.getEstado() != EstadoReserva.RESERVADA) {
            throw new IllegalStateException("Esta reserva no se puede cancelar.");
        }
        if (LocalDateTime.now().isAfter(r.getClase().getInicio().minusHours(HORAS_LIMITE_CANCELACION))) {
            throw new IllegalStateException("Solo puedes cancelar hasta " + HORAS_LIMITE_CANCELACION
                    + " horas antes del inicio de la clase.");
        }
        r.setEstado(EstadoReserva.CANCELADA);
        reservaRepository.save(r);
    }

    /** RF-07.10: el entrenador marca si el participante asistio. entrenadorId null = administrador. */
    @Transactional
    public void marcarAsistencia(Long reservaId, boolean asistio, Long entrenadorId) {
        Reserva r = reservaRepository.findById(reservaId)
                .orElseThrow(() -> new IllegalArgumentException("No existe la reserva " + reservaId));
        validarDueno(r.getClase(), entrenadorId);
        if (r.getEstado() == EstadoReserva.CANCELADA) {
            throw new IllegalStateException("La reserva fue cancelada.");
        }
        if (r.getClase().getEstado() == EstadoClase.CANCELADA) {
            throw new IllegalStateException("La clase fue cancelada.");
        }
        if (!r.getClase().yaEmpezo()) {
            throw new IllegalStateException("La asistencia se registra cuando la clase ya empezo.");
        }
        r.setEstado(asistio ? EstadoReserva.ASISTIO : EstadoReserva.NO_ASISTIO);
        reservaRepository.save(r);
    }

    public void validarDueno(Clase clase, Long entrenadorId) {
        if (entrenadorId != null && !clase.getEntrenador().getId().equals(entrenadorId)) {
            throw new IllegalStateException("Esta clase pertenece a otro entrenador.");
        }
    }
}
