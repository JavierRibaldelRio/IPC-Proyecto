package javafxmlapplication;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import modelo.Empresa;
import modelo.Externo;

/**
 * B18 - Clientes (T27, T28) y B20 - Proveedores (T29, T30): buscador + tabla + "Nuevo ...".
 * Un solo controlador para las dos vistas: lo que cambia (textos y lista) lo fija configurar().
 */
public class ExternosController implements Initializable {

    @FXML private Label migaLabel, buscadorLabel;
    @FXML private TextField buscarField;
    @FXML private TableView<Externo> tabla;
    @FXML private TableColumn<Externo, Integer> idCol;
    @FXML private TableColumn<Externo, String> nombreCol, nifCol, telefonoCol, emailCol;
    @FXML private Button nuevoButton;

    private Empresa empresa;
    private String rol;                      // Externo.CLIENTE o Externo.PROVEEDOR

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // PropertyValueFactory("nombre") busca getNombre() en Externo (sesión 7).
        // ¡Ojo! si el nombre está mal escrito la columna sale vacía, sin ningún error.
        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        nombreCol.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        nifCol.setCellValueFactory(new PropertyValueFactory<>("nif"));
        telefonoCol.setCellValueFactory(new PropertyValueFactory<>("telefono"));
        emailCol.setCellValueFactory(new PropertyValueFactory<>("email"));
    }

    /** Lo llama MainController: la misma vista sirve para clientes y para proveedores. */
    public void configurar(Empresa empresa, String rol) {
        this.empresa = empresa;
        this.rol = rol;
        boolean clientes = rol.equals(Externo.CLIENTE);
        migaLabel.setText(clientes ? "Externos → Clientes" : "Externos → Proveedores");
        buscadorLabel.setText(clientes ? "Buscador cliente:" : "Buscador proveedor:");
        nuevoButton.setText(clientes ? "Nuevo Cliente" : "Nuevo Proveedor");
        tabla.setPlaceholder(new Label(clientes ? "No hay clientes" : "No hay proveedores"));

        // la tabla muestra la lista de la empresa, filtrada por el buscador y ordenable (sesión 7)
        ObservableList<Externo> lista = clientes ? empresa.getClientes() : empresa.getProveedores();
        FilteredList<Externo> filtrada = new FilteredList<>(lista, e -> true);
        buscarField.textProperty().addListener((obs, antes, ahora) -> {
            String texto = ahora.trim().toLowerCase();
            filtrada.setPredicate(e -> e.getNombre().toLowerCase().contains(texto)
                                    || e.getNif().toLowerCase().contains(texto));
        });
        SortedList<Externo> ordenada = new SortedList<>(filtrada);
        ordenada.comparatorProperty().bind(tabla.comparatorProperty());   // sin esto, la cabecera no ordena
        tabla.setItems(ordenada);
    }

    /** B19 / B21: formulario modal de registro. */
    @FXML
    private void handleNuevo(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("RegistroExterno.fxml"));
        Parent root = loader.load();
        RegistroExternoController controlador = loader.getController();
        controlador.initData(empresa, rol);

        Utils.crearModal(root, nuevoButton.getText(), tabla).showAndWait();

        if (controlador.isAceptado()) {
            Externo nuevo = empresa.registrarExterno(rol, controlador.getNif(), controlador.getNombre(),
                    controlador.getTelefono(), controlador.getEmail());
            buscarField.clear();                              // que se vea en la tabla
            tabla.getSelectionModel().select(nuevo);
            Utils.mostrarInfo("Registro completado", nuevo.getRol() + " registrado con el ID " + nuevo.getId() + ".");
        }
    }
}
