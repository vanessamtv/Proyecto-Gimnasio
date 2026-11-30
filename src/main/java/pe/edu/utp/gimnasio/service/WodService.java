package pe.edu.utp.gimnasio.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.dto.DetalleWodForm;
import pe.edu.utp.gimnasio.dto.ResultadoForm;
import pe.edu.utp.gimnasio.dto.WodForm;
import pe.edu.utp.gimnasio.model.*;
import pe.edu.utp.gimnasio.repository.EjercicioRepository;
import pe.edu.utp.gimnasio.repository.ResultadoWodRepository;
import pe.edu.utp.gimnasio.repository.WodRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** RF-08: entrenamientos WOD, ejercicios y resultados. */
@Service
@Transactional(readOnly = true)
public class WodService {

    private final WodRepository wodRepository;
    private final EjercicioRepository ejercicioRepository;
    private final ResultadoWodRepository resultadoRepository;
    private final ClaseService claseService;

    public WodService(WodRepository wodRepository,
                      EjercicioRepository ejercicioRepository,
                      ResultadoWodRepository resultadoRepository,
                      ClaseService claseService) {
        this.wodRepository = wodRepository;
        this.ejercicioRepository = ejercicioRepository;
        this.resultadoRepository = resultadoRepository;
        this.claseService = claseService;
    }

    // ---------------- Consultas ----------------

    public Wod buscarPorId(Long id) {
        return wodRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe el WOD " + id));
    }

    public List<Wod> deEntrenador(Long entrenadorId) {
        return wodRepository.findByEntrenadorIdOrderByFechaDescIdDesc(entrenadorId);
    }

    /** RF-08.5: lo que ven los clientes. */
    public List<Wod> publicados() {
        return wodRepository.findByEstadoOrderByFechaDescIdDesc(Wod.EstadoWod.PUBLICADO);
    }

    public List<Wod> deHoy() {
        return wodRepository.findByEstadoAndFecha(Wod.EstadoWod.PUBLICADO, LocalDate.now());
    }

    /** Supervision del administrador. */
    public List<Wod> todos() {
        return wodRepository.findAllByOrderByFechaDescIdDesc();
    }

    public List<Ejercicio> ejercicios() {
        return ejercicioRepository.findAllByOrderByNombreAsc();
    }

    /** RF-08.7: ranking del WOD. */
    public List<ResultadoWod> resultados(Long wodId) {
        return resultadoRepository.findByWodIdOrderByPuntuacionDescFechaRegistroAsc(wodId);
    }

    public List<ResultadoWod> resultadosRecientesDe(Long entrenadorId) {
        return resultadoRepository.findTop8ByWodEntrenadorIdOrderByFechaRegistroDesc(entrenadorId);
    }

    public List<ResultadoWod> resultadosDeCliente(Long clienteId) {
        return resultadoRepository.findByClienteIdOrderByFechaRegistroDesc(clienteId);
    }

    public ResultadoWod resultadoDe(Long wodId, Long clienteId) {
        return resultadoRepository.findByWodIdAndClienteId(wodId, clienteId).orElse(null);
    }

    // ---------------- Ejercicios (RF-08.2) ----------------

    @Transactional
    public Ejercicio crearEjercicio(String nombre, String grupoMuscular, String descripcion) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del ejercicio es obligatorio.");
        }
        if (ejercicioRepository.existsByNombreIgnoreCase(nombre.trim())) {
            throw new IllegalArgumentException("Ya existe el ejercicio " + nombre.trim());
        }
        return ejercicioRepository.save(new Ejercicio(nombre.trim(),
                ClienteService.vacioANulo(descripcion), ClienteService.vacioANulo(grupoMuscular)));
    }

    // ---------------- WOD (RF-08.1, RF-08.3, RF-08.4) ----------------

    @Transactional
    public Wod guardar(WodForm form, Entrenador entrenador) {
        Wod wod;
        if (form.getId() == null) {
            wod = new Wod();
            wod.setEntrenador(entrenador);
        } else {
            wod = buscarPorId(form.getId());
            validarDueno(wod, entrenador.getId());
        }
        Clase clase = null;
        if (form.getClaseId() != null) {
            clase = claseService.buscarPorId(form.getClaseId());
            claseService.validarDueno(clase, entrenador.getId());
        }
        wod.setClase(clase);
        wod.setNombre(form.getNombre().trim());
        wod.setDescripcion(ClienteService.vacioANulo(form.getDescripcion()));
        wod.setTipoEntrenamiento(form.getTipoEntrenamiento());
        wod.setFecha(form.getFecha());
        wod.setTiempoObjetivo(form.getTiempoObjetivo());
        return wodRepository.save(wod);
    }

    public WodForm aFormulario(Wod w) {
        WodForm f = new WodForm();
        f.setId(w.getId());
        f.setClaseId(w.getClase() != null ? w.getClase().getId() : null);
        f.setNombre(w.getNombre());
        f.setDescripcion(w.getDescripcion());
        f.setTipoEntrenamiento(w.getTipoEntrenamiento());
        f.setFecha(w.getFecha());
        f.setTiempoObjetivo(w.getTiempoObjetivo());
        return f;
    }

    @Transactional
    public void agregarDetalle(Long wodId, DetalleWodForm form, Long entrenadorId) {
        Wod wod = buscarPorId(wodId);
        validarDueno(wod, entrenadorId);
        Ejercicio ejercicio = ejercicioRepository.findById(form.getEjercicioId())
                .orElseThrow(() -> new IllegalArgumentException("No existe el ejercicio"));
        if (form.getRondas() == null && form.getRepeticiones() == null) {
            throw new IllegalArgumentException("Indica rondas o repeticiones.");
        }
        DetalleWod d = new DetalleWod();
        d.setWod(wod);
        d.setEjercicio(ejercicio);
        d.setRondas(form.getRondas());
        d.setRepeticiones(form.getRepeticiones());
        d.setPesoReferencia(form.getPesoReferencia());
        d.setObservacion(ClienteService.vacioANulo(form.getObservacion()));
        wod.getDetalles().add(d);
        wodRepository.save(wod);
    }

    @Transactional
    public void quitarDetalle(Long wodId, Long detalleId, Long entrenadorId) {
        Wod wod = buscarPorId(wodId);
        validarDueno(wod, entrenadorId);
        wod.getDetalles().removeIf(d -> d.getId().equals(detalleId));
        wodRepository.save(wod);
    }

    @Transactional
    public void cambiarPublicacion(Long wodId, boolean publicar, Long entrenadorId) {
        Wod wod = buscarPorId(wodId);
        validarDueno(wod, entrenadorId);
        if (publicar && wod.getDetalles().isEmpty()) {
            throw new IllegalStateException("Agrega al menos un ejercicio antes de publicar.");
        }
        if (!publicar && !wod.getResultados().isEmpty()) {
            throw new IllegalStateException("No se puede ocultar: ya tiene resultados registrados.");
        }
        wod.setEstado(publicar ? Wod.EstadoWod.PUBLICADO : Wod.EstadoWod.BORRADOR);
        wodRepository.save(wod);
    }

    // ---------------- Resultados (RF-08.6, RN-11) ----------------

    @Transactional
    public ResultadoWod registrarResultado(Long wodId, Cliente cliente, ResultadoForm form) {
        Wod wod = buscarPorId(wodId);
        if (!wod.isPublicado()) {
            throw new IllegalStateException("Este WOD no esta publicado.");
        }
        if (wod.getFecha().isAfter(LocalDate.now())) {
            throw new IllegalStateException("Podras registrar tu resultado el " + wod.getFecha() + ".");
        }
        boolean vacio = form.getRondasCompletadas() == null && form.getRepeticionesCompletadas() == null
                && (form.getTiempoRealizado() == null || form.getTiempoRealizado().isBlank())
                && form.getPuntuacion() == null;
        if (vacio) {
            throw new IllegalArgumentException("Completa al menos un dato: rondas, repeticiones, tiempo o puntuacion.");
        }
        ResultadoWod r = resultadoRepository.findByWodIdAndClienteId(wodId, cliente.getId()).orElseGet(ResultadoWod::new);
        r.setWod(wod);
        r.setCliente(cliente);
        r.setFechaRegistro(LocalDateTime.now());
        r.setRondasCompletadas(form.getRondasCompletadas());
        r.setRepeticionesCompletadas(form.getRepeticionesCompletadas());
        r.setTiempoRealizado(ClienteService.vacioANulo(form.getTiempoRealizado()));
        r.setPuntuacion(form.getPuntuacion());
        r.setObservacion(ClienteService.vacioANulo(form.getObservacion()));
        return resultadoRepository.save(r);
    }

    private void validarDueno(Wod wod, Long entrenadorId) {
        if (entrenadorId != null && !wod.getEntrenador().getId().equals(entrenadorId)) {
            throw new IllegalStateException("Este WOD pertenece a otro entrenador.");
        }
    }
}
