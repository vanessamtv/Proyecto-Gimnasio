package pe.edu.utp.gimnasio.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.dto.ProgresoForm;
import pe.edu.utp.gimnasio.model.Cliente;
import pe.edu.utp.gimnasio.model.Progreso;
import pe.edu.utp.gimnasio.model.Usuario;
import pe.edu.utp.gimnasio.repository.ProgresoRepository;

import java.util.List;

/** RF-09: seguimiento del progreso fisico. */
@Service
@Transactional(readOnly = true)
public class ProgresoService {

    private final ProgresoRepository progresoRepository;

    public ProgresoService(ProgresoRepository progresoRepository) {
        this.progresoRepository = progresoRepository;
    }

    /** Historial en orden cronologico (para el grafico, RF-09.4). */
    public List<Progreso> historial(Long clienteId) {
        return progresoRepository.findByClienteIdOrderByFechaEvaluacionAscIdAsc(clienteId);
    }

    /** RF-09.1 y RF-09.5. Quien registra queda guardado en id_usuario_registro. */
    @Transactional
    public Progreso registrar(Cliente cliente, Usuario registradoPor, ProgresoForm form) {
        Progreso p = new Progreso();
        p.setCliente(cliente);
        p.setUsuarioRegistro(registradoPor);
        p.setFechaEvaluacion(form.getFechaEvaluacion());
        p.setPeso(form.getPeso());
        p.setEstatura(form.getEstatura());
        p.setPorcentajeGrasa(form.getPorcentajeGrasa());
        p.setObservaciones(ClienteService.vacioANulo(form.getObservaciones()));
        return progresoRepository.save(p);
    }
}
