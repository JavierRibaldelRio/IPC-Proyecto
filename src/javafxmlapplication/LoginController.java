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
    @FXML private Label errorLabel;

    private Empresa empresa;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // "Inicio" solo se habilita si los dos campos tienen algo escrito (binding, sesión 6)
        inicioButton.disableProperty().bind(
            usuarioField.textProperty().isEmpty().or(contrasenaField.textProperty().isEmpty()));

        // en cuanto el usuario vuelve a escribir, quitamos el mensaje de error
        usuarioField.textProperty().addListener((obs, antes, ahora) -> errorLabel.setVisible(false));
        contrasenaField.textProperty().addListener((obs, antes, ahora) -> errorLabel.setVisible(false));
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
            errorLabel.setVisible(true);              // credenciales incorrectas: avisamos y no entramos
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
            Utils.mostrarInfo("Registro completado",
                "Usuario registrado. Ya puede iniciar sesión con su DNI/NIE o su email.");
        }
    }
}
