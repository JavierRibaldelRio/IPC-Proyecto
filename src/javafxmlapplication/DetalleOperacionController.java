package javafxmlapplication;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import modelo.Empresa;
import modelo.Operacion;

/**
 * B7/B16 (venta + cobro) y B15/B17 (compra + pago), ventana modal (T6, T7, T19, T21).
 * Muestra la operación en solo lectura y permite registrar su cobro o su pago:
 *   - la fecha solo se puede elegir al marcar "Cobro/Pago realizado";
 *   - la fecha debe estar entre la fecha de la operación y hoy;
 *   - si ya estaba cobrada/pagada, todo queda bloqueado (solo se aplica a pendientes).
 */
public class DetalleOperacionController implements Initializable {

    @FXML private Label tituloLabel, fechaLabel, externoTitulo, externoLabel, productoLabel, cantidadLabel,
                        importeLabel, vencimientoLabel, estadoLabel, fechaRealizacionTitulo, fechaError;
    @FXML private CheckBox realizadoCheck;
    @FXML private DatePicker fechaPicker;
    @FXML private Button cancelarButton, finalizarButton;

    private Operacion operacion;
    private boolean aceptado = false;
    private final BooleanProperty fechaValida = new SimpleBooleanProperty(false);

    /**
     * Abre la ventana para una operación y, si el usuario pulsa Finalizar, registra el cobro/pago.
     * Es static porque la usan dos vistas (Ventas y Tesorería) y así no se repite el código.
     */
    public static void abrir(Empresa empresa, Operacion operacion, Node propietario) throws IOException {
        FXMLLoader loader = new FXMLLoader(DetalleOperacionController.class.getResource("DetalleOperacion.fxml"));
        Parent root = loader.load();
        DetalleOperacionController controlador = loader.getController();
        controlador.initData(operacion);

        Utils.crearModal(root, operacion.isVenta() ? "Venta" : "Compra", propietario).showAndWait();

        if (controlador.isAceptado()) {
            empresa.marcarRealizada(operacion, controlador.getFecha());
        }
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // la fecha solo se puede tocar con la casilla marcada (binding, sesión 4)
        fechaPicker.disableProperty().bind(realizadoCheck.selectedProperty().not());

        // la fecha es válida si está entre la fecha de la operación y hoy
        fechaPicker.valueProperty().addListener((obs, antes, ahora) -> {
            boolean valida = ahora != null
                          && !ahora.isBefore(operacion.getFecha())
                          && !ahora.isAfter(LocalDate.now());
            fechaValida.set(valida);
            fechaError.setVisible(!valida);
        });
        fechaError.setVisible(false);
    }

    public void initData(Operacion operacion) {
        this.operacion = operacion;
        boolean venta = operacion.isVenta();

        tituloLabel.setText(venta ? "Venta" : "Compra");
        externoTitulo.setText(venta ? "Cliente:" : "Proveedor:");
        fechaLabel.setText(operacion.getFecha().format(Utils.FORMATO_FECHA));
        externoLabel.setText(operacion.getExterno().getNombre() + "  (NIF " + operacion.getExterno().getNif() + ")");
        productoLabel.setText(operacion.getProducto().getNombre());
        cantidadLabel.setText(String.valueOf(operacion.getCantidad()));
        importeLabel.setText(operacion.getImporte() + " €");
        vencimientoLabel.setText(operacion.getVencimiento().format(Utils.FORMATO_FECHA));
        estadoLabel.setText(operacion.getEstado());

        realizadoCheck.setText(venta ? "Cobro realizado" : "Pago realizado");
        fechaRealizacionTitulo.setText(venta ? "Fecha de cobro:" : "Fecha de pago:");
        fechaError.setText(venta ? "Entre la fecha de la venta y hoy" : "Entre la fecha de la compra y hoy");

        if (operacion.isRealizada()) {
            // ya cobrada/pagada: se muestra, pero no se puede cambiar nada
            realizadoCheck.setSelected(true);
            realizadoCheck.setDisable(true);
            fechaPicker.setValue(operacion.getFechaRealizacion());
            fechaPicker.disableProperty().unbind();           // quitamos el binding de initialize()
            fechaPicker.setDisable(true);
            finalizarButton.setVisible(false);
            finalizarButton.setManaged(false);                // que no ocupe sitio: Cerrar queda a la derecha
            cancelarButton.setText("Cerrar");
        } else {
            fechaPicker.setValue(LocalDate.now());                    // propuesta: hoy
            // Finalizar: casilla marcada y fecha correcta
            finalizarButton.disableProperty().bind(realizadoCheck.selectedProperty().not().or(fechaValida.not()));
        }
    }

    public boolean isAceptado() { return aceptado; }
    public LocalDate getFecha() { return fechaPicker.getValue(); }

    @FXML
    private void handleFinalizar(ActionEvent event) {
        aceptado = true;
        Utils.cerrarVentana(finalizarButton);
    }

    @FXML
    private void handleCancelar(ActionEvent event) {
        Utils.cerrarVentana(finalizarButton);
    }
}
