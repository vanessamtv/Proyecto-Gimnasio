package pe.edu.utp.gimnasio.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.dto.PersonalForm;
import pe.edu.utp.gimnasio.model.Nutricionista;
import pe.edu.utp.gimnasio.model.Rol;
import pe.edu.utp.gimnasio.repository.NutricionistaRepository;

import java.util.List;

/** RF-11.1: gestion de nutricionistas (modulo opcional). */
@Service
@Transactional(readOnly = true)
public class NutricionistaService {

    private final NutricionistaRepository repository;
    private final UsuarioService usuarioService;

    public NutricionistaService(NutricionistaRepository repository, UsuarioService usuarioService) {
        this.repository = repository;
        this.usuarioService = usuarioService;
    }

    public List<Nutricionista> listar() {
        return repository.findAllByOrderByActivoDescApellidosAsc();
    }

    public List<Nutricionista> activos() {
        return repository.findByActivoTrueOrderByApellidosAsc();
    }

    public Nutricionista buscarPorId(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe el registro " + id));
    }

    /** Registra el perfil y crea su cuenta con el rol NUTRICIONISTA. */
    @Transactional
    public Nutricionista registrar(PersonalForm form) {
        if (repository.existsByDni(form.getDni())) {
            throw new IllegalArgumentException("Ya existe un registro con el DNI " + form.getDni());
        }
        if (form.getPassword() == null || form.getPassword().isBlank()) {
            throw new IllegalArgumentException("Define una contrasena inicial para la cuenta.");
        }
        Nutricionista p = new Nutricionista();
        copiar(form, p);
        p.setUsuario(usuarioService.crearCuenta(form.getCorreo(), form.getPassword(), Rol.NUTRICIONISTA));
        return repository.save(p);
    }

    @Transactional
    public Nutricionista actualizar(Long id, PersonalForm form) {
        Nutricionista p = buscarPorId(id);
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
        Nutricionista p = buscarPorId(id);
        p.setActivo(activo);
        p.getUsuario().setActivo(activo);
        repository.save(p);
    }

    public PersonalForm aFormulario(Nutricionista p) {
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

    private void copiar(PersonalForm f, Nutricionista p) {
        p.setDni(f.getDni());
        p.setNombres(f.getNombres().trim());
        p.setApellidos(f.getApellidos().trim());
        p.setTelefono(ClienteService.vacioANulo(f.getTelefono()));
        p.setEspecialidad(ClienteService.vacioANulo(f.getEspecialidad()));
    }
}
