package javafxmlapplication;

import java.net.URL;
import java.util.ResourceBundle;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import modelo.Empresa;
import modelo.Externo;

/**
 * B19 / B21 - Registrar un cliente o un proveedor (ventana modal).
 * Restricciones del diagrama de contenidos: el NIF debe ser válido y no se permiten duplicados.
 * La ventana no registra nada: quien la abre lee isAceptado() y los getters (sesión 7).
 */
public class RegistroExternoController implements Initializable {

    @FXML private Label tituloLabel, nifLabel;
    @FXML private TextField nifField, nombreField, telefonoField, emailField;
    @FXML private Label nifError, nombreError, telefonoError, emailError;
    @FXML private Button registrarButton;

    private Empresa empresa;
    private String rol;
    private boolean aceptado = false;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        BooleanProperty nifValido = Utils.validoSi(nifField,
                texto -> Empresa.nifValido(texto) && !empresa.existeNif(texto, rol));
        BooleanBinding nombreValido = nombreField.textProperty().isNotEmpty();
        BooleanProperty telefonoValido = Utils.validoSi(telefonoField, texto -> Empresa.telefonoValido(texto));
        BooleanProperty emailValido = Utils.validoSi(emailField, texto -> Empresa.emailValido(texto));

        Utils.validarAlPerderFoco(nifField, nifError, nifValido);
        Utils.validarAlPerderFoco(nombreField, nombreError, nombreValido);
        Utils.validarAlPerderFoco(telefonoField, telefonoError, telefonoValido);
        Utils.validarAlPerderFoco(emailField, emailError, emailValido);

        registrarButton.disableProperty().bind(
            nifValido.and(nombreValido).and(telefonoValido).and(emailValido).not());
    }

    /** Se llama después de cargar el FXML y antes de mostrar la ventana. */
    public void initData(Empresa empresa, String rol) {
        this.empresa = empresa;
        this.rol = rol;
        if (rol.equals(Externo.CLIENTE)) {
            tituloLabel.setText("Registrar Nuevo Cliente");
        } else {
            tituloLabel.setText("Registrar Nuevo Proveedor");
            nifLabel.setText("CIF:");                 // así lo pone el prototipo para proveedores
            nifField.setPromptText("CIF (o DNI/NIE si es autónomo)");
        }
    }

    // lo que lee quien abrió la ventana cuando esta se cierra
    public boolean isAceptado() { return aceptado; }
    public String getNif() { return nifField.getText().trim().toUpperCase(); }
    public String getNombre() { return nombreField.getText().trim(); }
    public String getTelefono() { return telefonoField.getText().trim(); }
    public String getEmail() { return emailField.getText().trim(); }

    @FXML
    private void handleRegistrar(ActionEvent event) {
        aceptado = true;
        Utils.cerrarVentana(registrarButton);
    }

    @FXML
    private void handleCancelar(ActionEvent event) {
        Utils.cerrarVentana(registrarButton);         // aceptado sigue en false
    }
}
