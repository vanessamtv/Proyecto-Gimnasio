package pe.edu.utp.gimnasio.dto;

import pe.edu.utp.gimnasio.model.Clase;
import pe.edu.utp.gimnasio.model.Membresia;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/** Datos del modulo de reportes (RF-12). Clases con getters para usarlas en Thymeleaf y en el PDF. */
public class Reporte {

    /** Fila generica: etiqueta, cantidad y monto (ingresos por metodo, productos vendidos, asistencias por dia). */
    public static class Fila {
        private final String etiqueta;
        private final long cantidad;
        private final BigDecimal monto;

        public Fila(String etiqueta, long cantidad, BigDecimal monto) {
            this.etiqueta = etiqueta;
            this.cantidad = cantidad;
            this.monto = monto == null ? BigDecimal.ZERO : monto;
        }

        public String getEtiqueta() { return etiqueta; }
        public long getCantidad() { return cantidad; }
        public BigDecimal getMonto() { return monto; }
    }

    /** RF-12.6: reservas y participacion por clase. */
    public static class Participacion {
        private final Clase clase;
        private final long reservas;
        private final long asistieron;

        public Participacion(Clase clase, long reservas, long asistieron) {
            this.clase = clase;
            this.reservas = reservas;
            this.asistieron = asistieron;
        }

        public Clase getClase() { return clase; }
        public long getReservas() { return reservas; }
        public long getAsistieron() { return asistieron; }

        /** Ocupacion = reservas / capacidad. */
        public int getOcupacion() {
            return (int) Math.round(100.0 * reservas / Math.max(clase.getCapacidadMaxima(), 1));
        }
    }

    private LocalDate desde;
    private LocalDate hasta;
    private long clientesActivos;
    private long clientesNuevos;
    private long asistencias;
    private List<Fila> asistenciasPorDia;
    private BigDecimal ingresosMembresias = BigDecimal.ZERO;
    private BigDecimal ingresosTienda = BigDecimal.ZERO;
    private List<Fila> ingresosPorMetodo;
    private List<Membresia> vencidas;
    private List<Membresia> proximasAVencer;
    private List<Fila> productosVendidos;
    private List<Participacion> participacion;

    public BigDecimal getIngresosTotales() {
        return ingresosMembresias.add(ingresosTienda);
    }

    public BigDecimal getPromedioAsistenciaDiaria() {
        long dias = Math.max(java.time.temporal.ChronoUnit.DAYS.between(desde, hasta) + 1, 1);
        return BigDecimal.valueOf(asistencias).divide(BigDecimal.valueOf(dias), 1, RoundingMode.HALF_UP);
    }

    public LocalDate getDesde() { return desde; }
    public void setDesde(LocalDate desde) { this.desde = desde; }
    public LocalDate getHasta() { return hasta; }
    public void setHasta(LocalDate hasta) { this.hasta = hasta; }
    public long getClientesActivos() { return clientesActivos; }
    public void setClientesActivos(long clientesActivos) { this.clientesActivos = clientesActivos; }
    public long getClientesNuevos() { return clientesNuevos; }
    public void setClientesNuevos(long clientesNuevos) { this.clientesNuevos = clientesNuevos; }
    public long getAsistencias() { return asistencias; }
    public void setAsistencias(long asistencias) { this.asistencias = asistencias; }
    public List<Fila> getAsistenciasPorDia() { return asistenciasPorDia; }
    public void setAsistenciasPorDia(List<Fila> asistenciasPorDia) { this.asistenciasPorDia = asistenciasPorDia; }
    public BigDecimal getIngresosMembresias() { return ingresosMembresias; }
    public void setIngresosMembresias(BigDecimal v) { this.ingresosMembresias = v == null ? BigDecimal.ZERO : v; }
    public BigDecimal getIngresosTienda() { return ingresosTienda; }
    public void setIngresosTienda(BigDecimal v) { this.ingresosTienda = v == null ? BigDecimal.ZERO : v; }
    public List<Fila> getIngresosPorMetodo() { return ingresosPorMetodo; }
    public void setIngresosPorMetodo(List<Fila> ingresosPorMetodo) { this.ingresosPorMetodo = ingresosPorMetodo; }
    public List<Membresia> getVencidas() { return vencidas; }
    public void setVencidas(List<Membresia> vencidas) { this.vencidas = vencidas; }
    public List<Membresia> getProximasAVencer() { return proximasAVencer; }
    public void setProximasAVencer(List<Membresia> proximasAVencer) { this.proximasAVencer = proximasAVencer; }
    public List<Fila> getProductosVendidos() { return productosVendidos; }
    public void setProductosVendidos(List<Fila> productosVendidos) { this.productosVendidos = productosVendidos; }
    public List<Participacion> getParticipacion() { return participacion; }
    public void setParticipacion(List<Participacion> participacion) { this.participacion = participacion; }
}
