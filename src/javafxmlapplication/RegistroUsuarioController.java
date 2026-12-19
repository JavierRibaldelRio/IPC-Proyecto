package javafxmlapplication;

import java.net.URL;
import java.util.ResourceBundle;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import modelo.Empresa;
import modelo.Usuario;

/**
 * B2 - Formulario de registro de trabajador (ventana modal).
 * Mismo esquema que el formulario "Nueva partida" de la sesión 5 y la ventana de edición de la sesión 7:
 * la ventana NO registra nada; quien la abrió pregunta isAceptado() y getUsuario() al cerrarse.
 */
public class RegistroUsuarioController implements Initializable {

    @FXML private TextField nombreField, apellidosField, dniField, telefonoField, emailField;
    @FXML private PasswordField contrasenaField, repetirField;
    @FXML private Label nombreError, apellidosError, dniError, telefonoError, emailError,
                        contrasenaError, repetirError;
    @FXML private ComboBox<String> rolCombo;
    @FXML private Label rolError;
    @FXML private Button registrarButton;

    private Empresa empresa;
    private boolean aceptado = false;
    private Usuario usuario;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // 1) Validez de cada campo, siempre al día
        //    - reglas sencillas: BooleanBinding (sesión 5)
        BooleanBinding nombreValido = nombreField.textProperty().isNotEmpty();
        BooleanBinding apellidosValido = apellidosField.textProperty().isNotEmpty();
        BooleanBinding contrasenaValida = contrasenaField.textProperty().length().greaterThanOrEqualTo(4);
        BooleanBinding repetirValida = repetirField.textProperty().isEqualTo(contrasenaField.textProperty())
                                           .and(repetirField.textProperty().isNotEmpty());
        //    - reglas con código Java: Utils.validoSi() (DNI con letra de control, que no esté repetido...)
        BooleanProperty dniValido = Utils.validoSi(dniField,
                texto -> Empresa.dniValido(texto) && !empresa.existeDni(texto, null));
        BooleanProperty telefonoValido = Utils.validoSi(telefonoField, texto -> Empresa.telefonoValido(texto));
        BooleanProperty emailValido = Utils.validoSi(emailField,
                texto -> Empresa.emailValido(texto) && !empresa.existeEmail(texto, null));

        // 2) Cuándo se enseña cada error: al perder el foco (sesión 5)
        Utils.validarAlPerderFoco(nombreField, nombreError, nombreValido);
        Utils.validarAlPerderFoco(apellidosField, apellidosError, apellidosValido);
        Utils.validarAlPerderFoco(dniField, dniError, dniValido);
        Utils.validarAlPerderFoco(telefonoField, telefonoError, telefonoValido);
        Utils.validarAlPerderFoco(emailField, emailError, emailValido);
        Utils.validarAlPerderFoco(contrasenaField, contrasenaError, contrasenaValida);
        Utils.validarAlPerderFoco(repetirField, repetirError, repetirValida);

        // el rol se elige de una lista (los tres roles de la empresa)
        rolCombo.getItems().addAll(Empresa.ROLES);
        Utils.validarAlPerderFoco(rolCombo, rolError, rolCombo.valueProperty().isNotNull());

        // 3) "Registrar" solo se habilita cuando TODO es válido
        registrarButton.disableProperty().bind(
            nombreValido.and(apellidosValido).and(dniValido).and(telefonoValido)
                .and(emailValido).and(contrasenaValida).and(repetirValida)
                .and(rolCombo.valueProperty().isNotNull()).not());
    }

    /** Se llama después de cargar el FXML y antes de mostrar la ventana. */
    public void initData(Empresa empresa) {
        this.empresa = empresa;
    }

    // lo que lee quien abrió la ventana cuando esta se cierra
    public boolean isAceptado() { return aceptado; }
    public Usuario getUsuario() { return usuario; }

    @FXML
    private void handleRegistrar(ActionEvent event) {
        usuario = new Usuario(dniField.getText().trim().toUpperCase(),
                nombreField.getText().trim(), apellidosField.getText().trim(),
                telefonoField.getText().trim(), emailField.getText().trim(),
                contrasenaField.getText(), rolCombo.getValue());
        aceptado = true;
        Utils.cerrarVentana(registrarButton);
    }

    @FXML
    private void handleCancelar(ActionEvent event) {
        Utils.cerrarVentana(registrarButton);         // aceptado sigue en false
    }
}
