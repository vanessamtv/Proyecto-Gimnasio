package pe.edu.utp.gimnasio.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.dto.DetallePlanForm;
import pe.edu.utp.gimnasio.dto.EvaluacionForm;
import pe.edu.utp.gimnasio.dto.PlanNutricionalForm;
import pe.edu.utp.gimnasio.model.*;
import pe.edu.utp.gimnasio.repository.EvaluacionNutricionalRepository;
import pe.edu.utp.gimnasio.repository.PlanNutricionalRepository;

import java.util.List;

/**
 * RF-11: modulo opcional de nutricion.
 * RN-15: los datos nutricionales solo los ven el propio cliente y su nutricionista asignado.
 */
@Service
@Transactional(readOnly = true)
public class NutricionService {

    private final EvaluacionNutricionalRepository evaluacionRepository;
    private final PlanNutricionalRepository planRepository;
    private final AsignacionService asignacionService;
    private final ClienteService clienteService;
    private final ParametroService parametroService;

    public NutricionService(EvaluacionNutricionalRepository evaluacionRepository,
                            PlanNutricionalRepository planRepository,
                            AsignacionService asignacionService,
                            ClienteService clienteService,
                            ParametroService parametroService) {
        this.evaluacionRepository = evaluacionRepository;
        this.planRepository = planRepository;
        this.asignacionService = asignacionService;
        this.clienteService = clienteService;
        this.parametroService = parametroService;
    }

    /** RN-15: el nutricionista solo accede a sus pacientes vigentes. */
    public Cliente pacienteAutorizado(Long clienteId, Nutricionista nutricionista) {
        parametroService.exigirNutricion();
        if (!asignacionService.nutricionistaAtiende(nutricionista.getId(), clienteId)) {
            throw new IllegalStateException("Este cliente no esta asignado a ti.");
        }
        return clienteService.buscarPorId(clienteId);
    }

    // ---------------- Evaluaciones (RF-11.3, RF-11.7) ----------------

    public List<EvaluacionNutricional> evaluaciones(Long clienteId) {
        return evaluacionRepository.findByClienteIdOrderByFechaEvaluacionDescIdDesc(clienteId);
    }

    public List<EvaluacionNutricional> evaluacionesDe(Long nutricionistaId) {
        return evaluacionRepository.findByNutricionistaIdOrderByFechaEvaluacionDescIdDesc(nutricionistaId);
    }

    public long contarEvaluaciones(Long nutricionistaId) {
        return evaluacionRepository.countByNutricionistaId(nutricionistaId);
    }

    public long contarPlanesActivos(Long nutricionistaId) {
        return planRepository.countByNutricionistaIdAndEstado(nutricionistaId, PlanNutricional.EstadoPlanNutricional.ACTIVO);
    }

    /** Seguimiento pendiente: pacientes sin evaluacion en los ultimos 30 dias (o que nunca fueron evaluados). */
    public List<AsignacionNutricionista> seguimientosPendientes(Long nutricionistaId) {
        java.time.LocalDate limite = java.time.LocalDate.now().minusDays(30);
        return asignacionService.pacientesDe(nutricionistaId).stream()
                .filter(a -> evaluaciones(a.getCliente().getId()).stream()
                        .noneMatch(e -> !e.getFechaEvaluacion().isBefore(limite)))
                .toList();
    }

    @Transactional
    public EvaluacionNutricional registrarEvaluacion(Long clienteId, Nutricionista n, EvaluacionForm form) {
        Cliente cliente = pacienteAutorizado(clienteId, n);
        EvaluacionNutricional e = new EvaluacionNutricional();
        e.setCliente(cliente);
        e.setNutricionista(n);
        e.setFechaEvaluacion(form.getFechaEvaluacion());
        e.setPeso(form.getPeso());
        e.setEstatura(form.getEstatura());
        e.setPorcentajeGrasa(form.getPorcentajeGrasa());
        e.setCinturaCm(form.getCinturaCm());
        e.setCaderaCm(form.getCaderaCm());
        e.setObservaciones(ClienteService.vacioANulo(form.getObservaciones()));
        return evaluacionRepository.save(e);
    }

    // ---------------- Planes alimenticios (RF-11.4 a RF-11.6) ----------------

    public List<PlanNutricional> planes(Long clienteId) {
        return planRepository.findByClienteIdOrderByFechaInicioDescIdDesc(clienteId);
    }

    public List<PlanNutricional> planesActivos(Long clienteId) {
        return planRepository.findByClienteIdAndEstadoOrderByFechaInicioDesc(
                clienteId, PlanNutricional.EstadoPlanNutricional.ACTIVO);
    }

    public PlanNutricional plan(Long planId, Nutricionista n) {
        PlanNutricional p = planRepository.findById(planId)
                .orElseThrow(() -> new IllegalArgumentException("No existe el plan " + planId));
        pacienteAutorizado(p.getCliente().getId(), n);
        return p;
    }

    @Transactional
    public PlanNutricional guardarPlan(Long clienteId, Nutricionista n, PlanNutricionalForm form) {
        Cliente cliente = pacienteAutorizado(clienteId, n);
        if (form.getFechaFin() != null && form.getFechaFin().isBefore(form.getFechaInicio())) {
            throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la de inicio.");
        }
        PlanNutricional p;
        if (form.getId() == null) {
            p = new PlanNutricional();
            p.setCliente(cliente);
            p.setNutricionista(n);
        } else {
            p = plan(form.getId(), n);
        }
        p.setNombre(form.getNombre().trim());
        p.setObjetivo(ClienteService.vacioANulo(form.getObjetivo()));
        p.setFechaInicio(form.getFechaInicio());
        p.setFechaFin(form.getFechaFin());
        return planRepository.save(p);
    }

    public PlanNutricionalForm aFormulario(PlanNutricional p) {
        PlanNutricionalForm f = new PlanNutricionalForm();
        f.setId(p.getId());
        f.setNombre(p.getNombre());
        f.setObjetivo(p.getObjetivo());
        f.setFechaInicio(p.getFechaInicio());
        f.setFechaFin(p.getFechaFin());
        return f;
    }

    @Transactional
    public void agregarComida(Long planId, Nutricionista n, DetallePlanForm form) {
        PlanNutricional p = plan(planId, n);
        DetallePlanNutricional d = new DetallePlanNutricional();
        d.setPlanNutricional(p);
        d.setTipoComida(form.getTipoComida());
        d.setHorario(form.getHorario());
        d.setDescripcion(form.getDescripcion().trim());
        d.setObservaciones(ClienteService.vacioANulo(form.getObservaciones()));
        p.getDetalles().add(d);
        planRepository.save(p);
    }

    @Transactional
    public void quitarComida(Long planId, Long detalleId, Nutricionista n) {
        PlanNutricional p = plan(planId, n);
        p.getDetalles().removeIf(d -> d.getId().equals(detalleId));
        planRepository.save(p);
    }

    @Transactional
    public void cambiarEstadoPlan(Long planId, Nutricionista n, boolean activo) {
        PlanNutricional p = plan(planId, n);
        p.setEstado(activo ? PlanNutricional.EstadoPlanNutricional.ACTIVO
                : PlanNutricional.EstadoPlanNutricional.FINALIZADO);
        planRepository.save(p);
    }
}
