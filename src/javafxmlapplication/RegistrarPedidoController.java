package javafxmlapplication;

import java.net.URL;
import java.util.ResourceBundle;
import javafx.beans.property.BooleanProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import modelo.Empresa;
import modelo.Externo;
import modelo.Producto;

/**
 * B10 - Registrar un pedido a un proveedor (T13), ventana modal.
 * Al aceptarlo, quien la abrió llama a Empresa.registrarPedido(): suma el stock y crea el pago pendiente.
 */
public class RegistrarPedidoController implements Initializable {

    @FXML private ComboBox<Externo> proveedorCombo;
    @FXML private ComboBox<Producto> productoCombo;
    @FXML private TextField cantidadField, importeField;
    @FXML private Label proveedorError, stockLabel, cantidadError, importeError;
    @FXML private Button registrarButton;

    private boolean aceptado = false;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        BooleanProperty cantidadValida = Utils.validoSi(cantidadField, texto -> Empresa.esEnteroPositivo(texto));
        BooleanProperty importeValido = Utils.validoSi(importeField, texto -> Empresa.esEnteroPositivo(texto));
        Utils.validarAlPerderFoco(cantidadField, cantidadError, cantidadValida);
        Utils.validarAlPerderFoco(importeField, importeError, importeValido);
        Utils.validarAlPerderFoco(proveedorCombo, proveedorError, proveedorCombo.valueProperty().isNotNull());

        // al elegir el producto se ve su stock y su umbral, para decidir cuánto pedir
        productoCombo.valueProperty().addListener((obs, antes, ahora) -> stockLabel.setText(ahora == null ? ""
                : "Stock: " + ahora.getStock() + " · umbral: " + ahora.getUmbral()));

        // Registrar solo cuando hay proveedor, producto, y cantidad e importe correctos
        registrarButton.disableProperty().bind(
            proveedorCombo.valueProperty().isNull()
                .or(productoCombo.valueProperty().isNull())
                .or(cantidadValida.not())
                .or(importeValido.not()));
    }

    public void initData(Empresa empresa) {
        proveedorCombo.setItems(empresa.getProveedores());
        productoCombo.setItems(empresa.getProductos());
    }

    public boolean isAceptado() { return aceptado; }
    public Externo getProveedor() { return proveedorCombo.getValue(); }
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
