package javafxmlapplication;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import modelo.Empresa;
import modelo.Usuario;

/**
 * B3 - Datos personales (T4) y B4 - Edición de datos personales (T5).
 * Los campos empiezan bloqueados; "Modificar" los desbloquea y habilita "Guardar cambios".
 * Todo el estado de la pantalla depende de una sola BooleanProperty: editando (sesión 4).
 */
public class UsuarioController implements Initializable {

    @FXML private TextField nombreField, apellidosField, dniField, telefonoField, emailField;
    @FXML private Label nombreError, apellidosError, dniError, telefonoError, emailError;
    @FXML private Label rolLabel, inicialesLabel, nombreCompletoLabel, contactoLabel, editandoLabel;
    @FXML private VBox formularioBox;
    @FXML private Button cancelarButton, modificarButton, guardarButton, contrasenaButton;

    private final BooleanProperty editando = new SimpleBooleanProperty(false);
    private Empresa empresa;
    private MainController main;    // para poner el nombre nuevo en el menú del usuario
    private Usuario usuario;        // el usuario que ha iniciado sesión: solo puede ver y modificar sus datos

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // 1) Validez de cada campo (sesión 5). El DNI y el email no pueden coincidir con los de OTRO usuario.
        BooleanBinding nombreValido = nombreField.textProperty().isNotEmpty();
        BooleanBinding apellidosValido = apellidosField.textProperty().isNotEmpty();
        BooleanProperty dniValido = Utils.validoSi(dniField,
                texto -> Empresa.dniValido(texto) && !empresa.existeDni(texto, usuario));
        BooleanProperty telefonoValido = Utils.validoSi(telefonoField, texto -> Empresa.telefonoValido(texto));
        BooleanProperty emailValido = Utils.validoSi(emailField,
                texto -> Empresa.emailValido(texto) && !empresa.existeEmail(texto, usuario));

        Utils.validarAlPerderFoco(nombreField, nombreError, nombreValido);
        Utils.validarAlPerderFoco(apellidosField, apellidosError, apellidosValido);
        Utils.validarAlPerderFoco(dniField, dniError, dniValido);
        Utils.validarAlPerderFoco(telefonoField, telefonoError, telefonoValido);
        Utils.validarAlPerderFoco(emailField, emailError, emailValido);

        BooleanBinding todoValido = nombreValido.and(apellidosValido).and(dniValido)
                                        .and(telefonoValido).and(emailValido);

        // 2) Lo que se puede tocar en cada momento, enlazado a 'editando' (binding, sesión 4)
        for (TextField campo : new TextField[] {nombreField, apellidosField, dniField, telefonoField, emailField}) {
            campo.disableProperty().bind(editando.not());
        }
        modificarButton.disableProperty().bind(editando);
        contrasenaButton.disableProperty().bind(editando);   // primero, terminar de modificar los datos
        cancelarButton.disableProperty().bind(editando.not());
        guardarButton.disableProperty().bind(editando.not().or(todoValido.not()));   // "se habilita cuando se ha clicado Modificar"

        // la etiqueta "Editando" y el borde de la tarjeta indican que se está modificando
        editandoLabel.visibleProperty().bind(editando);
        editando.addListener((obs, antes, ahora) -> {
            if (ahora) {
                formularioBox.getStyleClass().add("editando");
            } else {
                formularioBox.getStyleClass().remove("editando");
            }
        });
    }

    /** Lo llama MainController al crear la ventana principal. */
    public void setEmpresa(Empresa empresa, MainController main) {
        this.empresa = empresa;
        this.main = main;
        this.usuario = empresa.getUsuarioActual();
        cargarDatos();
    }

    /**
     * Lo llama MainController cada vez que se abre Mis datos: un administrador puede haber cambiado
     * sus propios datos desde Gestión de usuarios. Si se está modificando, no se pisa lo escrito.
     */
    public void refrescar() {
        if (!editando.get()) {
            cargarDatos();
        }
    }

    /** Copia los datos del usuario en los campos y quita los errores. */
    private void cargarDatos() {
        nombreField.setText(usuario.getNombre());
        apellidosField.setText(usuario.getApellidos());
        dniField.setText(usuario.getDni());
        telefonoField.setText(usuario.getTelefono());
        emailField.setText(usuario.getEmail());
        rolLabel.setText(usuario.getRol());
        // tarjeta de perfil: iniciales, nombre completo y contacto
        inicialesLabel.setText(("" + usuario.getNombre().charAt(0) + usuario.getApellidos().charAt(0)).toUpperCase());
        nombreCompletoLabel.setText(usuario.getNombreCompleto());
        contactoLabel.setText(usuario.getEmail() + "  ·  " + usuario.getTelefono() + "  ·  " + usuario.getDni());
        Utils.marcarError(nombreField, nombreError, false);
        Utils.marcarError(apellidosField, apellidosError, false);
        Utils.marcarError(dniField, dniError, false);
        Utils.marcarError(telefonoField, telefonoError, false);
        Utils.marcarError(emailField, emailError, false);
    }

    @FXML
    private void handleModificar(ActionEvent event) {
        Utils.ocultarConfirmacion();     // si ahora cancela, no debe seguir poniendo "Datos guardados"
        editando.set(true);
        nombreField.requestFocus();
    }

    @FXML
    private void handleCancelar(ActionEvent event) {
        cargarDatos();                   // deshace lo escrito
        editando.set(false);
    }

    @FXML
    private void handleGuardar(ActionEvent event) {
        empresa.modificarUsuario(usuario, dniField.getText().trim().toUpperCase(),
                nombreField.getText().trim(), apellidosField.getText().trim(),
                telefonoField.getText().trim(), emailField.getText().trim());
        editando.set(false);
        cargarDatos();                   // la tarjeta de perfil muestra ya los datos nuevos
        main.actualizarNombreUsuario();  // y el menú del usuario, el nombre nuevo
        Utils.avisar("Datos guardados", "sus datos personales se han actualizado");
    }

    /** Cambiar la contraseña: ventana modal que pide la actual y la nueva dos veces. */
    @FXML
    private void handleCambiarContrasena(ActionEvent event) {
        try {
            String nueva = CambiarContrasenaController.abrir(usuario, contrasenaButton);
            if (nueva != null) {                     // null = ha cancelado
                empresa.cambiarContrasena(usuario, nueva);
                Utils.avisar("Contraseña cambiada", "úsela la próxima vez que inicie sesión");
            }
        } catch (IOException e) {
            Utils.mostrarError("No se ha podido abrir la ventana", e.getMessage());
        }
    }
}
