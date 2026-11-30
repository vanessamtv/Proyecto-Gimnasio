package pe.edu.utp.gimnasio.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.dto.PersonalForm;
import pe.edu.utp.gimnasio.model.Entrenador;
import pe.edu.utp.gimnasio.model.Rol;
import pe.edu.utp.gimnasio.repository.EntrenadorRepository;

import java.util.List;

/** RF-03: gestion de entrenadores. */
@Service
@Transactional(readOnly = true)
public class EntrenadorService {

    private final EntrenadorRepository repository;
    private final UsuarioService usuarioService;

    public EntrenadorService(EntrenadorRepository repository, UsuarioService usuarioService) {
        this.repository = repository;
        this.usuarioService = usuarioService;
    }

    public List<Entrenador> listar() {
        return repository.findAllByOrderByActivoDescApellidosAsc();
    }

    public List<Entrenador> activos() {
        return repository.findByActivoTrueOrderByApellidosAsc();
    }

    public Entrenador buscarPorId(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe el registro " + id));
    }

    /** Registra el perfil y crea su cuenta con el rol ENTRENADOR. */
    @Transactional
    public Entrenador registrar(PersonalForm form) {
        if (repository.existsByDni(form.getDni())) {
            throw new IllegalArgumentException("Ya existe un registro con el DNI " + form.getDni());
        }
        if (form.getPassword() == null || form.getPassword().isBlank()) {
            throw new IllegalArgumentException("Define una contrasena inicial para la cuenta.");
        }
        Entrenador p = new Entrenador();
        copiar(form, p);
        p.setUsuario(usuarioService.crearCuenta(form.getCorreo(), form.getPassword(), Rol.ENTRENADOR));
        return repository.save(p);
    }

    @Transactional
    public Entrenador actualizar(Long id, PersonalForm form) {
        Entrenador p = buscarPorId(id);
        if (!p.getDni().equals(form.getDni()) && repository.existsByDni(form.getDni())) {
            throw new IllegalArgumentException("Ya existe un registro con el DNI " + form.getDni());
        }
        copiar(form, p);
        usuarioService.cambiarCorreo(p.getUsuario(), form.getCorreo());
        return repository.save(p);
    }

    /** Desactiva perfil y cuenta sin borrar su historial (RN-16). */
    @Transactional
    public void cambiarEstado(Long id, boolean activo) {
        Entrenador p = buscarPorId(id);
        p.setActivo(activo);
        p.getUsuario().setActivo(activo);
        repository.save(p);
    }

    public PersonalForm aFormulario(Entrenador p) {
        PersonalForm f = new PersonalForm();
        f.setId(p.getId());
        f.setDni(p.getDni());
        f.setNombres(p.getNombres());
        f.setApellidos(p.getApellidos());
        f.setTelefono(p.getTelefono());
        f.setEspecialidad(p.getEspecialidad());
        f.setCorreo(p.getCorreo());
        return f;
    }

    private void copiar(PersonalForm f, Entrenador p) {
        p.setDni(f.getDni());
        p.setNombres(f.getNombres().trim());
        p.setApellidos(f.getApellidos().trim());
        p.setTelefono(ClienteService.vacioANulo(f.getTelefono()));
        p.setEspecialidad(ClienteService.vacioANulo(f.getEspecialidad()));
    }
}
