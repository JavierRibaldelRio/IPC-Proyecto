package javafxmlapplication;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import modelo.Usuario;

/**
 * Cambiar contraseña (ventana modal). Mismo esquema que el resto de formularios (sesión 5) y modales (sesión 6):
 * la ventana NO cambia nada; quien la abrió pregunta isAceptado() y getContrasena() al cerrarse.
 *   - Desde Mis datos, el propio usuario: tiene que escribir su contraseña actual.
 *   - Desde Gestión de usuarios, un administrador cambia la de otro: no la sabe, así que no se pide.
 */
public class CambiarContrasenaController implements Initializable {

    @FXML private Label subtituloLabel, actualTitulo, actualError, nuevaError, repetirError;
    @FXML private PasswordField actualField, nuevaField, repetirField;
    @FXML private Button cambiarButton;

    private Usuario usuario;
    private final BooleanProperty pedirActual = new SimpleBooleanProperty(true);
    private boolean aceptado = false;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // 1) Validez de cada campo, siempre al día (sesión 5)
        BooleanProperty actualValida = Utils.validoSi(actualField,
                texto -> usuario != null && texto.equals(usuario.getContrasena()));
        BooleanBinding nuevaValida = nuevaField.textProperty().length().greaterThanOrEqualTo(4);
        BooleanBinding repetirValida = repetirField.textProperty().isEqualTo(nuevaField.textProperty())
                                           .and(repetirField.textProperty().isNotEmpty());

        // 2) Cuándo se enseña cada error: al perder el foco
        Utils.validarAlPerderFoco(actualField, actualError, actualValida);
        Utils.validarAlPerderFoco(nuevaField, nuevaError, nuevaValida);
        Utils.validarAlPerderFoco(repetirField, repetirError, repetirValida);

        // 3) "Cambiar" solo se habilita cuando todo es válido (la actual, solo si se pide)
        cambiarButton.disableProperty().bind(
                pedirActual.and(actualValida.not()).or(nuevaValida.not()).or(repetirValida.not()));
    }

    /**
     * Se llama después de cargar el FXML y antes de mostrar la ventana.
     * pedirActual = false cuando es un administrador quien cambia la contraseña de otro usuario.
     */
    public void initData(Usuario usuario, boolean pedirActual) {
        this.usuario = usuario;
        this.pedirActual.set(pedirActual);
        // sin la contraseña actual, su fila no se ve ni ocupa sitio
        actualTitulo.setVisible(pedirActual);
        actualTitulo.setManaged(pedirActual);
        actualField.setVisible(pedirActual);
        actualField.setManaged(pedirActual);
        actualError.setManaged(pedirActual);
        if (!pedirActual) {
            subtituloLabel.setText("Nueva contraseña para " + usuario.getNombreCompleto() + ". Comuníquesela usted.");
        }
    }

    // lo que lee quien abrió la ventana cuando esta se cierra
    public boolean isAceptado() { return aceptado; }
    public String getContrasena() { return nuevaField.getText(); }

    @FXML
    private void handleCambiar(ActionEvent event) {
        aceptado = true;
        Utils.cerrarVentana(cambiarButton);
    }

    @FXML
    private void handleCancelar(ActionEvent event) {
        Utils.cerrarVentana(cambiarButton);           // aceptado sigue en false
    }

    /**
     * Abre la ventana y espera a que se cierre. Devuelve la contraseña nueva, o null si se canceló.
     * Es static para que la usen Mis datos y Gestión de usuarios sin repetir el código
     * (como DetalleOperacionController.abrir).
     */
    public static String abrir(Usuario usuario, boolean pedirActual, Node propietario) throws IOException {
        FXMLLoader loader = new FXMLLoader(CambiarContrasenaController.class.getResource("CambiarContrasena.fxml"));
        Parent root = loader.load();
        CambiarContrasenaController controlador = loader.getController();
        controlador.initData(usuario, pedirActual);
        Utils.crearModal(root, "Cambiar contraseña", propietario).showAndWait();
        return controlador.isAceptado() ? controlador.getContrasena() : null;
    }
}
