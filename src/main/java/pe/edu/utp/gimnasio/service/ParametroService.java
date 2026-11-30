package pe.edu.utp.gimnasio.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.model.ParametroSistema;
import pe.edu.utp.gimnasio.repository.ParametroSistemaRepository;

/** Parametros del sistema. El administrador habilita o deshabilita el servicio de nutricion. */
@Service
@Transactional(readOnly = true)
public class ParametroService {

    private final ParametroSistemaRepository repository;

    public ParametroService(ParametroSistemaRepository repository) {
        this.repository = repository;
    }

    public boolean nutricionHabilitada() {
        return repository.findById(ParametroSistema.NUTRICION_HABILITADA)
                .map(p -> Boolean.parseBoolean(p.getValor()))
                .orElse(true);
    }

    @Transactional
    public void cambiarNutricion(boolean habilitada) {
        repository.save(new ParametroSistema(ParametroSistema.NUTRICION_HABILITADA, String.valueOf(habilitada)));
    }

    /** Lanza un error claro si el modulo opcional esta apagado. */
    public void exigirNutricion() {
        if (!nutricionHabilitada()) {
            throw new IllegalStateException("El servicio de nutricion esta deshabilitado por el administrador.");
        }
    }
}
