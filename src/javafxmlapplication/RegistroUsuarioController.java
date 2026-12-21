package javafxmlapplication;

import java.net.URL;
import java.util.ResourceBundle;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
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
    @FXML private TextField contrasenaVisible, repetirVisible;     // las mismas contraseñas, a la vista
    @FXML private ToggleButton contrasenaOjo, repetirOjo;
    @FXML private Label nombreError, apellidosError, dniError, telefonoError, emailError,
                        contrasenaError, repetirError;
    @FXML private ComboBox<String> rolCombo;
    @FXML private Label rolTitulo, rolError, rolNota;
    @FXML private Button registrarButton;
    // para el modo "Modificar usuario" (Gestión de usuarios)
    @FXML private Label tituloLabel, subtituloLabel, contrasenaTitulo, repetirTitulo;
    @FXML private StackPane contrasenaPane, repetirPane;

    private Empresa empresa;
    private boolean aceptado = false;
    private Usuario usuario;
    private Usuario editado;            // el usuario que se modifica; null = registrar uno nuevo
    private final BooleanProperty modificando = new SimpleBooleanProperty(false);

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
        //      (al modificar, el DNI y el email pueden ser los que ya tenía: por eso "editado" queda fuera)
        BooleanProperty dniValido = Utils.validoSi(dniField,
                texto -> Empresa.dniValido(texto) && !empresa.existeDni(texto, editado));
        BooleanProperty telefonoValido = Utils.validoSi(telefonoField, texto -> Empresa.telefonoValido(texto));
        BooleanProperty emailValido = Utils.validoSi(emailField,
                texto -> Empresa.emailValido(texto) && !empresa.existeEmail(texto, editado));

        // 2) Cuándo se enseña cada error: al perder el foco (sesión 5)
        Utils.validarAlPerderFoco(nombreField, nombreError, nombreValido);
        Utils.validarAlPerderFoco(apellidosField, apellidosError, apellidosValido);
        Utils.validarAlPerderFoco(dniField, dniError, dniValido);
        Utils.validarAlPerderFoco(telefonoField, telefonoError, telefonoValido);
        Utils.validarAlPerderFoco(emailField, emailError, emailValido);
        Utils.validarAlPerderFoco(contrasenaField, contrasenaError, contrasenaValida);
        Utils.validarAlPerderFoco(repetirField, repetirError, repetirValida);
        //    (los campos que enseñan la contraseña a la vista se validan igual)
        Utils.validarAlPerderFoco(contrasenaVisible, contrasenaError, contrasenaValida);
        Utils.validarAlPerderFoco(repetirVisible, repetirError, repetirValida);

        // botón del ojo para ver lo que se escribe (solo aquí, en el registro; el login no lo tiene)
        botonOjo(contrasenaField, contrasenaVisible, contrasenaOjo, contrasenaError);
        botonOjo(repetirField, repetirVisible, repetirOjo, repetirError);

        // el rol se elige de una lista (los tres roles de la empresa)
        rolCombo.getItems().addAll(Empresa.ROLES);
        Utils.validarAlPerderFoco(rolCombo, rolError, rolCombo.valueProperty().isNotNull());

        // 3) "Registrar" solo se habilita cuando TODO es válido
        //    (al modificar no hay contraseñas: se cambian con su propio botón)
        registrarButton.disableProperty().bind(
            nombreValido.and(apellidosValido).and(dniValido).and(telefonoValido)
                .and(emailValido).and(modificando.or(contrasenaValida.and(repetirValida)))
                .and(rolCombo.valueProperty().isNotNull()).not());
    }

    /**
     * Botón del ojo de un campo de contraseña. En el FXML hay dos campos uno encima del otro (StackPane):
     * el PasswordField, que enseña puntos, y un TextField, que enseña el texto. Con bindBidirectional
     * (sesión 4) los dos tienen siempre el mismo texto: lo escrito en uno aparece en el otro, así que el
     * resto del formulario puede seguir leyendo el PasswordField. El ojo (ToggleButton) decide cuál se ve.
     */
    private void botonOjo(PasswordField oculto, TextField visible, ToggleButton ojo, Label error) {
        visible.textProperty().bindBidirectional(oculto.textProperty());
        visible.visibleProperty().bind(ojo.selectedProperty());           // pulsado: se ve el texto
        oculto.visibleProperty().bind(ojo.selectedProperty().not());      // sin pulsar: puntos

        Image verImagen = new Image(getClass().getResourceAsStream("iconos/ojo-gris.png"));
        Image ocultarImagen = new Image(getClass().getResourceAsStream("iconos/ojo-tachado-teal.png"));
        ImageView icono = new ImageView(verImagen);
        icono.setFitWidth(16);
        icono.setFitHeight(16);
        ojo.setGraphic(icono);
        ojo.setTooltip(new Tooltip("Mostrar la contraseña"));

        ojo.selectedProperty().addListener((obs, antes, mostrar) -> {
            icono.setImage(mostrar ? ocultarImagen : verImagen);
            ojo.getTooltip().setText(mostrar ? "Ocultar la contraseña" : "Mostrar la contraseña");
            // el campo que se esconde y el que aparece
            TextField sale = mostrar ? oculto : visible;       // PasswordField es un TextField: vale para los dos
            TextField entra = mostrar ? visible : oculto;
            boolean habiaError = error.isVisible();
            // si se estaba escribiendo, se sigue escribiendo en el otro campo, con el cursor al final
            if (sale.isFocused()) {
                entra.requestFocus();
                entra.end();
            }
            // el error (borde rojo) pasa al campo que se ve; cambiar de campo así no cuenta como "salir"
            Utils.marcarError(sale, error, false);
            Utils.marcarError(entra, error, habiaError);
        });
    }

    /** Se llama después de cargar el FXML y antes de mostrar la ventana. */
    public void initData(Empresa empresa) {
        this.empresa = empresa;
    }

    /**
     * Modo "Modificar usuario" (Gestión de usuarios, solo administradores): los campos salen rellenos
     * y no hay filas de contraseña. puedeCambiarRol = false cuando el administrador se edita a sí mismo
     * (si se quitara el rol de administrador, perdería el acceso a esta pantalla).
     */
    public void initData(Empresa empresa, Usuario editado, boolean puedeCambiarRol) {
        this.empresa = empresa;
        this.editado = editado;                    // antes de rellenar: las reglas del DNI y el email lo usan
        modificando.set(true);
        tituloLabel.setText("Modificar Usuario");
        subtituloLabel.setText("Datos de " + editado.getNombreCompleto() + ". La contraseña se cambia aparte.");
        registrarButton.setText("Guardar cambios");

        nombreField.setText(editado.getNombre());
        apellidosField.setText(editado.getApellidos());
        dniField.setText(editado.getDni());
        telefonoField.setText(editado.getTelefono());
        emailField.setText(editado.getEmail());
        rolCombo.setValue(editado.getRol());
        rolCombo.setDisable(!puedeCambiarRol);
        if (!puedeCambiarRol) {
            rolNota.setText("No puede cambiar su propio rol: hágalo desde la cuenta de otro administrador.");
        }

        // fuera las filas de contraseña (setManaged(false): no ocupan sitio)
        for (Node n : new Node[] {contrasenaTitulo, contrasenaPane, contrasenaError,
                                                           repetirTitulo, repetirPane, repetirError}) {
            n.setVisible(false);
            n.setManaged(false);
        }
        // la rejilla deja el hueco entre filas aunque estén vacías: el rol sube a las filas 5 y 6
        // (es lo mismo que GridPane.rowIndex="5" en el FXML, pero desde el código)
        GridPane.setRowIndex(rolTitulo, 5);
        GridPane.setRowIndex(rolCombo, 5);
        GridPane.setRowIndex(rolError, 5);
        GridPane.setRowIndex(rolNota, 6);
    }

    // lo que lee quien abrió la ventana cuando esta se cierra
    public boolean isAceptado() { return aceptado; }
    public Usuario getUsuario() { return usuario; }

    @FXML
    private void handleRegistrar(ActionEvent event) {
        // al modificar, la contraseña es la que ya tenía (getUsuario() solo lleva los datos nuevos)
        usuario = new Usuario(dniField.getText().trim().toUpperCase(),
                nombreField.getText().trim(), apellidosField.getText().trim(),
                telefonoField.getText().trim(), emailField.getText().trim(),
                editado == null ? contrasenaField.getText() : editado.getContrasena(), rolCombo.getValue());
        aceptado = true;
        Utils.cerrarVentana(registrarButton);
    }

    @FXML
    private void handleCancelar(ActionEvent event) {
        Utils.cerrarVentana(registrarButton);         // aceptado sigue en false
    }
}
