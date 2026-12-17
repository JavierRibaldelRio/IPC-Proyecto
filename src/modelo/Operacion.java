package modelo;

import java.time.LocalDate;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Una venta (a un cliente) o una compra/pedido (a un proveedor), junto con su cobro o su pago.
 *
 * Cada venta tiene exactamente un cobro y cada compra exactamente un pago, así que el cobro/pago
 * no es una clase aparte: es el ESTADO de la operación (Pendiente -> Cobrada / Pagada).
 * Así una misma lista de operaciones sirve para Ventas, movimientos de Stock y Tesorería.
 *
 * El estado es una Property porque cambia cuando se registra el cobro/pago, y la tabla
 * tiene que enterarse (sesión 7). El resto de datos no cambia una vez creada.
 */
public class Operacion {

    public static final String VENTA = "Venta";
    public static final String COMPRA = "Compra";

    public static final String PENDIENTE = "Pendiente";
    public static final String COBRADA = "Cobrada";       // venta cobrada
    public static final String PAGADA = "Pagada";         // compra pagada

    public static final int DIAS_AVISO = 10;              // "las que estén a 10 días de vencer"

    private final String tipo;                // VENTA o COMPRA
    private final LocalDate fecha;
    private final Externo externo;            // el cliente (venta) o el proveedor (compra)
    private final Producto producto;
    private final int cantidad;
    private final int importe;                // en euros, entero positivo (restricción de B6)
    private final LocalDate vencimiento;      // fecha límite del cobro/pago
    private final StringProperty estado = new SimpleStringProperty(PENDIENTE);
    private LocalDate fechaRealizacion;       // fecha del cobro/pago; null mientras está pendiente

    public Operacion(String tipo, LocalDate fecha, Externo externo, Producto producto,
                     int cantidad, int importe, LocalDate vencimiento) {
        this.tipo = tipo;
        this.fecha = fecha;
        this.externo = externo;
        this.producto = producto;
        this.cantidad = cantidad;
        this.importe = importe;
        this.vencimiento = vencimiento;
    }

    public String getTipo() { return tipo; }
    public LocalDate getFecha() { return fecha; }
    public Externo getExterno() { return externo; }
    public Producto getProducto() { return producto; }
    public int getCantidad() { return cantidad; }
    public int getImporte() { return importe; }
    public LocalDate getVencimiento() { return vencimiento; }
    public LocalDate getFechaRealizacion() { return fechaRealizacion; }

    public StringProperty estadoProperty() { return estado; }
    public String getEstado() { return estado.get(); }

    public boolean isVenta() {
        return tipo.equals(VENTA);
    }

    /** ¿Ya se ha cobrado (venta) o pagado (compra)? */
    public boolean isRealizada() {
        return !getEstado().equals(PENDIENTE);
    }

    /**
     * Registra el cobro o el pago. No es public: solo lo llama Empresa (y DatosIO al leer un fichero),
     * que es quien comprueba las reglas y apunta que hay cambios sin guardar.
     */
    void realizar(LocalDate fechaRealizacion) {
        this.fechaRealizacion = fechaRealizacion;        // primero la fecha: al cambiar el estado avisa a la tabla
        estado.set(isVenta() ? COBRADA : PAGADA);
    }

    /** Pendiente y con la fecha de vencimiento ya pasada. */
    public boolean estaVencida(LocalDate hoy) {
        return !isRealizada() && hoy.isAfter(vencimiento);
    }

    /** Pendiente, todavía no vencida, pero vence en DIAS_AVISO días o menos. */
    public boolean vencePronto(LocalDate hoy) {
        return !isRealizada() && !estaVencida(hoy) && !vencimiento.isAfter(hoy.plusDays(DIAS_AVISO));
    }
}
