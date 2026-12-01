package pe.edu.utp.gimnasio.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import pe.edu.utp.gimnasio.dto.PersonalForm;
import pe.edu.utp.gimnasio.model.*;
import pe.edu.utp.gimnasio.repository.*;
import pe.edu.utp.gimnasio.service.EntrenadorService;
import pe.edu.utp.gimnasio.service.NutricionistaService;
import pe.edu.utp.gimnasio.service.UsuarioService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

/**
 * Datos de demostracion RELACIONADOS entre si (guia, seccion 8).
 *
 * Se cargan una sola vez (marca "demo.cargado" en parametro_sistema) y las fechas se calculan
 * a partir del dia de arranque, para que siempre haya clases proximas, membresias por vencer, etc.
 * Se desactiva con app.demo.datos=false. Si algo falla, se revierte todo y la aplicacion arranca igual.
 *
 * Todas las personas son ficticias. Credenciales en README.md.
 */
@Component
public class DemoDataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);
    private static final String MARCA = "demo.cargado";
    private static final String MARCA_CLIENTES = "demo.clientes100";
    private static final String MARCA_FECHAS = "demo.fechas-usuarios";
    private static final int TOTAL_CLIENTES = 100;
    public static final String CLAVE_CLIENTES = "Cliente#2026";
    private static final String CLAVE_ENTRENADOR = "Coach#2026";
    private static final String CLAVE_NUTRICIONISTA = "Nutri#2026";

    private final boolean habilitado;
    private final TransactionTemplate tx;
    private final ParametroSistemaRepository parametros;
    private final UsuarioRepository usuarios;
    private final ClienteRepository clientes;
    private final EntrenadorRepository entrenadores;
    private final NutricionistaRepository nutricionistas;
    private final AsignacionEntrenadorRepository asignacionesEntrenador;
    private final AsignacionNutricionistaRepository asignacionesNutricion;
    private final PlanRepository planes;
    private final MembresiaRepository membresias;
    private final PagoRepository pagos;
    private final AsistenciaRepository asistencias;
    private final ClaseRepository clases;
    private final ReservaRepository reservas;
    private final EjercicioRepository ejercicios;
    private final WodRepository wods;
    private final ResultadoWodRepository resultados;
    private final ProgresoRepository progresos;
    private final CategoriaRepository categorias;
    private final ProductoRepository productos;
    private final CarritoRepository carritos;
    private final PedidoRepository pedidos;
    private final EvaluacionNutricionalRepository evaluaciones;
    private final PlanNutricionalRepository planesNutricionales;
    private final UsuarioService usuarioService;
    private final RolRepository roles;
    private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
    private final EntrenadorService entrenadorService;
    private final NutricionistaService nutricionistaService;

    private final Random random = new Random(2026); // siempre los mismos datos
    private LocalDate hoy;

    public DemoDataInitializer(@Value("${app.demo.datos:true}") boolean habilitado, TransactionTemplate tx,
                               ParametroSistemaRepository parametros, UsuarioRepository usuarios,
                               ClienteRepository clientes, EntrenadorRepository entrenadores,
                               NutricionistaRepository nutricionistas,
                               AsignacionEntrenadorRepository asignacionesEntrenador,
                               AsignacionNutricionistaRepository asignacionesNutricion,
                               PlanRepository planes, MembresiaRepository membresias, PagoRepository pagos,
                               AsistenciaRepository asistencias, ClaseRepository clases, ReservaRepository reservas,
                               EjercicioRepository ejercicios, WodRepository wods, ResultadoWodRepository resultados,
                               ProgresoRepository progresos, CategoriaRepository categorias,
                               ProductoRepository productos, CarritoRepository carritos, PedidoRepository pedidos,
                               EvaluacionNutricionalRepository evaluaciones,
                               PlanNutricionalRepository planesNutricionales,
                               UsuarioService usuarioService, RolRepository roles,
                               org.springframework.security.crypto.password.PasswordEncoder passwordEncoder,
                               EntrenadorService entrenadorService,
                               NutricionistaService nutricionistaService) {
        this.habilitado = habilitado;
        this.tx = tx;
        this.parametros = parametros;
        this.usuarios = usuarios;
        this.clientes = clientes;
        this.entrenadores = entrenadores;
        this.nutricionistas = nutricionistas;
        this.asignacionesEntrenador = asignacionesEntrenador;
        this.asignacionesNutricion = asignacionesNutricion;
        this.planes = planes;
        this.membresias = membresias;
        this.pagos = pagos;
        this.asistencias = asistencias;
        this.clases = clases;
        this.reservas = reservas;
        this.ejercicios = ejercicios;
        this.wods = wods;
        this.resultados = resultados;
        this.progresos = progresos;
        this.categorias = categorias;
        this.productos = productos;
        this.carritos = carritos;
        this.pedidos = pedidos;
        this.evaluaciones = evaluaciones;
        this.planesNutricionales = planesNutricionales;
        this.usuarioService = usuarioService;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.entrenadorService = entrenadorService;
        this.nutricionistaService = nutricionistaService;
    }

    /** Lo invoca DataInitializer al terminar de crear los datos base (roles, planes, cuentas, productos). */
    public void cargarSiCorresponde() {
        if (!habilitado) {
            return;
        }
        if (!parametros.existsById(MARCA)) {
            try {
                tx.executeWithoutResult(status -> cargar());
                log.info(">>> Datos de demostracion cargados (ver credenciales en README.md).");
            } catch (RuntimeException ex) {
                // La transaccion se revierte completa; el sistema sigue funcionando sin datos demo.
                log.error("No se pudieron cargar los datos de demostracion: {}", ex.getMessage(), ex);
                return;
            }
        }
        // Lote aparte (tiene su propia marca): completa 100 clientes para probar la paginacion de 25 en 25
        if (!parametros.existsById(MARCA_CLIENTES)) {
            try {
                tx.executeWithoutResult(status -> completarClientes());
                log.info(">>> Clientes de demostracion completados hasta {}.", TOTAL_CLIENTES);
            } catch (RuntimeException ex) {
                log.error("No se pudieron completar los clientes de demostracion: {}", ex.getMessage(), ex);
            }
        }
        // Fecha de registro de las cuentas demo (para que el filtro por fechas de Usuarios tenga sentido)
        if (!parametros.existsById(MARCA_FECHAS)) {
            try {
                tx.executeWithoutResult(status -> alinearFechasDeRegistro());
            } catch (RuntimeException ex) {
                log.error("No se pudieron ajustar las fechas de registro demo: {}", ex.getMessage(), ex);
            }
        }
    }

    /**
     * Solo cuentas de demostracion: el cliente toma como fecha de registro de su cuenta la misma de su ficha
     * (repartidas en los ultimos 6 meses) y el personal demo una fecha anterior. Las cuentas reales no se tocan.
     */
    private void alinearFechasDeRegistro() {
        int clientesAjustados = usuarios.alinearFechasClientesDemo();
        LocalDate base = LocalDate.now();
        usuarios.cambiarFechaCreacion(List.of("entrenador2@imperiumcross.pe", "entrenador3@imperiumcross.pe"),
                base.minusDays(210).atTime(8, 30));
        usuarios.cambiarFechaCreacion(List.of("nutricionista2@imperiumcross.pe"), base.minusDays(150).atTime(8, 30));
        parametros.save(new ParametroSistema(MARCA_FECHAS, LocalDateTime.now().toString()));
        log.info(">>> Fecha de registro ajustada en {} cuentas de clientes demo.", clientesAjustados);
    }

    /** Clientes 13 a 100: personas ficticias con cuenta (Cliente#2026); la mitad con membresia mensual activa. */
    private void completarClientes() {
        hoy = LocalDate.now();
        String[] nombres = {"Alonso", "Brenda", "Cesar", "Diana", "Emilio", "Fabiola", "Gonzalo", "Hilda", "Ivan",
                "Jimena", "Kevin", "Luana", "Mateo", "Nadia", "Oscar", "Paola", "Quique", "Rocio", "Santiago",
                "Tatiana", "Ulises", "Vanessa", "Walter", "Ximena", "Yahir", "Zoe"};
        String[] apellidos = {"Acosta", "Benavides", "Cardenas", "Dominguez", "Espinoza", "Fuentes", "Garcia",
                "Ibarra", "Jimenez", "Lazo", "Morales", "Nunez", "Olivares", "Palacios", "Quispe", "Reyes",
                "Sanchez", "Tapia", "Ugarte", "Valdivia", "Zapata"};
        Rol rolCliente = roles.findByNombre(Rol.CLIENTE).orElseThrow();
        String hash = passwordEncoder.encode(CLAVE_CLIENTES); // un solo BCrypt para todo el lote
        Plan mensual = planes.findAll().stream().filter(p -> p.getNombre().equals("Mensual")).findFirst().orElse(null);
        List<Entrenador> coaches = entrenadores.findAll().stream().filter(Entrenador::isActivo).toList();
        Random r = new Random(100);
        for (int i = 13; i <= TOTAL_CLIENTES; i++) {
            String dni = String.format("71%06d", i);
            String correo = "cliente" + i + "@demo.imperiumcross.pe";
            if (clientes.findByDni(dni).isPresent() || usuarios.findByCorreoIgnoreCase(correo).isPresent()) continue;
            Usuario u = new Usuario();
            u.setCorreo(correo);
            u.setPasswordHash(hash);
            u.setRol(rolCliente);
            u.setActivo(true);
            u = usuarios.save(u);

            Cliente c = new Cliente();
            c.setDni(dni);
            c.setNombres(nombres[(i * 7) % nombres.length]);
            c.setApellidos(apellidos[(i * 3) % apellidos.length] + " " + apellidos[(i * 5 + 2) % apellidos.length]);
            c.setFechaNacimiento(LocalDate.of(1975 + r.nextInt(32), 1 + r.nextInt(12), 1 + r.nextInt(28)));
            c.setTelefono(String.format("94%07d", i));
            c.setDireccion("Chosica, Lima");
            c.setFechaRegistro(hoy.minusDays(1 + r.nextInt(180)));
            c.setUsuario(u);
            c = clientes.save(c);

            if (!coaches.isEmpty()) asignarEntrenador(c, coaches.get(i % coaches.size()), true, 1 + r.nextInt(60));
            if (mensual != null && i % 2 == 0) {
                membresia(c, mensual, hoy.minusDays(r.nextInt(25)), Membresia.EstadoMembresia.ACTIVA, true,
                        i % 4 == 0 ? "EFECTIVO" : "YAPE");
            }
        }
        parametros.save(new ParametroSistema(MARCA_CLIENTES, LocalDateTime.now().toString()));
    }

    // =====================================================================================
    private void cargar() {
        hoy = LocalDate.now();

        // ---------- Personal: 3 entrenadores y 2 nutricionistas ----------
        Entrenador carlos = entrenadorExistente("entrenador@imperiumcross.pe");
        Entrenador andrea = entrenador("70000011", "Andrea", "Salas Quispe", "Gimnasia y movilidad", "entrenador2@imperiumcross.pe");
        Entrenador miguel = entrenador("70000012", "Miguel", "Torres Huaman", "Acondicionamiento metabolico", "entrenador3@imperiumcross.pe");
        List<Entrenador> coaches = List.of(carlos, andrea, miguel);

        Nutricionista lucia = nutricionistas.findByUsuarioId(
                usuarios.findByCorreoIgnoreCase("nutricionista@imperiumcross.pe").orElseThrow().getId()).orElseThrow();
        Nutricionista renato = nutricionista("70000013", "Renato", "Paredes Lima", "Nutricion deportiva",
                "nutricionista2@imperiumcross.pe");

        // ---------- 12 clientes con cuenta ----------
        String[][] datos = {
                {"71000001", "Valeria", "Rojas Mendoza", "1998-03-14", "912345601"},
                {"71000002", "Diego", "Castillo Ramos", "1995-07-22", "912345602"},
                {"71000003", "Camila", "Vargas Leon", "2001-11-05", "912345603"},
                {"71000004", "Sebastian", "Flores Huaman", "1990-01-30", "912345604"},
                {"71000005", "Lucia", "Mendoza Rivas", "1997-05-18", "912345605"},
                {"71000006", "Andres", "Gutierrez Soto", "1988-09-09", "912345606"},
                {"71000007", "Fernanda", "Chavez Paredes", "2003-02-27", "912345607"},
                {"71000008", "Joaquin", "Ramirez Ortiz", "1993-12-12", "912345608"},
                {"71000009", "Mariana", "Cruz Delgado", "1999-08-03", "912345609"},
                {"71000010", "Renzo", "Salazar Vega", "1992-04-21", "912345610"},
                {"71000011", "Daniela", "Herrera Campos", "2000-06-16", "912345611"},
                {"71000012", "Gabriel", "Navarro Ruiz", "1986-10-08", "912345612"}};
        List<Cliente> socios = new ArrayList<>();
        for (int i = 0; i < datos.length; i++) {
            socios.add(cliente(datos[i], "cliente" + (i + 1) + "@demo.imperiumcross.pe", 120 - i * 9));
        }

        // ---------- Asignacion de entrenadores (principal) y nutricionistas ----------
        for (int i = 0; i < socios.size(); i++) {
            asignarEntrenador(socios.get(i), coaches.get(i % 3), true, 90 - i * 5);
        }
        asignarEntrenador(socios.get(0), andrea, false, 30); // apoyo en movilidad
        asignarEntrenador(socios.get(4), miguel, false, 20);
        for (int i : new int[]{0, 2, 4}) asignarNutricionista(socios.get(i), lucia, 60 - i * 5);
        for (int i : new int[]{1, 5}) asignarNutricionista(socios.get(i), renato, 45 - i * 3);

        // ---------- Planes ----------
        Map<String, Plan> plan = new HashMap<>();
        planes.findAll().forEach(p -> plan.put(p.getNombre(), p));
        Plan mensual = plan.get("Mensual");
        Plan trimestral = plan.get("Trimestral");
        Plan semestral = plan.get("Semestral");
        Plan anual = plan.get("Anual");

        // ---------- Membresias y pagos (activas, por vencer, vencidas y pendiente) ----------
        // Historial pagado de meses anteriores (alimenta el grafico de ingresos)
        for (int i : new int[]{0, 1, 2, 3, 6, 7}) { // clientes cuyo plan actual empezo despues de estas
            Cliente c = socios.get(i);
            membresia(c, mensual, hoy.minusDays(150 - i * 8), Membresia.EstadoMembresia.VENCIDA, true, "EFECTIVO");
            membresia(c, mensual, hoy.minusDays(110 - i * 8), Membresia.EstadoMembresia.VENCIDA, true, "YAPE");
        }
        // Vigentes
        membresia(socios.get(0), trimestral, hoy.minusDays(40), Membresia.EstadoMembresia.ACTIVA, true, "TRANSFERENCIA");
        membresia(socios.get(1), mensual, hoy.minusDays(10), Membresia.EstadoMembresia.ACTIVA, true, "YAPE");
        membresia(socios.get(2), semestral, hoy.minusDays(60), Membresia.EstadoMembresia.ACTIVA, true, "PLIN");
        membresia(socios.get(3), mensual, hoy.minusDays(26), Membresia.EstadoMembresia.ACTIVA, true, "EFECTIVO"); // vence en 3 dias
        membresia(socios.get(4), anual, hoy.minusDays(100), Membresia.EstadoMembresia.ACTIVA, true, "TRANSFERENCIA");
        membresia(socios.get(5), trimestral, hoy.minusDays(85), Membresia.EstadoMembresia.ACTIVA, true, "YAPE"); // vence en 4 dias
        membresia(socios.get(6), mensual, hoy.minusDays(5), Membresia.EstadoMembresia.ACTIVA, true, "PLIN");
        membresia(socios.get(7), mensual, hoy.minusDays(15), Membresia.EstadoMembresia.ACTIVA, true, "EFECTIVO");
        membresia(socios.get(8), trimestral, hoy.minusDays(20), Membresia.EstadoMembresia.ACTIVA, true, "YAPE");
        membresia(socios.get(9), mensual, hoy.minusDays(29), Membresia.EstadoMembresia.ACTIVA, true, "EFECTIVO"); // vence hoy
        // Vencida sin renovar y pendiente de pago (con abono parcial por verificar)
        membresia(socios.get(10), mensual, hoy.minusDays(45), Membresia.EstadoMembresia.VENCIDA, true, "EFECTIVO");
        Membresia pendiente = membresia(socios.get(11), mensual, hoy, Membresia.EstadoMembresia.PENDIENTE_PAGO, false, null);
        pago(pendiente, null, new BigDecimal("70.00"), Pago.MetodoPago.YAPE, Pago.EstadoPago.PENDIENTE,
                LocalDateTime.now().minusHours(3), "YP-" + (800000 + 12));

        // ---------- Asistencias de las ultimas 2 semanas y de hoy ----------
        List<Cliente> conMembresia = socios.subList(0, 10);
        int[] inicioVigente = {40, 10, 60, 26, 100, 85, 5, 15, 20, 29}; // dias desde el inicio de su membresia actual
        for (int d = 13; d >= 1; d--) {
            LocalDate fecha = hoy.minusDays(d);
            if (fecha.getDayOfWeek().getValue() == 7) continue; // domingo cerrado
            for (int i = 0; i < conMembresia.size(); i++) {
                Cliente c = conMembresia.get(i);
                if (d <= inicioVigente[i] && random.nextInt(100) < 55) {
                    LocalTime entrada = LocalTime.of(6 + random.nextInt(14), random.nextInt(4) * 15);
                    asistencia(c, fecha, entrada, entrada.plusMinutes(55 + random.nextInt(50)), carlos.getUsuario());
                }
            }
        }
        LocalTime ahora = LocalTime.now().withSecond(0).withNano(0);
        if (ahora.isAfter(LocalTime.of(7, 0))) {
            asistencia(socios.get(0), hoy, ahora.minusMinutes(150), ahora.minusMinutes(80), carlos.getUsuario());
            asistencia(socios.get(2), hoy, ahora.minusMinutes(120), ahora.minusMinutes(60), carlos.getUsuario());
            asistencia(socios.get(4), hoy, ahora.minusMinutes(40), null, carlos.getUsuario()); // entrenando ahora
            asistencia(socios.get(6), hoy, ahora.minusMinutes(25), null, carlos.getUsuario());
        }

        // ---------- Clases (anteriores y proximas) con reservas ----------
        Object[][] programa = {
                // dias desde hoy, hora, nombre, entrenador, capacidad
                {-6, "07:00", "CrossFit WOD", carlos, 12},
                {-4, "19:00", "Halterofilia tecnica", carlos, 10},
                {-2, "18:00", "Movilidad y core", andrea, 15},
                {-1, "07:00", "HIIT metabolico", miguel, 12},
                {0, "20:00", "CrossFit WOD", carlos, 12},
                {1, "07:00", "Movilidad y core", andrea, 15},
                {1, "19:00", "HIIT metabolico", miguel, 10},
                {2, "18:00", "Halterofilia tecnica", carlos, 8},
                {3, "07:00", "CrossFit WOD", miguel, 12},
                {4, "19:00", "Gimnasia: dominadas y paradas de manos", andrea, 10},
                {6, "09:00", "Team WOD de sabado", carlos, 16}};
        List<Clase> claseList = new ArrayList<>();
        for (Object[] p : programa) {
            Clase c = clase((Integer) p[0], (String) p[1], (String) p[2], (Entrenador) p[3], (Integer) p[4]);
            claseList.add(c);
            boolean pasada = c.yaEmpezo();
            int inscritos = Math.min(c.getCapacidadMaxima() - 2, 3 + random.nextInt(5));
            List<Cliente> mezcla = new ArrayList<>(conMembresia);
            Collections.shuffle(mezcla, random);
            for (int i = 0; i < inscritos; i++) {
                Reserva.EstadoReserva estado;
                if (pasada) {
                    estado = random.nextInt(100) < 80 ? Reserva.EstadoReserva.ASISTIO : Reserva.EstadoReserva.NO_ASISTIO;
                } else {
                    estado = i == inscritos - 1 ? Reserva.EstadoReserva.CANCELADA : Reserva.EstadoReserva.RESERVADA;
                }
                reserva(c, mezcla.get(i), estado);
            }
            if (pasada && c.getFecha().isBefore(hoy)) {
                c.setEstado(Clase.EstadoClase.FINALIZADA);
                clases.save(c);
            }
        }
        // El cliente 1 (para la demo) tiene reservas proximas confirmadas y una cancelada
        reservaSiNoExiste(claseList.get(5), socios.get(0), Reserva.EstadoReserva.RESERVADA);
        reservaSiNoExiste(claseList.get(8), socios.get(0), Reserva.EstadoReserva.RESERVADA);
        reservaSiNoExiste(claseList.get(9), socios.get(0), Reserva.EstadoReserva.CANCELADA);

        // ---------- WOD con ejercicios y resultados ----------
        Map<String, Ejercicio> ej = new HashMap<>();
        ejercicios.findAll().forEach(e -> ej.put(e.getNombre(), e));
        Wod fran = wod(carlos, claseList.get(0), "Fran", "21-15-9 de thrusters y pull-ups.", Wod.TipoEntrenamiento.FOR_TIME, -6, 10, true,
                detalle(ej, "Thruster", 3, 21, "43"), detalle(ej, "Pull-up", 3, 21, null));
        Wod cindy = wod(miguel, claseList.get(3), "Cindy", "AMRAP 20: 5 pull-ups, 10 push-ups, 15 air squats.", Wod.TipoEntrenamiento.AMRAP, -1, 20, true,
                detalle(ej, "Pull-up", null, 5, null), detalle(ej, "Push-up", null, 10, null), detalle(ej, "Air squat", null, 15, null));
        Wod helen = wod(carlos, claseList.get(1), "Helen", "3 rondas: 400 m de remo, 21 kettlebell swings, 12 pull-ups.", Wod.TipoEntrenamiento.FOR_TIME, -4, 12, true,
                detalle(ej, "Row (remo)", 3, null, null), detalle(ej, "Kettlebell swing", 3, 21, "24"), detalle(ej, "Pull-up", 3, 12, null));
        Wod movilidad = wod(andrea, claseList.get(2), "Core de hierro", "EMOM 16: toes to bar y wall balls alternados.", Wod.TipoEntrenamiento.EMOM, -2, 16, true,
                detalle(ej, "Toes to bar", 8, 10, null), detalle(ej, "Wall ball", 8, 15, "9"));
        Wod hoyWod = wod(carlos, claseList.get(4), "Murph reducido", "Partido como quieras: 50 pull-ups, 100 push-ups, 150 air squats.", Wod.TipoEntrenamiento.CHIPPER, 0, 35, true,
                detalle(ej, "Pull-up", null, 50, null), detalle(ej, "Push-up", null, 100, null), detalle(ej, "Air squat", null, 150, null));
        wod(miguel, claseList.get(6), "Tabata total", "8 rondas de 20 s de trabajo y 10 s de descanso.", Wod.TipoEntrenamiento.TABATA, 1, 16, false,
                detalle(ej, "Burpee", 8, null, null), detalle(ej, "Box jump", 8, null, null));
        wod(carlos, null, "Fuerza: back squat 5x5", "Sube el peso en cada serie manteniendo la tecnica.", Wod.TipoEntrenamiento.FUERZA, -3, 30, true,
                detalle(ej, "Back squat", 5, 5, "80"));

        String[] tiemposFran = {"04:52", "05:38", "06:15", "07:02", "08:40"};
        for (int i = 0; i < 5; i++) resultado(fran, socios.get(i), tiemposFran[i], null, null, 100 - i * 8, -6);
        for (int i = 0; i < 6; i++) resultado(cindy, socios.get(i + 1), null, 18 - i * 2, 3 + i, null, -1);
        String[] tiemposHelen = {"09:45", "10:30", "11:58", "13:20"};
        for (int i = 0; i < 4; i++) resultado(helen, socios.get(i * 2), tiemposHelen[i], null, null, 90 - i * 10, -4);
        for (int i = 0; i < 4; i++) resultado(movilidad, socios.get(i + 4), null, 16, null, 80 - i * 6, -2);
        resultado(hoyWod, socios.get(0), "32:10", null, null, 95, 0);

        // ---------- Progreso fisico (registrado por el entrenador principal) ----------
        for (int i = 0; i < 8; i++) {
            Cliente c = socios.get(i);
            Usuario evaluador = coaches.get(i % 3).getUsuario();
            double peso = 62 + i * 4.5;
            double estatura = 1.58 + (i % 5) * 0.05;
            double grasa = 24 - i * 0.8;
            for (int k = 0; k < 4; k++) {
                progreso(c, evaluador, hoy.minusDays(90 - k * 30L), peso - k * 0.9, estatura, grasa - k * 0.7,
                        k == 3 ? "Buena evolucion; mantener frecuencia de 4 dias por semana." : null);
            }
        }

        // ---------- Nutricion: evaluaciones y planes ----------
        evaluacionesYPlan(socios.get(0), lucia, 66.0, 1.62, 26.5, "Recomposicion corporal", true);
        evaluacionesYPlan(socios.get(2), lucia, 58.4, 1.60, 24.0, "Ganancia de masa muscular", true);
        evaluacionesYPlan(socios.get(4), lucia, 78.0, 1.75, 21.0, "Rendimiento en competencia", true);
        evaluacionesYPlan(socios.get(1), renato, 82.5, 1.78, 22.5, "Deficit calorico moderado", true);
        evaluacionesYPlan(socios.get(5), renato, 90.0, 1.80, 27.0, "Control de peso", false); // seguimiento pendiente

        // ---------- Tienda: imagenes, productos, pedidos y carrito ----------
        Map<String, Producto> prod = tienda();
        pedido(socios.get(0), -20, Pedido.EstadoPedido.ENTREGADO, Pago.MetodoPago.EFECTIVO, null,
                linea(prod, "Proteina whey 1 kg", 1), linea(prod, "Shaker 700 ml", 1));
        pedido(socios.get(1), -12, Pedido.EstadoPedido.ENTREGADO, Pago.MetodoPago.YAPE, "YP-700101",
                linea(prod, "Guantes de entrenamiento", 1), linea(prod, "Agua mineral 625 ml", 4));
        pedido(socios.get(2), -6, Pedido.EstadoPedido.PAGADO, Pago.MetodoPago.PLIN, "PL-700102",
                linea(prod, "Cuerda de saltar speed rope", 1), linea(prod, "Bebida isotonica 500 ml", 2));
        pedido(socios.get(3), -3, Pedido.EstadoPedido.PAGADO, Pago.MetodoPago.TRANSFERENCIA, "TR-700103",
                linea(prod, "Rodilleras 7 mm (par)", 1));
        pedido(socios.get(0), -1, Pedido.EstadoPedido.PENDIENTE, null, null,
                linea(prod, "Creatina monohidratada 300 g", 1), linea(prod, "Barra de proteina", 3));
        pedido(socios.get(4), -2, Pedido.EstadoPedido.CANCELADO, null, null,
                linea(prod, "Polo Imperium Cross", 2));
        Carrito carrito = new Carrito();
        carrito.setCliente(socios.get(2));
        carrito.getDetalles().add(detalleCarrito(carrito, prod.get("Toalla deportiva"), 1));
        carrito.getDetalles().add(detalleCarrito(carrito, prod.get("Munequeras de soporte"), 1));
        carritos.save(carrito);

        parametros.save(new ParametroSistema(MARCA, LocalDateTime.now().toString()));
    }

    // ================================ Ayudantes ================================

    private Entrenador entrenadorExistente(String correo) {
        return entrenadores.findByUsuarioId(usuarios.findByCorreoIgnoreCase(correo).orElseThrow().getId()).orElseThrow();
    }

    private Entrenador entrenador(String dni, String nombres, String apellidos, String especialidad, String correo) {
        return usuarios.findByCorreoIgnoreCase(correo)
                .flatMap(u -> entrenadores.findByUsuarioId(u.getId()))
                .orElseGet(() -> entrenadorService.registrar(personal(dni, nombres, apellidos, especialidad, correo, CLAVE_ENTRENADOR)));
    }

    private Nutricionista nutricionista(String dni, String nombres, String apellidos, String especialidad, String correo) {
        return usuarios.findByCorreoIgnoreCase(correo)
                .flatMap(u -> nutricionistas.findByUsuarioId(u.getId()))
                .orElseGet(() -> nutricionistaService.registrar(personal(dni, nombres, apellidos, especialidad, correo, CLAVE_NUTRICIONISTA)));
    }

    private static PersonalForm personal(String dni, String nombres, String apellidos, String especialidad,
                                         String correo, String clave) {
        PersonalForm f = new PersonalForm();
        f.setDni(dni);
        f.setNombres(nombres);
        f.setApellidos(apellidos);
        f.setEspecialidad(especialidad);
        f.setTelefono("98765" + dni.substring(4));
        f.setCorreo(correo);
        f.setPassword(clave);
        return f;
    }

    private Cliente cliente(String[] d, String correo, int diasDesdeRegistro) {
        Optional<Cliente> existente = clientes.findByDni(d[0]);
        if (existente.isPresent()) return existente.get();
        Cliente c = new Cliente();
        c.setDni(d[0]);
        c.setNombres(d[1]);
        c.setApellidos(d[2]);
        c.setFechaNacimiento(LocalDate.parse(d[3]));
        c.setTelefono(d[4]);
        c.setDireccion("Chosica, Lima");
        c.setFechaRegistro(hoy.minusDays(Math.max(diasDesdeRegistro, 1)));
        c.setUsuario(usuarios.findByCorreoIgnoreCase(correo)
                .orElseGet(() -> usuarioService.crearCuenta(correo, CLAVE_CLIENTES, Rol.CLIENTE)));
        return clientes.save(c);
    }

    private void asignarEntrenador(Cliente c, Entrenador e, boolean principal, int diasAtras) {
        AsignacionEntrenador a = new AsignacionEntrenador();
        a.setCliente(c);
        a.setEntrenador(e);
        a.setEsPrincipal(principal);
        a.setFechaInicio(hoy.minusDays(Math.max(diasAtras, 1)));
        asignacionesEntrenador.save(a);
    }

    private void asignarNutricionista(Cliente c, Nutricionista n, int diasAtras) {
        AsignacionNutricionista a = new AsignacionNutricionista();
        a.setCliente(c);
        a.setNutricionista(n);
        a.setFechaInicio(hoy.minusDays(Math.max(diasAtras, 1)));
        asignacionesNutricion.save(a);
    }

    private int operacion = 600000 + (int) (System.currentTimeMillis() % 100000) * 10; // referencias unicas

    private Membresia membresia(Cliente c, Plan plan, LocalDate inicio, Membresia.EstadoMembresia estado,
                                boolean pagada, String metodo) {
        Membresia m = new Membresia();
        m.setCliente(c);
        m.setPlan(plan);
        m.setFechaInicio(inicio);
        m.setFechaVencimiento(inicio.plusDays(plan.getDuracionDias() - 1L));
        m.setPrecio(plan.getPrecio());
        m.setEstado(estado);
        m = membresias.save(m);
        if (pagada) {
            Pago.MetodoPago mp = Pago.MetodoPago.valueOf(metodo);
            String ref = mp == Pago.MetodoPago.EFECTIVO ? null : mp.name().substring(0, 2) + "-" + (++operacion);
            pago(m, null, plan.getPrecio(), mp, Pago.EstadoPago.CONFIRMADO, inicio.atTime(9 + random.nextInt(9), 15), ref);
        }
        return m;
    }

    private void pago(Membresia m, Pedido p, BigDecimal monto, Pago.MetodoPago metodo, Pago.EstadoPago estado,
                      LocalDateTime fecha, String referencia) {
        Pago pago = new Pago();
        pago.setMembresia(m);
        pago.setPedido(p);
        pago.setMonto(monto);
        pago.setMetodoPago(metodo);
        pago.setEstado(estado);
        pago.setFechaPago(fecha);
        pago.setReferenciaOperacion(referencia);
        pagos.save(pago);
    }

    private void asistencia(Cliente c, LocalDate fecha, LocalTime entrada, LocalTime salida, Usuario registro) {
        if (salida != null && salida.isBefore(entrada)) salida = entrada.plusMinutes(60);
        Asistencia a = new Asistencia();
        a.setCliente(c);
        a.setFecha(fecha);
        a.setHoraEntrada(entrada);
        a.setHoraSalida(salida);
        a.setUsuarioRegistro(registro);
        asistencias.save(a);
    }

    private Clase clase(int dias, String hora, String nombre, Entrenador e, int capacidad) {
        Clase c = new Clase();
        LocalTime inicio = LocalTime.parse(hora);
        c.setEntrenador(e);
        c.setNombre(nombre);
        c.setDescripcion("Clase grupal guiada por " + e.getNombres() + ".");
        c.setFecha(hoy.plusDays(dias));
        c.setHoraInicio(inicio);
        c.setHoraFin(inicio.plusMinutes(60));
        c.setCapacidadMaxima(capacidad);
        return clases.save(c);
    }

    private void reserva(Clase c, Cliente cliente, Reserva.EstadoReserva estado) {
        Reserva r = new Reserva();
        r.setClase(c);
        r.setCliente(cliente);
        r.setEstado(estado);
        LocalDateTime fecha = c.getInicio().minusDays(1 + random.nextInt(2));
        LocalDateTime ahora = LocalDateTime.now();
        r.setFechaReserva(fecha.isAfter(ahora) ? ahora.minusHours(1 + random.nextInt(20)) : fecha);
        c.getReservas().add(reservas.save(r));
    }

    private void reservaSiNoExiste(Clase c, Cliente cliente, Reserva.EstadoReserva estado) {
        if (reservas.findByClaseIdAndClienteId(c.getId(), cliente.getId()).isEmpty()
                && c.getCuposOcupados() < c.getCapacidadMaxima()) {
            reserva(c, cliente, estado);
        }
    }

    private DetalleWod detalle(Map<String, Ejercicio> ej, String ejercicio, Integer rondas, Integer reps, String peso) {
        DetalleWod d = new DetalleWod();
        d.setEjercicio(ej.get(ejercicio));
        d.setRondas(rondas);
        d.setRepeticiones(reps);
        d.setPesoReferencia(peso == null ? null : new BigDecimal(peso));
        return d;
    }

    private Wod wod(Entrenador e, Clase clase, String nombre, String descripcion, Wod.TipoEntrenamiento tipo,
                    int dias, int minutos, boolean publicado, DetalleWod... detalles) {
        Wod w = new Wod();
        w.setEntrenador(e);
        w.setClase(clase);
        w.setNombre(nombre);
        w.setDescripcion(descripcion);
        w.setTipoEntrenamiento(tipo);
        w.setFecha(hoy.plusDays(dias));
        w.setTiempoObjetivo(minutos);
        w.setEstado(publicado ? Wod.EstadoWod.PUBLICADO : Wod.EstadoWod.BORRADOR);
        for (DetalleWod d : detalles) {
            if (d.getEjercicio() == null) continue; // por si el catalogo de ejercicios fue modificado
            d.setWod(w);
            w.getDetalles().add(d);
        }
        return wods.save(w);
    }

    private void resultado(Wod w, Cliente c, String tiempo, Integer rondas, Integer reps, Integer puntos, int dias) {
        ResultadoWod r = new ResultadoWod();
        r.setWod(w);
        r.setCliente(c);
        r.setTiempoRealizado(tiempo);
        r.setRondasCompletadas(rondas);
        r.setRepeticionesCompletadas(reps);
        r.setPuntuacion(puntos);
        r.setFechaRegistro(hoy.plusDays(dias).atTime(21, 0));
        resultados.save(r);
    }

    private static BigDecimal dec(double valor, int decimales) {
        return BigDecimal.valueOf(valor).setScale(decimales, java.math.RoundingMode.HALF_UP);
    }

    private void progreso(Cliente c, Usuario evaluador, LocalDate fecha, double peso, double estatura,
                          double grasa, String observacion) {
        Progreso p = new Progreso();
        p.setCliente(c);
        p.setUsuarioRegistro(evaluador);
        p.setFechaEvaluacion(fecha);
        p.setPeso(dec(peso, 2));
        p.setEstatura(dec(estatura, 2));
        p.setPorcentajeGrasa(dec(grasa, 1));
        p.setObservaciones(observacion);
        progresos.save(p);
    }

    private void evaluacionesYPlan(Cliente c, Nutricionista n, double peso, double estatura, double grasa,
                                   String objetivo, boolean evaluacionReciente) {
        int[] diasAtras = evaluacionReciente ? new int[]{75, 45, 12} : new int[]{80, 50};
        for (int k = 0; k < diasAtras.length; k++) {
            EvaluacionNutricional e = new EvaluacionNutricional();
            e.setCliente(c);
            e.setNutricionista(n);
            e.setFechaEvaluacion(hoy.minusDays(diasAtras[k]));
            e.setPeso(dec(peso - k * 1.2, 2));
            e.setEstatura(dec(estatura, 2));
            e.setPorcentajeGrasa(dec(grasa - k * 0.9, 1));
            e.setCinturaCm(dec(80 + peso / 10 - k * 1.5, 1));
            e.setCaderaCm(dec(95 + peso / 12 - k, 1));
            e.setObservaciones(k == 0 ? "Evaluacion inicial." : "Mejora progresiva; mantener hidratacion.");
            evaluaciones.save(e);
        }
        // Plan anterior (finalizado) y plan vigente con comidas
        PlanNutricional anterior = plan(c, n, "Plan de adaptacion", "Ordenar horarios de comida.", 75, 46,
                PlanNutricional.EstadoPlanNutricional.FINALIZADO);
        comida(anterior, DetallePlanNutricional.TipoComida.DESAYUNO, "07:00", "Avena con fruta y yogur natural.");
        comida(anterior, DetallePlanNutricional.TipoComida.ALMUERZO, "13:00", "Arroz, menestra y pollo a la plancha.");
        planesNutricionales.save(anterior);

        PlanNutricional actual = plan(c, n, objetivo, objetivo + " en 8 semanas.", 45, null,
                PlanNutricional.EstadoPlanNutricional.ACTIVO);
        comida(actual, DetallePlanNutricional.TipoComida.DESAYUNO, "06:30", "2 huevos, pan integral y palta; cafe sin azucar.");
        comida(actual, DetallePlanNutricional.TipoComida.MEDIA_MANANA, "10:00", "Yogur griego con un punado de almendras.");
        comida(actual, DetallePlanNutricional.TipoComida.ALMUERZO, "13:30", "Quinua, pescado al horno y ensalada fresca.");
        comida(actual, DetallePlanNutricional.TipoComida.MERIENDA, "17:00", "Batido de proteina con platano (post entrenamiento).");
        comida(actual, DetallePlanNutricional.TipoComida.CENA, "20:30", "Pechuga de pollo, camote y verduras salteadas.");
        planesNutricionales.save(actual);
    }

    private PlanNutricional plan(Cliente c, Nutricionista n, String nombre, String objetivo, int inicioDiasAtras,
                                 Integer finDiasAtras, PlanNutricional.EstadoPlanNutricional estado) {
        PlanNutricional p = new PlanNutricional();
        p.setCliente(c);
        p.setNutricionista(n);
        p.setNombre(nombre);
        p.setObjetivo(objetivo);
        p.setFechaInicio(hoy.minusDays(inicioDiasAtras));
        p.setFechaFin(finDiasAtras == null ? null : hoy.minusDays(finDiasAtras));
        p.setEstado(estado);
        return p;
    }

    private void comida(PlanNutricional p, DetallePlanNutricional.TipoComida tipo, String hora, String descripcion) {
        DetallePlanNutricional d = new DetallePlanNutricional();
        d.setPlanNutricional(p);
        d.setTipoComida(tipo);
        d.setHorario(LocalTime.parse(hora));
        d.setDescripcion(descripcion);
        d.setObservaciones(tipo == DetallePlanNutricional.TipoComida.MERIENDA ? "Solo los dias de entrenamiento." : null);
        p.getDetalles().add(d);
    }

    /** Asigna imagenes a los productos base y agrega el resto del catalogo (15 productos). */
    private Map<String, Producto> tienda() {
        Categoria bebidas = categoria("Bebidas", "Hidratacion y bebidas deportivas");
        Categoria suplementos = categoria("Suplementos", "Proteinas y suplementos");
        Categoria accesorios = categoria("Accesorios", "Equipamiento personal");
        Categoria ropa = categoria("Ropa", "Indumentaria del box");
        Object[][] catalogo = {
                {"Agua mineral 625 ml", bebidas, "2.50", 80, "agua-mineral", "Agua sin gas para hidratarte durante el WOD."},
                {"Bebida isotonica 500 ml", bebidas, "5.00", 45, "bebida-isotonica", "Repone electrolitos despues del entrenamiento."},
                {"Bebida energetica sin azucar", bebidas, "6.50", 30, "bebida-energetica", "Cafeina y vitaminas del complejo B."},
                {"Proteina whey 1 kg", suplementos, "139.90", 12, "proteina-whey", "Proteina de suero para la recuperacion muscular."},
                {"Creatina monohidratada 300 g", suplementos, "89.90", 4, "creatina", "Mejora la fuerza en esfuerzos cortos e intensos."},
                {"Barra de proteina", suplementos, "7.50", 60, "barra-proteina", "20 g de proteina; ideal antes o despues de entrenar."},
                {"Shaker 700 ml", accesorios, "19.90", 25, "shaker", "Vaso mezclador antiderrame con rejilla."},
                {"Straps de levantamiento", accesorios, "29.90", 18, "straps", "Mejor agarre en peso muerto y levantamientos olimpicos."},
                {"Guantes de entrenamiento", accesorios, "45.00", 20, "guantes", "Protegen las manos en barra y kettlebell."},
                {"Cuerda de saltar speed rope", accesorios, "39.90", 15, "cuerda", "Cable de acero y rodamientos para double unders."},
                {"Rodilleras 7 mm (par)", accesorios, "119.00", 3, "rodilleras", "Neopreno de 7 mm para sentadillas pesadas."},
                {"Kettlebell 12 kg", accesorios, "129.00", 6, "kettlebell", "Pesa rusa de hierro fundido para entrenar en casa."},
                {"Munequeras de soporte", accesorios, "35.00", 22, "munequeras", "Estabilizan la muneca en press y paradas de manos."},
                {"Polo Imperium Cross", ropa, "49.90", 30, "polo", "Polo deportivo del box, tela dry-fit."},
                {"Toalla deportiva", ropa, "24.90", 40, "toalla", "Microfibra de secado rapido."}};
        Map<String, Producto> porNombre = new HashMap<>();
        productos.findAll().forEach(p -> porNombre.put(p.getNombre(), p));
        for (Object[] f : catalogo) {
            Producto p = porNombre.get((String) f[0]);
            if (p == null) {
                p = new Producto();
                p.setNombre((String) f[0]);
                p.setCategoria((Categoria) f[1]);
                p.setPrecio(new BigDecimal((String) f[2]));
                p.setStock((Integer) f[3]);
                p.setDescripcion((String) f[5]);
            }
            if (p.getImagen() == null || p.getImagen().isBlank()) {
                p.setImagen("/img/productos/" + f[4] + ".svg");
            }
            porNombre.put(p.getNombre(), productos.save(p));
        }
        return porNombre;
    }

    private Categoria categoria(String nombre, String descripcion) {
        return categorias.findAll().stream().filter(c -> c.getNombre().equalsIgnoreCase(nombre)).findFirst()
                .orElseGet(() -> categorias.save(new Categoria(nombre, descripcion)));
    }

    private record Linea(Producto producto, int cantidad) {
    }

    private Linea linea(Map<String, Producto> prod, String nombre, int cantidad) {
        return new Linea(prod.get(nombre), cantidad);
    }

    private void pedido(Cliente c, int dias, Pedido.EstadoPedido estado, Pago.MetodoPago metodo, String referencia,
                        Linea... lineas) {
        Pedido p = new Pedido();
        p.setCliente(c);
        p.setFechaPedido(hoy.plusDays(dias).atTime(18, 30));
        p.setEstado(estado);
        BigDecimal total = BigDecimal.ZERO;
        for (Linea l : lineas) {
            if (l.producto() == null) continue;
            DetallePedido d = new DetallePedido();
            d.setPedido(p);
            d.setProducto(l.producto());
            d.setCantidad(l.cantidad());
            d.setPrecioUnitario(l.producto().getPrecio()); // precio historico (RN-12)
            d.setSubtotal(l.producto().getPrecio().multiply(BigDecimal.valueOf(l.cantidad())));
            p.getDetalles().add(d);
            total = total.add(d.getSubtotal());
        }
        p.setSubtotal(total);
        p.setTotal(total);
        p = pedidos.save(p);
        if (metodo != null) {
            pago(null, p, total, metodo, Pago.EstadoPago.CONFIRMADO, p.getFechaPedido().plusHours(1), referencia);
        }
    }

    private DetalleCarrito detalleCarrito(Carrito carrito, Producto producto, int cantidad) {
        DetalleCarrito d = new DetalleCarrito();
        d.setCarrito(carrito);
        d.setProducto(producto);
        d.setCantidad(cantidad);
        return d;
    }
}
