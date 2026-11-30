package pe.edu.utp.gimnasio.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.dto.ClienteForm;
import pe.edu.utp.gimnasio.dto.PerfilForm;
import pe.edu.utp.gimnasio.dto.RegistroDTO;
import pe.edu.utp.gimnasio.model.Cliente;
import pe.edu.utp.gimnasio.model.Rol;
import pe.edu.utp.gimnasio.model.Usuario;
import pe.edu.utp.gimnasio.repository.ClienteRepository;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

/** RF-02: gestion de clientes. Nunca se eliminan: se desactivan conservando su historial (RN-16). */
@Service
@Transactional(readOnly = true)
public class ClienteService {

    public static final int EDAD_MINIMA = 16;
    public static final int POR_PAGINA = 25; // 100 clientes = 4 paginas de 25

    private final ClienteRepository clienteRepository;
    private final UsuarioService usuarioService;

    public ClienteService(ClienteRepository clienteRepository, UsuarioService usuarioService) {
        this.clienteRepository = clienteRepository;
        this.usuarioService = usuarioService;
    }

    /** RF-02.3 y RF-02.4: listado con busqueda por DNI, nombre o correo. */
    public Page<Cliente> buscar(String q, boolean soloActivos, int pagina) {
        String filtro = (q == null || q.isBlank()) ? "" : q.trim();
        return clienteRepository.buscar(filtro, soloActivos, PageRequest.of(Math.max(pagina, 0), POR_PAGINA));
    }

    public List<Cliente> activos() {
        return clienteRepository.findByActivoTrueOrderByApellidosAscNombresAsc();
    }

    public Cliente buscarPorId(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe el cliente " + id));
    }

    public long contarActivos() {
        return clienteRepository.countByActivoTrue();
    }

    /** RF-02.1: el administrador registra al cliente y su cuenta (RN-02). */
    @Transactional
    public Cliente registrar(ClienteForm form) {
        validarDniNuevo(form.getDni());
        validarEdad(form.getFechaNacimiento());
        if (form.getPassword() == null || form.getPassword().isBlank()) {
            throw new IllegalArgumentException("Define una contrasena inicial para la cuenta del cliente.");
        }
        Usuario cuenta = usuarioService.crearCuenta(form.getCorreo(), form.getPassword(), Rol.CLIENTE);

        Cliente c = new Cliente();
        copiar(form, c);
        c.setUsuario(cuenta);
        return clienteRepository.save(c);
    }

    /** Registro publico desde /registro. */
    @Transactional
    public Cliente registrarPublico(RegistroDTO dto) {
        if (clienteRepository.existsByDni(dto.getDni())) {
            throw new IllegalArgumentException(
                    "Este DNI ya esta registrado en el box. Si eres socio, pide tu acceso en recepcion.");
        }
        validarEdad(dto.getFechaNacimiento());
        Usuario cuenta = usuarioService.crearCuenta(dto.getCorreo(), dto.getPassword(), Rol.CLIENTE);

        Cliente c = new Cliente();
        c.setDni(dto.getDni());
        c.setNombres(dto.getNombres().trim());
        c.setApellidos(dto.getApellidos().trim());
        c.setTelefono(vacioANulo(dto.getTelefono()));
        c.setFechaNacimiento(dto.getFechaNacimiento());
        c.setDireccion(vacioANulo(dto.getDireccion()));
        c.setUsuario(cuenta);
        return clienteRepository.save(c);
    }

    /** RF-02.2: modificar datos personales. */
    @Transactional
    public Cliente actualizar(Long id, ClienteForm form) {
        Cliente c = buscarPorId(id);
        if (!c.getDni().equals(form.getDni()) && clienteRepository.existsByDni(form.getDni())) {
            throw new IllegalArgumentException("Ya existe un cliente con el DNI " + form.getDni());
        }
        validarEdad(form.getFechaNacimiento());
        copiar(form, c);
        if (c.getUsuario() != null) {
            usuarioService.cambiarCorreo(c.getUsuario(), form.getCorreo());
        } else if (form.getPassword() != null && !form.getPassword().isBlank()) {
            c.setUsuario(usuarioService.crearCuenta(form.getCorreo(), form.getPassword(), Rol.CLIENTE));
        }
        return clienteRepository.save(c);
    }

    /** El cliente actualiza solo los datos permitidos (telefono y direccion). */
    @Transactional
    public Cliente actualizarPerfil(Cliente cliente, PerfilForm form) {
        cliente.setTelefono(vacioANulo(form.getTelefono()));
        cliente.setDireccion(vacioANulo(form.getDireccion()));
        return clienteRepository.save(cliente);
    }

    /** RF-02.8: desactivar sin borrar historial; tambien se bloquea su cuenta. */
    @Transactional
    public void cambiarEstado(Long id, boolean activo) {
        Cliente c = buscarPorId(id);
        c.setActivo(activo);
        if (c.getUsuario() != null) {
            c.getUsuario().setActivo(activo);
        }
        clienteRepository.save(c);
    }

    public ClienteForm aFormulario(Cliente c) {
        ClienteForm f = new ClienteForm();
        f.setId(c.getId());
        f.setDni(c.getDni());
        f.setNombres(c.getNombres());
        f.setApellidos(c.getApellidos());
        f.setTelefono(c.getTelefono());
        f.setFechaNacimiento(c.getFechaNacimiento());
        f.setDireccion(c.getDireccion());
        f.setCorreo(c.getCorreo());
        return f;
    }

    private void copiar(ClienteForm f, Cliente c) {
        c.setDni(f.getDni());
        c.setNombres(f.getNombres().trim());
        c.setApellidos(f.getApellidos().trim());
        c.setTelefono(vacioANulo(f.getTelefono()));
        c.setFechaNacimiento(f.getFechaNacimiento());
        c.setDireccion(vacioANulo(f.getDireccion()));
    }

    private void validarDniNuevo(String dni) {
        if (clienteRepository.existsByDni(dni)) {
            throw new IllegalArgumentException("Ya existe un cliente con el DNI " + dni);
        }
    }

    private void validarEdad(LocalDate nacimiento) {
        if (nacimiento != null && Period.between(nacimiento, LocalDate.now()).getYears() < EDAD_MINIMA) {
            throw new IllegalArgumentException("La edad minima para inscribirse es " + EDAD_MINIMA + " anos.");
        }
    }

    static String vacioANulo(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
