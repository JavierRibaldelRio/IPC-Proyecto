package javafxmlapplication;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import modelo.Empresa;
import modelo.Usuario;

/** B1 - Inicio de sesión (T2) y acceso al registro de un nuevo trabajador (T1). */
public class LoginController implements Initializable {

    @FXML private TextField usuarioField;
    @FXML private PasswordField contrasenaField;      // un TextField que muestra puntos en vez de letras
    @FXML private Button inicioButton;
    @FXML private Label avisoLabel;                   // error (credenciales) o éxito (registro), en rojo o en verde

    private Empresa empresa;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // "Inicio" solo se habilita si los dos campos tienen algo escrito (binding, sesión 6)
        inicioButton.disableProperty().bind(
            usuarioField.textProperty().isEmpty().or(contrasenaField.textProperty().isEmpty()));

        // en cuanto el usuario vuelve a escribir, quitamos el mensaje
        usuarioField.textProperty().addListener((obs, antes, ahora) -> avisoLabel.setVisible(false));
        contrasenaField.textProperty().addListener((obs, antes, ahora) -> avisoLabel.setVisible(false));
        // si el mensaje no se ve, que tampoco ocupe sitio (managed enlazado a visible, sesión 4)
        avisoLabel.managedProperty().bind(avisoLabel.visibleProperty());

        // SOLO PARA PROBAR: el administrador de prueba ya viene escrito, así se entra con un clic en "Inicio".
        // NO iría en la versión final (basta con borrar estas dos líneas).
        usuarioField.setText("12345678Z");
        contrasenaField.setText("1234");
    }

    /** Muestra el mensaje en rojo (error) o en verde (éxito): cambia la clase CSS (sesión 9). */
    private void mostrarAviso(String texto, boolean esError) {
        avisoLabel.setText(texto);
        avisoLabel.getStyleClass().removeAll("error", "exito");
        avisoLabel.getStyleClass().add(esError ? "error" : "exito");
        avisoLabel.setVisible(true);
    }

    /** Confirma en verde lo que se acaba de hacer. Lo usa JavaFXMLApplication al volver de cerrar la sesión. */
    public void confirmar(String texto) {
        mostrarAviso(texto, false);
    }

    /** Lo llama JavaFXMLApplication después de cargar el FXML (paso de parámetros, sesión 6). */
    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
    }

    @FXML
    private void handleInicio(ActionEvent event) throws IOException {
        Usuario usuario = empresa.iniciarSesion(usuarioField.getText().trim(), contrasenaField.getText());
        if (usuario == null) {
            contrasenaField.clear();                  // OJO: antes de mostrar el error, porque al cambiar
            contrasenaField.requestFocus();           // el texto el listener de initialize() lo oculta
            mostrarAviso("Usuario o contraseña incorrectos.", true);   // no entramos
        } else {
            JavaFXMLApplication.mostrarPrincipal();   // cambia la raíz de la escena por la ventana principal
        }
    }

    /** B2 - Abre el formulario de registro como ventana modal y espera a que se cierre (sesión 6). */
    @FXML
    private void handleRegistrar(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("RegistroUsuario.fxml"));
        Parent root = loader.load();
        RegistroUsuarioController controlador = loader.getController();
        controlador.initData(empresa);

        Utils.crearModal(root, "Registrar nuevo usuario", usuarioField).showAndWait();

        if (controlador.isAceptado()) {               // solo si pulsó "Registrar"
            Usuario nuevo = controlador.getUsuario();
            empresa.registrarUsuario(nuevo);
            usuarioField.setText(nuevo.getDni());
            contrasenaField.clear();
            contrasenaField.requestFocus();
            mostrarAviso("Usuario registrado. Escriba su contraseña para entrar.", false);
        }
    }
}
