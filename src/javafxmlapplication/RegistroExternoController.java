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
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import modelo.Empresa;
import modelo.Externo;

/**
 * B19 / B21 - Registrar un cliente o un proveedor (ventana modal).
 * Restricciones del diagrama de contenidos: el NIF debe ser válido y no se permiten duplicados.
 * Desde Externos → Todos no se sabe el tipo: la ventana lo pregunta con dos ToggleButton.
 * La ventana no registra nada: quien la abre lee isAceptado() y los getters (sesión 7).
 */
public class RegistroExternoController implements Initializable {

    @FXML private Label tituloLabel, nifLabel;
    @FXML private TextField nifField, nombreField, telefonoField, emailField;
    @FXML private Label nifError, nombreError, telefonoError, emailError;
    @FXML private Button registrarButton;
    @FXML private HBox tipoBox;                      // la fila "Tipo: Cliente | Proveedor"
    @FXML private Label tipoLabel;
    @FXML private ToggleGroup rolGroup;
    @FXML private ToggleButton clienteToggle, proveedorToggle;

    private Empresa empresa;
    private String rol;                              // null mientras no se haya elegido el tipo
    private BooleanProperty nifValido;
    private boolean aceptado = false;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        nifValido = Utils.validoSi(nifField, texto -> nifCorrecto(texto));
        BooleanBinding nombreValido = nombreField.textProperty().isNotEmpty();
        BooleanProperty telefonoValido = Utils.validoSi(telefonoField, texto -> Empresa.telefonoValido(texto));
        BooleanProperty emailValido = Utils.validoSi(emailField, texto -> Empresa.emailValido(texto));

        Utils.validarAlPerderFoco(nifField, nifError, nifValido);
        Utils.validarAlPerderFoco(nombreField, nombreError, nombreValido);
        Utils.validarAlPerderFoco(telefonoField, telefonoError, telefonoValido);
        Utils.validarAlPerderFoco(emailField, emailError, emailValido);

        // además de los campos, tiene que haber un tipo elegido (un ToggleButton pulsado)
        registrarButton.disableProperty().bind(
            nifValido.and(nombreValido).and(telefonoValido).and(emailValido).not()
                .or(rolGroup.selectedToggleProperty().isNull()));

        // sin tipo elegido, la nota de la derecha explica por qué no se puede registrar (sesión 4)
        tipoLabel.visibleProperty().bind(rolGroup.selectedToggleProperty().isNull());

        rolGroup.selectedToggleProperty().addListener((obs, antes, ahora) -> {
            if (ahora == null) {
                antes.setSelected(true);             // una vez elegido, que siempre haya uno pulsado
            } else {
                ponerRol(ahora == clienteToggle ? Externo.CLIENTE : Externo.PROVEEDOR);
            }
        });
    }

    /** El NIF tiene que ser válido y no estar ya registrado entre los externos del mismo tipo. */
    private boolean nifCorrecto(String texto) {
        return Empresa.nifValido(texto) && !empresa.existeNif(texto, rol);
    }

    /**
     * Se llama después de cargar el FXML y antes de mostrar la ventana.
     * rol = Externo.CLIENTE o Externo.PROVEEDOR si ya se sabe el tipo; null para que lo pregunte la ventana.
     */
    public void initData(Empresa empresa, String rol) {
        this.empresa = empresa;
        boolean preguntar = rol == null;
        tipoBox.setVisible(preguntar);
        tipoBox.setManaged(preguntar);                // oculta y sin ocupar sitio
        if (preguntar) {
            tituloLabel.setText("Registrar Nuevo Externo");
        } else if (rol.equals(Externo.CLIENTE)) {
            clienteToggle.setSelected(true);          // el listener de rolGroup llama a ponerRol
        } else {
            proveedorToggle.setSelected(true);
        }
    }

    /** Cambia los textos según el tipo y vuelve a comprobar el NIF, que no se puede repetir dentro de cada tipo. */
    private void ponerRol(String nuevoRol) {
        rol = nuevoRol;
        boolean cliente = rol.equals(Externo.CLIENTE);
        tituloLabel.setText(cliente ? "Registrar Nuevo Cliente" : "Registrar Nuevo Proveedor");
        nifLabel.setText(cliente ? "NIF:" : "CIF:");  // así lo pone el prototipo para proveedores
        nifField.setPromptText(cliente ? "DNI, NIE o CIF" : "CIF (o DNI/NIE si es autónomo)");

        // validoSi solo mira el NIF cuando cambia el texto; aquí ha cambiado el tipo, así que lo miramos nosotros
        nifValido.set(nifCorrecto(nifField.getText()));
        if (!nifField.getText().isEmpty()) {
            Utils.marcarError(nifField, nifError, !nifValido.get());
        }
    }

    // lo que lee quien abrió la ventana cuando esta se cierra
    public boolean isAceptado() { return aceptado; }
    public String getRol() { return rol; }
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
