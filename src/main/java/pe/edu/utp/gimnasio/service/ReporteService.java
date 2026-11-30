package pe.edu.utp.gimnasio.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.gimnasio.dto.Reporte;
import pe.edu.utp.gimnasio.model.Clase;
import pe.edu.utp.gimnasio.model.Pago;
import pe.edu.utp.gimnasio.model.Pedido;
import pe.edu.utp.gimnasio.model.Reserva;
import pe.edu.utp.gimnasio.repository.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** RF-12: reportes y estadisticas filtrados por fechas (RF-12.7). */
@Service
@Transactional(readOnly = true)
public class ReporteService {

    /** Rango maximo para no generar reportes gigantes. */
    public static final int MAX_DIAS = 366;

    private final ClienteRepository clienteRepository;
    private final AsistenciaRepository asistenciaRepository;
    private final PagoRepository pagoRepository;
    private final DetallePedidoRepository detallePedidoRepository;
    private final ClaseRepository claseRepository;
    private final MembresiaService membresiaService;

    public ReporteService(ClienteRepository clienteRepository,
                          AsistenciaRepository asistenciaRepository,
                          PagoRepository pagoRepository,
                          DetallePedidoRepository detallePedidoRepository,
                          ClaseRepository claseRepository,
                          MembresiaService membresiaService) {
        this.clienteRepository = clienteRepository;
        this.asistenciaRepository = asistenciaRepository;
        this.pagoRepository = pagoRepository;
        this.detallePedidoRepository = detallePedidoRepository;
        this.claseRepository = claseRepository;
        this.membresiaService = membresiaService;
    }

    public Reporte generar(LocalDate desde, LocalDate hasta) {
        if (desde == null) desde = LocalDate.now().withDayOfMonth(1);
        if (hasta == null) hasta = LocalDate.now();
        if (hasta.isBefore(desde)) {
            throw new IllegalArgumentException("La fecha final no puede ser anterior a la inicial.");
        }
        if (java.time.temporal.ChronoUnit.DAYS.between(desde, hasta) > MAX_DIAS) {
            throw new IllegalArgumentException("El rango maximo es de " + MAX_DIAS + " dias.");
        }
        LocalDateTime ini = desde.atStartOfDay();
        LocalDateTime fin = hasta.plusDays(1).atStartOfDay();

        Reporte r = new Reporte();
        r.setDesde(desde);
        r.setHasta(hasta);

        // RF-12.1 clientes
        r.setClientesActivos(clienteRepository.countByActivoTrue());
        r.setClientesNuevos(clienteRepository.countByFechaRegistroBetween(desde, hasta));

        // RF-12.2 asistencias
        r.setAsistencias(asistenciaRepository.countByFechaBetween(desde, hasta));
        List<Reporte.Fila> porDia = new ArrayList<>();
        for (Object[] fila : asistenciaRepository.contarPorDia(desde, hasta)) {
            porDia.add(new Reporte.Fila(fila[0].toString(), ((Number) fila[1]).longValue(), null));
        }
        r.setAsistenciasPorDia(porDia);

        // RF-12.3 ingresos (solo pagos confirmados)
        r.setIngresosMembresias(pagoRepository.sumarConfirmados(Pago.EstadoPago.CONFIRMADO, "M", ini, fin));
        r.setIngresosTienda(pagoRepository.sumarConfirmados(Pago.EstadoPago.CONFIRMADO, "P", ini, fin));
        List<Reporte.Fila> metodos = new ArrayList<>();
        for (Object[] fila : pagoRepository.sumarPorMetodo(Pago.EstadoPago.CONFIRMADO, ini, fin)) {
            metodos.add(new Reporte.Fila(fila[0].toString(), 0, (BigDecimal) fila[1]));
        }
        r.setIngresosPorMetodo(metodos);

        // RF-12.4 membresias vencidas en el periodo y proximas a vencer
        r.setVencidas(membresiaService.vencidasEntre(desde, hasta));
        r.setProximasAVencer(membresiaService.proximasAVencer());

        // RF-12.5 productos vendidos
        List<Reporte.Fila> productos = new ArrayList<>();
        for (Object[] fila : detallePedidoRepository.productosVendidos(Pedido.EstadoPedido.CANCELADO, ini, fin)) {
            productos.add(new Reporte.Fila((String) fila[0], ((Number) fila[1]).longValue(), (BigDecimal) fila[2]));
        }
        r.setProductosVendidos(productos);

        // RF-12.6 reservas y participacion
        List<Reporte.Participacion> participacion = new ArrayList<>();
        for (Clase c : claseRepository.findByFechaBetweenOrderByFechaAscHoraInicioAsc(desde, hasta)) {
            if (c.getEstado() == Clase.EstadoClase.CANCELADA) continue;
            long reservas = c.getReservas().stream().filter(Reserva::ocupaCupo).count();
            long asistieron = c.getReservas().stream()
                    .filter(x -> x.getEstado() == Reserva.EstadoReserva.ASISTIO).count();
            participacion.add(new Reporte.Participacion(c, reservas, asistieron));
        }
        r.setParticipacion(participacion);
        return r;
    }
}
