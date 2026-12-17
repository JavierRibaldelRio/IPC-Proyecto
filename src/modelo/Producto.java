package modelo;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;

/**
 * Un producto del catálogo (fijo) con su stock y su umbral mínimo.
 * stock y umbral son Properties: cambian con las ventas, los pedidos y la ventana de umbrales,
 * y la vista de Stock y los Avisos tienen que enterarse (sesión 4).
 */
public class Producto {

    private final int id;
    private final String nombre;
    private final IntegerProperty stock = new SimpleIntegerProperty();
    private final IntegerProperty umbral = new SimpleIntegerProperty();

    public Producto(int id, String nombre, int stock, int umbral) {
        this.id = id;
        this.nombre = nombre;
        this.stock.set(stock);
        this.umbral.set(umbral);
    }

    public int getId() { return id; }
    public String getNombre() { return nombre; }

    // Patrón de JavaFX para una propiedad: xxxProperty(), getXxx() y setXxx()
    public IntegerProperty stockProperty() { return stock; }
    public int getStock() { return stock.get(); }
    public void setStock(int stock) { this.stock.set(stock); }

    public IntegerProperty umbralProperty() { return umbral; }
    public int getUmbral() { return umbral.get(); }
    public void setUmbral(int umbral) { this.umbral.set(umbral); }

    /** B8/B22: el producto ha alcanzado o bajado de su umbral mínimo. */
    public boolean bajoUmbral() {
        return getStock() <= getUmbral();
    }

    @Override
    public String toString() {
        return nombre;
    }
}
