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
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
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

    @FXML private ImageView iconoView;
    @FXML private Label tituloLabel, subtituloLabel, fechaLabel, externoTitulo, externoLabel, productoLabel, cantidadLabel,
                        importeLabel, vencimientoLabel, estadoLabel, fechaRealizacionTitulo, fechaError;
    @FXML private CheckBox realizadoCheck;
    @FXML private DatePicker fechaPicker;
    @FXML private Button cancelarButton, finalizarButton;

    private Operacion operacion;
    private boolean aceptado = false;
    private final BooleanProperty fechaValida = new SimpleBooleanProperty(false);

    /**
     * Abre la ventana para una operación y, si el usuario pulsa Finalizar, registra el cobro/pago.
     * Es static porque la usan varias vistas (Ventas, Tesorería...) y así no se repite el código.
     * Devuelve true si se ha registrado: la ficha de externo lo usa para confirmarlo en su propia ventana.
     */
    public static boolean abrir(Empresa empresa, Operacion operacion, Node propietario) throws IOException {
        FXMLLoader loader = new FXMLLoader(DetalleOperacionController.class.getResource("DetalleOperacion.fxml"));
        Parent root = loader.load();
        DetalleOperacionController controlador = loader.getController();
        controlador.initData(operacion);

        Utils.crearModal(root, operacion.isVenta() ? "Venta" : "Compra", propietario).showAndWait();

        if (controlador.isAceptado()) {
            empresa.marcarRealizada(operacion, controlador.getFecha());
            Utils.avisar((operacion.isVenta() ? "Cobro registrado" : "Pago registrado"),
                    Utils.euros(operacion.getImporte()) + "  ·  " + operacion.getExterno()
                    + "  ·  " + controlador.getFecha().format(Utils.FORMATO_FECHA));
        }
        return controlador.isAceptado();
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // la fecha solo se puede tocar con la casilla marcada (binding, sesión 4)
        fechaPicker.disableProperty().bind(realizadoCheck.selectedProperty().not());

        // la fecha de cobro/pago va de la fecha de la operación a hoy: ni antes de la venta/compra ni en el futuro.
        // En el calendario solo se pueden pulsar esos días; la comprobación de abajo queda como red de seguridad.
        Utils.limitarFechas(fechaPicker, () -> operacion == null ? null : operacion.getFecha(), () -> LocalDate.now());

        // la fecha es válida si está entre la fecha de la operación y hoy
        fechaPicker.valueProperty().addListener((obs, antes, ahora) -> {
            boolean valida = ahora != null
                          && !ahora.isBefore(operacion.getFecha())
                          && !ahora.isAfter(LocalDate.now());
            fechaValida.set(valida);
            Utils.marcarError(fechaPicker, fechaError, !valida);   // mensaje + borde rojo (sesión 9)
        });
        fechaError.setVisible(false);
    }

    public void initData(Operacion operacion) {
        this.operacion = operacion;
        boolean venta = operacion.isVenta();

        tituloLabel.setText(venta ? "Venta" : "Compra");
        subtituloLabel.setText(venta ? "Detalle de la venta y registro de su cobro."
                                     : "Detalle de la compra y registro de su pago.");
        iconoView.setImage(new Image(getClass().getResourceAsStream(
                venta ? "iconos/cobro-teal.png" : "iconos/pago-teal.png")));
        externoTitulo.setText(venta ? "Cliente:" : "Proveedor:");
        fechaLabel.setText(operacion.getFecha().format(Utils.FORMATO_FECHA));
        externoLabel.setText(operacion.getExterno().getNombre() + "  (" + (venta ? "NIF " : "CIF ")
                + operacion.getExterno().getNif() + ")");
        productoLabel.setText(operacion.getProducto().getNombre());
        cantidadLabel.setText(String.valueOf(operacion.getCantidad()));
        importeLabel.setText(Utils.euros(operacion.getImporte()));
        vencimientoLabel.setText(operacion.getVencimiento().format(Utils.FORMATO_FECHA));
        // el estado como etiqueta de color; si está pendiente y ya ha vencido, se dice
        boolean vencida = operacion.estaVencida(LocalDate.now());
        estadoLabel.setText(vencida ? "Pendiente · vencida" : operacion.getEstado());
        estadoLabel.getStyleClass().add(operacion.isRealizada() ? "realizada" : vencida ? "vencida" : "pendiente");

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
            subtituloLabel.setText((venta ? "Cobrada el " : "Pagada el ")
                    + operacion.getFechaRealizacion().format(Utils.FORMATO_FECHA) + ". No se puede modificar.");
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
