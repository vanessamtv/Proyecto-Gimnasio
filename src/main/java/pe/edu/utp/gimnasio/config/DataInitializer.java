package pe.edu.utp.gimnasio.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;
import pe.edu.utp.gimnasio.dto.PersonalForm;
import pe.edu.utp.gimnasio.model.*;
import pe.edu.utp.gimnasio.repository.*;
import pe.edu.utp.gimnasio.service.EntrenadorService;
import pe.edu.utp.gimnasio.service.MembresiaService;
import pe.edu.utp.gimnasio.service.NutricionistaService;
import pe.edu.utp.gimnasio.service.UsuarioService;

import java.math.BigDecimal;

/**
 * Datos iniciales (solo se crean si no existen):
 *  - Los 4 roles, los 4 planes por duracion, ejercicios y categorias.
 *  - Cuentas de prueba: admin, entrenador y nutricionista.
 *  - Productos de ejemplo.
 * Las claves vienen de app.seed.* (variables ADMIN_PASSWORD, ENTRENADOR_PASSWORD, NUTRICIONISTA_PASSWORD).
 */
@Configuration
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    @org.springframework.core.annotation.Order(1) // primero los datos base; luego DemoDataInitializer
    CommandLineRunner datosIniciales(RolRepository roles,
                                     UsuarioRepository usuarios,
                                     PlanRepository planes,
                                     EjercicioRepository ejercicios,
                                     CategoriaRepository categorias,
                                     ProductoRepository productos,
                                     UsuarioService usuarioService,
                                     EntrenadorService entrenadorService,
                                     NutricionistaService nutricionistaService,
                                     MembresiaService membresiaService,
                                     TransactionTemplate tx,
                                     DemoDataInitializer demo,
                                     @Value("${app.seed.admin-password}") String adminPassword,
                                     @Value("${app.seed.entrenador-password}") String entrenadorPassword,
                                     @Value("${app.seed.nutricionista-password}") String nutricionistaPassword) {
        return args -> {
            tx.executeWithoutResult(status -> {
                rol(roles, Rol.ADMIN, "Gestiona y supervisa todas las operaciones del box.");
                rol(roles, Rol.ENTRENADOR, "Dirige clases, crea WOD y sigue el progreso de sus clientes.");
                rol(roles, Rol.CLIENTE, "Socio del box: reserva clases, registra resultados y compra en la tienda.");
                rol(roles, Rol.NUTRICIONISTA, "Evalua a sus pacientes y elabora planes alimenticios (opcional).");

                plan(planes, "Mensual", 30, "149.00", "Acceso libre a clases durante 30 dias.");
                plan(planes, "Trimestral", 90, "399.00", "Tres meses de entrenamiento con ahorro.");
                plan(planes, "Semestral", 180, "749.00", "Seis meses para consolidar resultados.");
                plan(planes, "Anual", 365, "1399.00", "Un ano completo al mejor precio por dia.");

                String[][] mov = {
                        {"Air squat", "Piernas"}, {"Burpee", "Cuerpo completo"}, {"Pull-up", "Espalda"},
                        {"Push-up", "Pecho"}, {"Deadlift", "Cadena posterior"}, {"Back squat", "Piernas"},
                        {"Thruster", "Cuerpo completo"}, {"Kettlebell swing", "Cadena posterior"},
                        {"Box jump", "Piernas"}, {"Wall ball", "Cuerpo completo"}, {"Double under", "Cardio"},
                        {"Row (remo)", "Cardio"}, {"Toes to bar", "Core"}, {"Clean", "Cuerpo completo"},
                        {"Snatch", "Cuerpo completo"}, {"Handstand push-up", "Hombros"}};
                for (String[] m : mov) {
                    if (!ejercicios.existsByNombreIgnoreCase(m[0])) {
                        ejercicios.save(new Ejercicio(m[0], null, m[1]));
                    }
                }

                if (categorias.count() == 0) {
                    Categoria bebidas = categorias.save(new Categoria("Bebidas", "Hidratacion y bebidas deportivas"));
                    Categoria suplementos = categorias.save(new Categoria("Suplementos", "Proteinas y suplementos"));
                    Categoria accesorios = categorias.save(new Categoria("Accesorios", "Equipamiento personal"));
                    Categoria ropa = categorias.save(new Categoria("Ropa", "Indumentaria del box"));
                    if (productos.count() == 0) {
                        producto(productos, bebidas, "Agua mineral 625 ml", "Agua sin gas para hidratarte.", "2.50", 100);
                        producto(productos, bebidas, "Bebida isotonica 500 ml", "Repone electrolitos.", "5.00", 60);
                        producto(productos, suplementos, "Proteina whey 1 kg", "Recuperacion muscular.", "139.90", 15);
                        producto(productos, accesorios, "Shaker 700 ml", "Vaso mezclador antiderrame.", "19.90", 30);
                        producto(productos, accesorios, "Straps de levantamiento", "Mejor agarre en levantamientos.", "29.90", 20);
                        producto(productos, ropa, "Polo Imperium Cross", "Polo deportivo del box.", "49.90", 4);
                    }
                }

                if (!usuarios.existsByCorreoIgnoreCase("admin@imperiumcross.pe")) {
                    usuarioService.crearCuenta("admin@imperiumcross.pe", adminPassword, Rol.ADMIN);
                    log.info(">>> Cuenta ADMIN creada: admin@imperiumcross.pe");
                }
                if (!usuarios.existsByCorreoIgnoreCase("entrenador@imperiumcross.pe")) {
                    entrenadorService.registrar(personal("70000001", "Carlos", "Ramirez Soto", "Halterofilia",
                            "entrenador@imperiumcross.pe", entrenadorPassword));
                    log.info(">>> Cuenta ENTRENADOR creada: entrenador@imperiumcross.pe");
                }
                if (!usuarios.existsByCorreoIgnoreCase("nutricionista@imperiumcross.pe")) {
                    nutricionistaService.registrar(personal("70000002", "Lucia", "Torres Vega", "Nutricion deportiva",
                            "nutricionista@imperiumcross.pe", nutricionistaPassword));
                    log.info(">>> Cuenta NUTRICIONISTA creada: nutricionista@imperiumcross.pe");
                }
            });
            // Al arrancar tambien se ponen al dia los estados de las membresias (RF-04.6)
            membresiaService.actualizarVencidas();
            // Datos de demostracion relacionados (una sola vez; app.demo.datos=false para omitirlos)
            demo.cargarSiCorresponde();
        };
    }

    private static void rol(RolRepository repo, String nombre, String descripcion) {
        if (repo.findByNombre(nombre).isEmpty()) {
            repo.save(new Rol(nombre, descripcion));
        }
    }

    private static void plan(PlanRepository repo, String nombre, int dias, String precio, String descripcion) {
        if (!repo.existsByNombreIgnoreCase(nombre)) {
            Plan p = new Plan();
            p.setNombre(nombre);
            p.setDuracionDias(dias);
            p.setPrecio(new BigDecimal(precio));
            p.setDescripcion(descripcion);
            repo.save(p);
        }
    }

    private static void producto(ProductoRepository repo, Categoria cat, String nombre, String desc, String precio, int stock) {
        Producto p = new Producto();
        p.setCategoria(cat);
        p.setNombre(nombre);
        p.setDescripcion(desc);
        p.setPrecio(new BigDecimal(precio));
        p.setStock(stock);
        repo.save(p);
    }

    private static PersonalForm personal(String dni, String nombres, String apellidos, String especialidad,
                                         String correo, String password) {
        PersonalForm f = new PersonalForm();
        f.setDni(dni);
        f.setNombres(nombres);
        f.setApellidos(apellidos);
        f.setEspecialidad(especialidad);
        f.setCorreo(correo);
        f.setPassword(password);
        return f;
    }
}
