package javafxmlapplication;

import java.net.URL;
import java.util.ResourceBundle;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import java.time.LocalDate;
import javafx.beans.binding.BooleanBinding;
import modelo.Empresa;
import modelo.Externo;
import modelo.Producto;

/**
 * B6 - Registrar una venta (T2), ventana modal.
 * Restricciones: el cliente debe existir (se elige de la lista), cantidad e importe enteros positivos,
 * y la cantidad no puede superar el stock: en ese caso se avisa con "¡Supera Stock!" en rojo.
 */
public class RegistrarVentaController implements Initializable {

    @FXML private ComboBox<Externo> clienteCombo;
    @FXML private ComboBox<Producto> productoCombo;
    @FXML private TextField cantidadField, importeField;
    @FXML private Label stockLabel, clienteError, cantidadError, importeError, resumenLabel;
    @FXML private Button registrarButton;

    // la cantidad es correcta si es un entero > 0 Y no supera el stock del producto elegido.
    // Depende de DOS controles (campo y ComboBox), así que se recalcula desde los listeners de ambos.
    private final BooleanProperty cantidadValida = new SimpleBooleanProperty(false);
    private boolean aceptado = false;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        cantidadField.textProperty().addListener((obs, antes, ahora) -> comprobarCantidad());
        productoCombo.valueProperty().addListener((obs, antes, ahora) -> {
            stockLabel.setText(ahora == null ? "" : "Disponibles: " + ahora.getStock() + " unidades");
            comprobarCantidad();
        });
        // al salir del campo, si la cantidad no vale, se muestra por qué (mismo patrón que Utils, sesión 5)
        Utils.validarAlPerderFoco(cantidadField, cantidadError, cantidadValida);

        BooleanProperty importeValido = Utils.validoSi(importeField, texto -> Empresa.esEnteroPositivo(texto));
        Utils.validarAlPerderFoco(importeField, importeError, importeValido);

        // el ComboBox también avisa si se sale de él sin elegir (Utils acepta cualquier Control)
        Utils.validarAlPerderFoco(clienteCombo, clienteError, clienteCombo.valueProperty().isNotNull());

        BooleanBinding todoValido = clienteCombo.valueProperty().isNotNull()
                .and(productoCombo.valueProperty().isNotNull())
                .and(cantidadValida)
                .and(importeValido);
        registrarButton.disableProperty().bind(todoValido.not());

        // debajo del formulario se explica qué va a pasar exactamente al pulsar Registrar
        todoValido.addListener((obs, antes, ahora) -> actualizarResumen(ahora));
        importeField.textProperty().addListener((obs, antes, ahora) -> actualizarResumen(todoValido.get()));
        cantidadField.textProperty().addListener((obs, antes, ahora) -> actualizarResumen(todoValido.get()));
    }

    private void actualizarResumen(boolean valido) {
        if (!valido) {
            resumenLabel.setText("Al registrar la venta se descuenta el stock y se genera un cobro pendiente a "
                    + Empresa.DIAS_VENCIMIENTO + " días.");
            return;
        }
        Producto producto = productoCombo.getValue();
        LocalDate vence = LocalDate.now().plusDays(Empresa.DIAS_VENCIMIENTO);
        resumenLabel.setText("Quedarán " + (producto.getStock() - getCantidad()) + " unidades de " + producto
                + ". Se generará un cobro pendiente de " + Utils.euros(getImporte())
                + " que vence el " + vence.format(Utils.FORMATO_FECHA) + ".");
    }

    private void comprobarCantidad() {
        String texto = cantidadField.getText();
        Producto producto = productoCombo.getValue();
        if (!Empresa.esEnteroPositivo(texto)) {
            cantidadError.setText("Entero mayor que 0");
            cantidadValida.set(false);
        } else if (producto == null) {                        // sin producto no se sabe el stock
            cantidadError.setText("Elija antes el producto");
            cantidadValida.set(false);
        } else if (Integer.parseInt(texto.trim()) > producto.getStock()) {
            cantidadError.setText("¡Supera Stock!");
            cantidadValida.set(false);
            // este aviso es importante: se enseña en cuanto se escribe, sin esperar a salir del campo
            Utils.marcarError(cantidadField, cantidadError, true);
        } else {
            cantidadValida.set(true);
        }
    }

    public void initData(Empresa empresa) {
        clienteCombo.setItems(empresa.getClientes());
        productoCombo.setItems(empresa.getProductos());
    }

    public boolean isAceptado() { return aceptado; }
    public Externo getCliente() { return clienteCombo.getValue(); }
    public Producto getProducto() { return productoCombo.getValue(); }
    public int getCantidad() { return Integer.parseInt(cantidadField.getText().trim()); }
    public int getImporte() { return Integer.parseInt(importeField.getText().trim()); }

    @FXML
    private void handleRegistrar(ActionEvent event) {
        aceptado = true;
        Utils.cerrarVentana(registrarButton);
    }

    @FXML
    private void handleCancelar(ActionEvent event) {
        Utils.cerrarVentana(registrarButton);
    }
}
