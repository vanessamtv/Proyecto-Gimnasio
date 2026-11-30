package pe.edu.utp.gimnasio.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/** Respuestas y peticiones JSON de la API REST (/api/**). */
public final class ApiDtos {

    private ApiDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "El correo es obligatorio") String correo,
            @NotBlank(message = "La contrasena es obligatoria") String password) {
    }

    public record LoginResponse(String token, String tipo, long expiraEnSegundos, String correo, String rol) {
    }

    public record ResumenDashboard(long clientesActivos, long membresiasActivas, long asistenciasHoy,
                                   long entrenandoAhora, long pagosPendientes, long pedidosPendientes,
                                   long clasesHoy, long stockBajo) {
    }

    public record AsistenciaResumen(Long id, LocalDate fecha, LocalTime horaEntrada, LocalTime horaSalida,
                                    long minutos) {
    }

    public record ClaseResumen(Long id, String nombre, String entrenador, LocalDate fecha, LocalTime horaInicio,
                               LocalTime horaFin, int capacidad, long cuposDisponibles) {
    }

    public record ProductoResumen(Long id, String nombre, String categoria, BigDecimal precio, int stock) {
    }

    public record ReservaResumen(Long id, Long claseId, String clase, LocalDate fecha, LocalTime horaInicio, String estado) {
    }
}
