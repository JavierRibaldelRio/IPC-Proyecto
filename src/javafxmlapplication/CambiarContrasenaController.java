package javafxmlapplication;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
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
 * Cambiar contraseña (ventana modal, desde Mis datos). Mismo esquema que el resto de formularios (sesión 5)
 * y modales (sesión 6): la ventana NO cambia nada; quien la abrió pregunta isAceptado() y getContrasena().
 * Cada usuario solo puede cambiar SU contraseña, y para ello tiene que escribir la actual
 * (ni siquiera un administrador puede cambiar la de otro).
 */
public class CambiarContrasenaController implements Initializable {

    @FXML private Label actualError, nuevaError, repetirError;
    @FXML private PasswordField actualField, nuevaField, repetirField;
    @FXML private Button cambiarButton;

    private Usuario usuario;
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

        // 3) "Cambiar" solo se habilita cuando todo es válido
        cambiarButton.disableProperty().bind(actualValida.and(nuevaValida).and(repetirValida).not());
    }

    /** Se llama después de cargar el FXML y antes de mostrar la ventana. */
    public void initData(Usuario usuario) {
        this.usuario = usuario;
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
     * Es static como DetalleOperacionController.abrir: quien la usa no tiene que cargar el FXML.
     */
    public static String abrir(Usuario usuario, Node propietario) throws IOException {
        FXMLLoader loader = new FXMLLoader(CambiarContrasenaController.class.getResource("CambiarContrasena.fxml"));
        Parent root = loader.load();
        CambiarContrasenaController controlador = loader.getController();
        controlador.initData(usuario);
        Utils.crearModal(root, "Cambiar contraseña", propietario).showAndWait();
        return controlador.isAceptado() ? controlador.getContrasena() : null;
    }
}
