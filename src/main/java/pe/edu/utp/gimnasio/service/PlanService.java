package pe.edu.utp.gimnasio.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.model.Plan;
import pe.edu.utp.gimnasio.repository.PlanRepository;

import java.util.List;

/** RF-04.1 a RF-04.3: planes de membresia por duracion. */
@Service
@Transactional(readOnly = true)
public class PlanService {

    private final PlanRepository planRepository;

    public PlanService(PlanRepository planRepository) {
        this.planRepository = planRepository;
    }

    public List<Plan> listar() {
        return planRepository.findAllByOrderByDuracionDiasAsc();
    }

    public List<Plan> activos() {
        return planRepository.findByActivoTrueOrderByDuracionDiasAsc();
    }

    public Plan buscarPorId(Long id) {
        return planRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe el plan " + id));
    }

    /** Crea o actualiza. Cambiar el precio no afecta membresias ya contratadas (guardan su precio). */
    @Transactional
    public Plan guardar(Plan datos) {
        Plan plan;
        if (datos.getId() == null) {
            if (planRepository.existsByNombreIgnoreCase(datos.getNombre().trim())) {
                throw new IllegalArgumentException("Ya existe un plan llamado " + datos.getNombre());
            }
            plan = new Plan();
        } else {
            plan = buscarPorId(datos.getId());
            if (!plan.getNombre().equalsIgnoreCase(datos.getNombre().trim())
                    && planRepository.existsByNombreIgnoreCase(datos.getNombre().trim())) {
                throw new IllegalArgumentException("Ya existe un plan llamado " + datos.getNombre());
            }
        }
        plan.setNombre(datos.getNombre().trim());
        plan.setDescripcion(ClienteService.vacioANulo(datos.getDescripcion()));
        plan.setDuracionDias(datos.getDuracionDias());
        plan.setPrecio(datos.getPrecio());
        return planRepository.save(plan);
    }

    @Transactional
    public void cambiarEstado(Long id, boolean activo) {
        Plan plan = buscarPorId(id);
        plan.setActivo(activo);
        planRepository.save(plan);
    }
}
