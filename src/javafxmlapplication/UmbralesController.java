package javafxmlapplication;

import java.util.ArrayList;
import java.util.List;
import javafx.beans.binding.BooleanExpression;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import modelo.Empresa;
import modelo.Producto;

/**
 * B9 - Consultar (T14) y fijar (T15) el umbral mínimo de stock de cada producto (ventana modal).
 * Las filas se crean por código, una por producto: así sirve para cualquier catálogo.
 * Restricción: los umbrales son números enteros no negativos.
 */
public class UmbralesController {

    @FXML private GridPane umbralesGrid;
    @FXML private Button guardarButton;

    private final List<TextField> campos = new ArrayList<>();   // uno por producto, en el mismo orden
    private boolean aceptado = false;

    /** Se llama después de cargar el FXML y antes de mostrar la ventana. */
    public void initData(List<Producto> productos) {
        BooleanExpression todoValido = new SimpleBooleanProperty(true);
        int fila = 0;
        for (Producto p : productos) {
            Label nombre = new Label(p.getNombre());
            nombre.getStyleClass().add("dato");
            Label stock = new Label("stock actual: " + p.getStock());
            stock.getStyleClass().add("nota");
            TextField campo = new TextField(String.valueOf(p.getUmbral()));
            campo.setPrefColumnCount(6);
            Label error = new Label("Número entero ≥ 0");
            error.getStyleClass().add("error");

            // misma validación que en los formularios (sesión 5)
            BooleanProperty valido = Utils.validoSi(campo, texto -> Empresa.esEnteroNoNegativo(texto));
            Utils.validarAlPerderFoco(campo, error, valido);
            todoValido = todoValido.and(valido);                 // Guardar: todos los campos válidos

            // GridPane.add(nodo, columna, fila)
            umbralesGrid.add(nombre, 0, fila);
            umbralesGrid.add(stock, 1, fila);
            umbralesGrid.add(campo, 2, fila);
            umbralesGrid.add(error, 3, fila);
            campos.add(campo);
            fila++;
        }
        guardarButton.disableProperty().bind(todoValido.not());
    }

    public boolean isAceptado() { return aceptado; }

    /** Los umbrales escritos, en el mismo orden que la lista de productos recibida. */
    public List<Integer> getUmbrales() {
        List<Integer> umbrales = new ArrayList<>();
        for (TextField campo : campos) {
            umbrales.add(Integer.parseInt(campo.getText().trim()));
        }
        return umbrales;
    }

    @FXML
    private void handleGuardar(ActionEvent event) {
        aceptado = true;
        Utils.cerrarVentana(guardarButton);
    }

    @FXML
    private void handleCancelar(ActionEvent event) {
        Utils.cerrarVentana(guardarButton);
    }
}
