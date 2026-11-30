package pe.edu.utp.gimnasio.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.dto.Reporte;
import pe.edu.utp.gimnasio.model.*;
import pe.edu.utp.gimnasio.repository.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;

/** Indicadores y series para el dashboard del administrador (seccion 4.1 de la guia). */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final ClienteRepository clienteRepository;
    private final EntrenadorRepository entrenadorRepository;
    private final NutricionistaRepository nutricionistaRepository;
    private final ClaseRepository claseRepository;
    private final ReservaRepository reservaRepository;
    private final PedidoRepository pedidoRepository;
    private final PagoRepository pagoRepository;
    private final AsistenciaRepository asistenciaRepository;

    public DashboardService(ClienteRepository clienteRepository, EntrenadorRepository entrenadorRepository,
                            NutricionistaRepository nutricionistaRepository, ClaseRepository claseRepository,
                            ReservaRepository reservaRepository, PedidoRepository pedidoRepository,
                            PagoRepository pagoRepository, AsistenciaRepository asistenciaRepository) {
        this.clienteRepository = clienteRepository;
        this.entrenadorRepository = entrenadorRepository;
        this.nutricionistaRepository = nutricionistaRepository;
        this.claseRepository = claseRepository;
        this.reservaRepository = reservaRepository;
        this.pedidoRepository = pedidoRepository;
        this.pagoRepository = pagoRepository;
        this.asistenciaRepository = asistenciaRepository;
    }

    public long totalClientes() { return clienteRepository.count(); }

    public long totalEntrenadores() { return entrenadorRepository.countByActivoTrue(); }

    public long totalNutricionistas() { return nutricionistaRepository.countByActivoTrue(); }

    public long clasesProgramadas() {
        return claseRepository.countByEstadoAndFechaGreaterThanEqual(Clase.EstadoClase.PROGRAMADA, LocalDate.now());
    }

    /** Reservas confirmadas para clases de hoy en adelante. */
    public long reservasActivas() {
        return reservaRepository.countByEstadoAndClaseFechaGreaterThanEqual(Reserva.EstadoReserva.RESERVADA, LocalDate.now());
    }

    public List<Cliente> ultimosClientes() { return clienteRepository.findTop5ByOrderByIdDesc(); }

    public List<Pedido> pedidosRecientes() { return pedidoRepository.findTop5ByOrderByFechaPedidoDesc(); }

    /** Ingresos confirmados de los ultimos 6 meses (membresias y tienda) para el grafico. */
    public List<Reporte.Fila> ingresosPorMes(String tipo) {
        List<Reporte.Fila> serie = new ArrayList<>();
        LocalDate inicioMes = LocalDate.now().withDayOfMonth(1);
        for (int i = 5; i >= 0; i--) {
            LocalDate desde = inicioMes.minusMonths(i);
            BigDecimal monto = pagoRepository.sumarConfirmados(Pago.EstadoPago.CONFIRMADO, tipo,
                    desde.atStartOfDay(), desde.plusMonths(1).atStartOfDay());
            String etiqueta = desde.getMonth().getDisplayName(TextStyle.SHORT, new Locale("es", "PE")) + " " + desde.getYear() % 100;
            serie.add(new Reporte.Fila(etiqueta, 0, monto));
        }
        return serie;
    }

    /** Asistencias por dia de las ultimas 2 semanas (incluye dias sin asistencias). */
    public List<Reporte.Fila> asistenciasUltimosDias(int dias) {
        LocalDate hasta = LocalDate.now();
        LocalDate desde = hasta.minusDays(dias - 1L);
        Map<LocalDate, Long> conteo = new HashMap<>();
        for (Object[] fila : asistenciaRepository.contarPorDia(desde, hasta)) {
            conteo.put((LocalDate) fila[0], ((Number) fila[1]).longValue());
        }
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM");
        List<Reporte.Fila> serie = new ArrayList<>();
        for (LocalDate d = desde; !d.isAfter(hasta); d = d.plusDays(1)) {
            serie.add(new Reporte.Fila(d.format(f), conteo.getOrDefault(d, 0L), null));
        }
        return serie;
    }
}
