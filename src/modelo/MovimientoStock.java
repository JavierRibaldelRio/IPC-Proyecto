package modelo;

import java.time.LocalDate;

/**
 * Una fila de la tabla "evolución del stock" de un producto (T12): una operación, cuántas unidades
 * entraron o salieron y el stock que quedó después. No se guarda en el fichero: lo calcula
 * Empresa.evolucionStock() cada vez que se abre el detalle del producto.
 * Solo tiene getters: la tabla los lee con PropertyValueFactory (sesión 7).
 */
public class MovimientoStock {

    private final Operacion operacion;
    private final int cambio;             // + entrada (compra), - salida (venta)
    private final int stockResultante;

    public MovimientoStock(Operacion operacion, int cambio, int stockResultante) {
        this.operacion = operacion;
        this.cambio = cambio;
        this.stockResultante = stockResultante;
    }

    public LocalDate getFecha() { return operacion.getFecha(); }
    public String getTipo() { return operacion.getTipo(); }
    public Externo getExterno() { return operacion.getExterno(); }
    public int getCambio() { return cambio; }
    public int getStockResultante() { return stockResultante; }
}
