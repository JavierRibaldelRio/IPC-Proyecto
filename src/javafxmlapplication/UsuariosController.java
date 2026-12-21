package javafxmlapplication;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.beans.Observable;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.PropertyValueFactory;
import modelo.Empresa;
import modelo.Usuario;

/**
 * Gestión de usuarios (solo administradores): dar de alta, modificar, cambiar la contraseña y eliminar.
 * Buscador + tabla como en Externos (sesión 7). Los botones actúan sobre el usuario elegido en la tabla.
 * Las ventanas modales son las de siempre: RegistroUsuario (también para modificar) y CambiarContrasena.
 * Las reglas (no eliminarse a sí mismo, que quede algún administrador) las comprueba Empresa.
 */
public class UsuariosController implements Initializable {

    @FXML private TextField buscarField;
    @FXML private Label contadorLabel;
    @FXML private TableView<Usuario> tabla;
    @FXML private TableColumn<Usuario, String> dniCol, nombreCol, emailCol, telefonoCol, rolCol;
    @FXML private Button eliminarButton, contrasenaButton, modificarButton;
    @FXML private Tooltip eliminarTooltip;

    private Empresa empresa;
    private MainController main;          // si el administrador cambia su propio nombre, el menú lo muestra
    private FilteredList<Usuario> filtrada;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // PropertyValueFactory("dni") busca getDni() en Usuario (sesión 7)
        dniCol.setCellValueFactory(new PropertyValueFactory<>("dni"));
        nombreCol.setCellValueFactory(new PropertyValueFactory<>("nombreCompleto"));
        emailCol.setCellValueFactory(new PropertyValueFactory<>("email"));
        telefonoCol.setCellValueFactory(new PropertyValueFactory<>("telefono"));
        rolCol.setCellValueFactory(new PropertyValueFactory<>("rol"));
        // el rol como etiqueta de color, como el rol de los externos (setGraphic, sesión 7)
        rolCol.setCellFactory(c -> new TableCell<Usuario, String>() {
            @Override
            protected void updateItem(String rol, boolean empty) {
                super.updateItem(rol, empty);
                if (rol == null || empty) {
                    setGraphic(null);
                } else {
                    Label etiqueta = new Label(rol);
                    etiqueta.getStyleClass().addAll("etiqueta", rol.equals(Empresa.ROL_ADMIN) ? "rol-admin"
                            : rol.equals(Empresa.ROL_VENTAS) ? "rol-ventas" : "rol-almacen");
                    setGraphic(etiqueta);
                }
            }
        });
        // el usuario con la sesión iniciada lleva "(usted)" detrás del nombre
        nombreCol.setCellFactory(c -> new TableCell<Usuario, String>() {
            @Override
            protected void updateItem(String nombre, boolean empty) {
                super.updateItem(nombre, empty);
                Usuario u = getTableRow() == null ? null : getTableRow().getItem();
                if (nombre == null || empty || u == null) {
                    setText(null);
                } else {
                    setText(u == empresa.getUsuarioActual() ? nombre + "  (usted)" : nombre);
                }
            }
        });
        tabla.setPlaceholder(new Label("No hay usuarios que coincidan."));
        Utils.repartirColumnas(tabla);

        // doble clic en una fila con datos -> modificar ese usuario (sesión 3: getClickCount)
        tabla.setRowFactory(t -> {
            TableRow<Usuario> fila = new TableRow<>();
            fila.setOnMouseClicked(e -> {
                if (!fila.isEmpty() && e.getClickCount() == 2) {
                    modificar(fila.getItem());
                }
            });
            return fila;
        });

        // los botones dependen del usuario elegido: sin elegir ninguno no se pueden pulsar,
        // y a uno mismo no se puede eliminar (listener sobre la selección, sesión 6)
        tabla.getSelectionModel().selectedItemProperty().addListener((obs, antes, ahora) -> actualizarBotones());
        actualizarBotones();

        buscarField.textProperty().addListener((obs, antes, ahora) -> aplicarFiltro());
    }

    /** Lo llama MainController al crear la ventana principal. */
    public void setEmpresa(Empresa empresa, MainController main) {
        this.empresa = empresa;
        this.main = main;
        filtrada = new FilteredList<>(empresa.getUsuarios());
        SortedList<Usuario> ordenada = new SortedList<>(filtrada);
        ordenada.comparatorProperty().bind(tabla.comparatorProperty());
        tabla.setItems(ordenada);
        filtrada.addListener((Observable obs) -> actualizarContador());
        actualizarContador();
    }

    private void aplicarFiltro() {
        String texto = buscarField.getText().trim().toLowerCase();
        filtrada.setPredicate(u -> u.getNombreCompleto().toLowerCase().contains(texto)
                                || u.getDni().toLowerCase().contains(texto)
                                || u.getEmail().toLowerCase().contains(texto));
    }

    private void actualizarContador() {
        int n = filtrada.size();
        contadorLabel.setText(n + (n == 1 ? " usuario" : " usuarios"));
    }

    private void actualizarBotones() {
        Usuario elegido = tabla.getSelectionModel().getSelectedItem();
        boolean ninguno = elegido == null;
        modificarButton.setDisable(ninguno);
        contrasenaButton.setDisable(ninguno);
        boolean usted = !ninguno && elegido == empresa.getUsuarioActual();
        eliminarButton.setDisable(ninguno || usted);
        eliminarTooltip.setText(usted ? "No puede eliminar su propio usuario" : "Dar de baja al usuario elegido");
    }

    // ---------- Dar de alta ----------
    @FXML
    private void handleRegistrar(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("RegistroUsuario.fxml"));
            Parent root = loader.load();
            RegistroUsuarioController controlador = loader.getController();
            controlador.initData(empresa);
            Utils.crearModal(root, "Registrar usuario", tabla).showAndWait();

            if (controlador.isAceptado()) {
                Usuario nuevo = controlador.getUsuario();
                empresa.registrarUsuario(nuevo);
                buscarField.clear();                          // que se vea en la tabla
                tabla.getSelectionModel().select(nuevo);
                tabla.scrollTo(nuevo);
                Utils.avisar("Usuario registrado", nuevo.getNombreCompleto() + "  ·  " + nuevo.getRol());
            }
        } catch (IOException e) {
            Utils.mostrarError("No se ha podido abrir la ventana", e.getMessage());
        }
    }

    // ---------- Modificar ----------
    @FXML
    private void handleModificar(ActionEvent event) {
        modificar(tabla.getSelectionModel().getSelectedItem());
    }

    private void modificar(Usuario u) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("RegistroUsuario.fxml"));
            Parent root = loader.load();
            RegistroUsuarioController controlador = loader.getController();
            boolean usted = u == empresa.getUsuarioActual();
            controlador.initData(empresa, u, !usted);          // a sí mismo no se puede cambiar el rol
            Utils.crearModal(root, "Modificar usuario", tabla).showAndWait();

            if (controlador.isAceptado()) {
                Usuario datos = controlador.getUsuario();      // solo trae los datos nuevos
                empresa.modificarUsuario(u, datos.getDni(), datos.getNombre(), datos.getApellidos(),
                        datos.getTelefono(), datos.getEmail());
                if (!datos.getRol().equals(u.getRol())) {
                    empresa.cambiarRol(u, datos.getRol());
                }
                tabla.refresh();                               // Usuario no tiene properties: hay que repintar
                if (usted) {
                    main.actualizarNombreUsuario();
                }
                Utils.avisar("Usuario modificado", u.getNombreCompleto() + "  ·  " + u.getRol());
            }
        } catch (IOException e) {
            Utils.mostrarError("No se ha podido abrir la ventana", e.getMessage());
        } catch (IllegalArgumentException e) {
            Utils.mostrarError("No se ha podido modificar el usuario", e.getMessage());
        }
    }

    // ---------- Cambiar la contraseña ----------
    @FXML
    private void handleContrasena(ActionEvent event) {
        Usuario u = tabla.getSelectionModel().getSelectedItem();
        try {
            // la suya, pidiendo la actual (como en Mis datos); la de otro, sin pedirla
            String nueva = CambiarContrasenaController.abrir(u, u == empresa.getUsuarioActual(), tabla);
            if (nueva != null) {
                empresa.cambiarContrasena(u, nueva);
                Utils.avisar("Contraseña cambiada", u.getNombreCompleto());
            }
        } catch (IOException e) {
            Utils.mostrarError("No se ha podido abrir la ventana", e.getMessage());
        }
    }

    // ---------- Eliminar ----------
    @FXML
    private void handleEliminar(ActionEvent event) {
        Usuario u = tabla.getSelectionModel().getSelectedItem();
        if (!Utils.confirmar("Eliminar usuario", "¿Eliminar a " + u.getNombreCompleto() + " (" + u.getRol()
                + ")? Ya no podrá iniciar sesión. Sus ventas y pedidos se conservan.")) {
            return;
        }
        try {
            empresa.eliminarUsuario(u);
            Utils.avisar("Usuario eliminado", u.getNombreCompleto());
        } catch (IllegalArgumentException e) {
            Utils.mostrarError("No se ha podido eliminar el usuario", e.getMessage());
        }
    }
}
