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
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import modelo.Empresa;
import modelo.Externo;

/**
 * B18 - Clientes (T27, T28), B20 - Proveedores (T29, T30) y Externos → Todos (los dos juntos).
 * Buscador + tabla + un botón "Registrar ..." (en Todos, el formulario pregunta si es cliente o proveedor). Un clic en una fila abre la ficha del cliente o proveedor.
 * Un solo controlador para las tres vistas: lo que cambia (textos, lista, columnas) lo fija configurar().
 */
public class ExternosController implements Initializable {

    /** Modo de la vista con clientes y proveedores juntos (los otros dos son Externo.CLIENTE y PROVEEDOR). */
    public static final String TODOS = "Todos";

    @FXML private Label migaLabel, tituloLabel, subtituloLabel, contadorLabel;
    @FXML private TextField buscarField;
    @FXML private HBox rolBox;
    @FXML private ToggleGroup rolGroup;
    @FXML private ToggleButton todosToggle, clientesToggle, proveedoresToggle;
    @FXML private TableView<Externo> tabla;
    @FXML private TableColumn<Externo, Integer> idCol;
    @FXML private TableColumn<Externo, String> rolCol, nombreCol, nifCol, telefonoCol, emailCol;
    @FXML private Button registrarButton;

    private Empresa empresa;
    private String modo;                     // TODOS, Externo.CLIENTE o Externo.PROVEEDOR
    private FilteredList<Externo> filtrada;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // PropertyValueFactory("nombre") busca getNombre() en Externo (sesión 7).
        // ¡Ojo! si el nombre está mal escrito la columna sale vacía, sin ningún error.
        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        rolCol.setCellValueFactory(new PropertyValueFactory<>("rol"));
        nombreCol.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        nifCol.setCellValueFactory(new PropertyValueFactory<>("nif"));
        telefonoCol.setCellValueFactory(new PropertyValueFactory<>("telefono"));
        emailCol.setCellValueFactory(new PropertyValueFactory<>("email"));
        // el rol como etiqueta de color (Cliente teal, Proveedor índigo): setGraphic, como en la sesión 7
        rolCol.setCellFactory(c -> new TableCell<Externo, String>() {
            @Override
            protected void updateItem(String rol, boolean empty) {
                super.updateItem(rol, empty);
                if (rol == null || empty) {
                    setGraphic(null);
                } else {
                    Label etiqueta = new Label(rol);
                    etiqueta.getStyleClass().addAll("etiqueta", rol.equals(Externo.CLIENTE) ? "cliente" : "proveedor");
                    setGraphic(etiqueta);
                }
            }
        });

        // clic en una fila con datos -> ficha del cliente o proveedor (T28 / T30)
        tabla.setRowFactory(t -> {
            TableRow<Externo> fila = new TableRow<>();
            fila.getStyleClass().add("fila-clicable");
            fila.setOnMouseClicked(e -> {
                if (!fila.isEmpty()) {
                    abrirFicha(fila.getItem());
                }
            });
            return fila;
        });

        // filtros: el texto del buscador y (en "Todos") el botón de rol pulsado
        buscarField.textProperty().addListener((obs, antes, ahora) -> aplicarFiltro());
        rolGroup.selectedToggleProperty().addListener((obs, antes, ahora) -> {
            if (ahora == null) {
                antes.setSelected(true);          // que siempre haya uno pulsado
            } else {
                aplicarFiltro();
            }
        });
    }

    /** Lo llama MainController: modo es TODOS, Externo.CLIENTE o Externo.PROVEEDOR. */
    public void configurar(Empresa empresa, String modo) {
        this.empresa = empresa;
        this.modo = modo;
        boolean todos = modo.equals(TODOS);
        boolean clientes = modo.equals(Externo.CLIENTE);
        String titulo = todos ? "Clientes y proveedores" : clientes ? "Clientes" : "Proveedores";
        migaLabel.setText("Externos  ›  " + (todos ? "Todos" : titulo));
        tituloLabel.setText(titulo);
        subtituloLabel.setText("Haga clic en " + (todos ? "un cliente o proveedor" : clientes ? "un cliente" : "un proveedor")
                + " para ver su ficha y sus operaciones.");
        tabla.setPlaceholder(new Label(todos ? "No hay clientes ni proveedores que coincidan."
                : clientes ? "No hay clientes que coincidan." : "No hay proveedores que coincidan."));

        // en Clientes y Proveedores sobran la columna Rol y los botones de rol
        rolBox.setVisible(todos);
        rolBox.setManaged(todos);
        rolCol.setVisible(todos);
        registrarButton.setText(todos ? "Registrar Externo" : clientes ? "Registrar Cliente" : "Registrar Proveedor");
        Utils.repartirColumnas(tabla);

        // la tabla muestra la lista de la empresa, filtrada y ordenable (sesión 7)
        filtrada = new FilteredList<>(todos ? empresa.getExternos() : clientes ? empresa.getClientes()
                                                                              : empresa.getProveedores());
        SortedList<Externo> ordenada = new SortedList<>(filtrada);
        ordenada.comparatorProperty().bind(tabla.comparatorProperty());   // sin esto, la cabecera no ordena
        tabla.setItems(ordenada);
        filtrada.addListener((Observable obs) -> actualizarContador());
        actualizarContador();
    }

    private void aplicarFiltro() {
        if (filtrada == null) {
            return;
        }
        String texto = buscarField.getText().trim().toLowerCase();
        boolean soloClientes = clientesToggle.isSelected();
        boolean soloProveedores = proveedoresToggle.isSelected();
        filtrada.setPredicate(e -> (e.getNombre().toLowerCase().contains(texto)
                                    || e.getNif().toLowerCase().contains(texto)
                                    || e.getEmail().toLowerCase().contains(texto))
                                && (!soloClientes || e.getRol().equals(Externo.CLIENTE))
                                && (!soloProveedores || e.getRol().equals(Externo.PROVEEDOR)));
    }

    private void actualizarContador() {
        int n = filtrada.size();
        String cosa = modo.equals(TODOS) ? (n == 1 ? " externo" : " externos")
                    : modo.equals(Externo.CLIENTE) ? (n == 1 ? " cliente" : " clientes")
                    : (n == 1 ? " proveedor" : " proveedores");
        contadorLabel.setText(n + cosa);
    }

    private void abrirFicha(Externo externo) {
        try {
            DetalleExternoController.abrir(empresa, externo, tabla);
            tabla.refresh();                      // por si se ha registrado algún cobro o pago desde la ficha
        } catch (IOException e) {
            Utils.mostrarError("No se ha podido abrir la ficha", e.getMessage());
        }
    }

    @FXML
    private void handleRegistrar(ActionEvent event) throws IOException {
        // en Clientes y Proveedores el tipo ya se sabe; en Todos (null) lo pregunta el formulario
        abrirRegistro(modo.equals(TODOS) ? null : modo);
    }

    /**
     * B19 / B21: formulario modal de registro. rol = Externo.CLIENTE, Externo.PROVEEDOR o null (que lo pregunte).
     * Público: también lo usa Resumen (acceso rápido).
     */
    public void abrirRegistro(String rol) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("RegistroExterno.fxml"));
        Parent root = loader.load();
        RegistroExternoController controlador = loader.getController();
        controlador.initData(empresa, rol);

        String titulo = rol == null ? "Registrar externo"
                : rol.equals(Externo.CLIENTE) ? "Registrar cliente" : "Registrar proveedor";
        Utils.crearModal(root, titulo, tabla).showAndWait();

        if (controlador.isAceptado()) {
            Externo nuevo = empresa.registrarExterno(controlador.getRol(), controlador.getNif(), controlador.getNombre(),
                    controlador.getTelefono(), controlador.getEmail());
            buscarField.clear();                              // que se vea en la tabla
            todosToggle.setSelected(true);
            tabla.getSelectionModel().select(nuevo);
            tabla.scrollTo(nuevo);
            Utils.avisar(nuevo.getRol() + " registrado", nuevo.getNombre() + "  ·  ID " + nuevo.getId());
        }
    }
}
