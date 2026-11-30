package pe.edu.utp.gimnasio.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.model.*;
import pe.edu.utp.gimnasio.repository.AsignacionEntrenadorRepository;
import pe.edu.utp.gimnasio.repository.AsignacionNutricionistaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Asignaciones de entrenadores (RF-02.7, RF-03.3) y nutricionistas (RF-11.2) a clientes.
 * Se conserva el historial: al cambiar, la anterior se cierra con fecha_fin.
 */
@Service
@Transactional(readOnly = true)
public class AsignacionService {

    private final AsignacionEntrenadorRepository entrenadorRepo;
    private final AsignacionNutricionistaRepository nutricionistaRepo;
    private final ClienteService clienteService;
    private final EntrenadorService entrenadorService;
    private final NutricionistaService nutricionistaService;

    public AsignacionService(AsignacionEntrenadorRepository entrenadorRepo,
                             AsignacionNutricionistaRepository nutricionistaRepo,
                             ClienteService clienteService,
                             EntrenadorService entrenadorService,
                             NutricionistaService nutricionistaService) {
        this.entrenadorRepo = entrenadorRepo;
        this.nutricionistaRepo = nutricionistaRepo;
        this.clienteService = clienteService;
        this.entrenadorService = entrenadorService;
        this.nutricionistaService = nutricionistaService;
    }

    // ---------------- Entrenadores ----------------

    public List<AsignacionEntrenador> historialEntrenadores(Long clienteId) {
        return entrenadorRepo.findByClienteIdOrderByFechaInicioDescIdDesc(clienteId);
    }

    public List<AsignacionEntrenador> clientesDeEntrenador(Long entrenadorId) {
        return entrenadorRepo.findByEntrenadorIdAndVigenteTrueOrderByClienteApellidosAsc(entrenadorId);
    }

    public boolean entrenadorAtiende(Long entrenadorId, Long clienteId) {
        return entrenadorRepo.existsByClienteIdAndEntrenadorIdAndVigenteTrue(clienteId, entrenadorId);
    }

    public Optional<AsignacionEntrenador> entrenadorPrincipal(Long clienteId) {
        return entrenadorRepo.findByClienteIdAndVigenteTrue(clienteId).stream()
                .filter(AsignacionEntrenador::isEsPrincipal).findFirst();
    }

    /** RN-10: si la nueva es principal, la principal anterior deja de serlo. */
    @Transactional
    public AsignacionEntrenador asignarEntrenador(Long clienteId, Long entrenadorId, boolean principal) {
        Cliente cliente = clienteService.buscarPorId(clienteId);
        Entrenador entrenador = entrenadorService.buscarPorId(entrenadorId);
        if (!cliente.isActivo() || !entrenador.isActivo()) {
            throw new IllegalStateException("El cliente y el entrenador deben estar activos.");
        }
        if (entrenadorRepo.existsByClienteIdAndEntrenadorIdAndVigenteTrue(clienteId, entrenadorId)) {
            throw new IllegalStateException("Ese entrenador ya atiende a este cliente.");
        }
        if (principal) {
            entrenadorRepo.findByClienteIdAndVigenteTrue(clienteId).forEach(a -> {
                if (a.isEsPrincipal()) {
                    a.setEsPrincipal(false);
                    entrenadorRepo.save(a);
                }
            });
        }
        AsignacionEntrenador a = new AsignacionEntrenador();
        a.setCliente(cliente);
        a.setEntrenador(entrenador);
        a.setEsPrincipal(principal);
        return entrenadorRepo.save(a);
    }

    @Transactional
    public void finalizarEntrenador(Long asignacionId) {
        AsignacionEntrenador a = entrenadorRepo.findById(asignacionId)
                .orElseThrow(() -> new IllegalArgumentException("No existe la asignacion " + asignacionId));
        a.setVigente(false);
        a.setEsPrincipal(false);
        a.setFechaFin(LocalDate.now());
        entrenadorRepo.save(a);
    }

    // ---------------- Nutricionistas ----------------

    public List<AsignacionNutricionista> historialNutricionistas(Long clienteId) {
        return nutricionistaRepo.findByClienteIdOrderByFechaInicioDescIdDesc(clienteId);
    }

    public List<AsignacionNutricionista> pacientesDe(Long nutricionistaId) {
        return nutricionistaRepo.findByNutricionistaIdAndVigenteTrueOrderByClienteApellidosAsc(nutricionistaId);
    }

    public boolean nutricionistaAtiende(Long nutricionistaId, Long clienteId) {
        return nutricionistaRepo.existsByClienteIdAndNutricionistaIdAndVigenteTrue(clienteId, nutricionistaId);
    }

    /** Un cliente tiene un solo nutricionista vigente; el anterior queda en el historial. */
    @Transactional
    public AsignacionNutricionista asignarNutricionista(Long clienteId, Long nutricionistaId) {
        Cliente cliente = clienteService.buscarPorId(clienteId);
        Nutricionista nutricionista = nutricionistaService.buscarPorId(nutricionistaId);
        if (!cliente.isActivo() || !nutricionista.isActivo()) {
            throw new IllegalStateException("El cliente y el nutricionista deben estar activos.");
        }
        if (nutricionistaRepo.existsByClienteIdAndNutricionistaIdAndVigenteTrue(clienteId, nutricionistaId)) {
            throw new IllegalStateException("Ese nutricionista ya atiende a este cliente.");
        }
        nutricionistaRepo.findByClienteIdAndVigenteTrue(clienteId).forEach(a -> {
            a.setVigente(false);
            a.setFechaFin(LocalDate.now());
            nutricionistaRepo.save(a);
        });
        AsignacionNutricionista a = new AsignacionNutricionista();
        a.setCliente(cliente);
        a.setNutricionista(nutricionista);
        return nutricionistaRepo.save(a);
    }

    @Transactional
    public void finalizarNutricionista(Long asignacionId) {
        AsignacionNutricionista a = nutricionistaRepo.findById(asignacionId)
                .orElseThrow(() -> new IllegalArgumentException("No existe la asignacion " + asignacionId));
        a.setVigente(false);
        a.setFechaFin(LocalDate.now());
        nutricionistaRepo.save(a);
    }
}
