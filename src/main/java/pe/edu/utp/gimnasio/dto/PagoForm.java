package pe.edu.utp.gimnasio.dto;

import jakarta.validation.constraints.*;
import pe.edu.utp.gimnasio.model.*;

import java.math.BigDecimal;

/** Registro de un pago de membresia o de pedido (RF-05). */
public class PagoForm {

    private Long membresiaId;

    private Long pedidoId;

    @NotNull(message = "Indica el monto")
    @DecimalMin(value = "0.10", message = "El monto minimo es S/ 0.10")
    private BigDecimal monto;

    @NotNull(message = "Selecciona el metodo de pago")
    private Pago.MetodoPago metodoPago;

    /** true = confirmado al registrar; false = queda pendiente de verificacion. */
    private boolean confirmado = true;

    @Size(max = 60, message = "Maximo 60 caracteres")
    private String referenciaOperacion;

    public Long getMembresiaId() { return membresiaId; }
    public void setMembresiaId(Long membresiaId) { this.membresiaId = membresiaId; }

    public Long getPedidoId() { return pedidoId; }
    public void setPedidoId(Long pedidoId) { this.pedidoId = pedidoId; }

    public BigDecimal getMonto() { return monto; }
    public void setMonto(BigDecimal monto) { this.monto = monto; }

    public Pago.MetodoPago getMetodoPago() { return metodoPago; }
    public void setMetodoPago(Pago.MetodoPago metodoPago) { this.metodoPago = metodoPago; }

    public boolean isConfirmado() { return confirmado; }
    public void setConfirmado(boolean confirmado) { this.confirmado = confirmado; }

    public String getReferenciaOperacion() { return referenciaOperacion; }
    public void setReferenciaOperacion(String referenciaOperacion) { this.referenciaOperacion = referenciaOperacion; }

}
