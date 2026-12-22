package javafxmlapplication;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import modelo.Empresa;
import modelo.Externo;
import modelo.Operacion;
import modelo.Producto;

/**
 * T28 - Consultar detalles de un cliente y T30 - Consultar detalles de un proveedor (ventana modal).
 * Datos de contacto, cifras (operaciones, total, pendiente, vencidas) y la tabla de sus operaciones,
 * que es la lista de la empresa filtrada por este externo (FilteredList, sesión 7): si se registra un
 * cobro desde aquí, la tabla se actualiza sola.
 */
public class DetalleExternoController implements Initializable {

    @FXML private Label nombreLabel, rolLabel, idLabel, nifTitulo, nifLabel, telefonoLabel, emailLabel, tablaTitulo,
                        confirmacionLabel;
    @FXML private HBox cifrasBox;
    @FXML private TableView<Operacion> tabla;
    @FXML private TableColumn<Operacion, LocalDate> fechaCol, vencimientoCol;
    @FXML private TableColumn<Operacion, Producto> productoCol;
    @FXML private TableColumn<Operacion, Integer> cantidadCol, importeCol;
    @FXML private TableColumn<Operacion, String> estadoCol;
    @FXML private Button cerrarButton;

    private Empresa empresa;
    private Externo externo;

    /** Abre la ficha de un cliente o proveedor. static, como DetalleOperacionController.abrir(). */
    public static void abrir(Empresa empresa, Externo externo, Node propietario) throws IOException {
        FXMLLoader loader = new FXMLLoader(DetalleExternoController.class.getResource("DetalleExterno.fxml"));
        Parent root = loader.load();
        DetalleExternoController controlador = loader.getController();
        controlador.initData(empresa, externo);
        Utils.crearModal(root, externo.getRol() + ": " + externo.getNombre(), propietario).showAndWait();
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        fechaCol.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        fechaCol.setCellFactory(c -> new Utils.CeldaFecha<>());
        productoCol.setCellValueFactory(new PropertyValueFactory<>("producto"));
        cantidadCol.setCellValueFactory(new PropertyValueFactory<>("cantidad"));
        importeCol.setCellValueFactory(new PropertyValueFactory<>("importe"));
        importeCol.setCellFactory(c -> new Utils.CeldaEuros<>());
        vencimientoCol.setCellValueFactory(new PropertyValueFactory<>("vencimiento"));
        vencimientoCol.setCellFactory(c -> new Utils.CeldaFecha<>());
        estadoCol.setCellValueFactory(c -> c.getValue().estadoProperty());
        estadoCol.setCellFactory(c -> new Utils.CeldaEstado<>());
        Utils.repartirColumnas(tabla);

        // si la confirmación no se ve, que tampoco ocupe sitio (managed enlazado a visible, sesión 4)
        confirmacionLabel.managedProperty().bind(confirmacionLabel.visibleProperty());
        confirmacionLabel.setGraphic(Utils.icono("check-verde", 16));

        tabla.setRowFactory(t -> {
            Utils.FilaOperacion fila = new Utils.FilaOperacion();
            fila.getStyleClass().add("fila-clicable");
            fila.setOnMouseClicked(e -> {
                if (!fila.isEmpty()) {
                    try {
                        Operacion operacion = fila.getItem();
                        confirmacionLabel.setVisible(false);     // era de la operación anterior
                        if (DetalleOperacionController.abrir(empresa, operacion, tabla)) {
                            actualizarCifras();
                            confirmar(operacion);
                        }
                    } catch (IOException ex) {
                        Utils.mostrarError("No se ha podido abrir el detalle", ex.getMessage());
                    }
                }
            });
            return fila;
        });
    }

    public void initData(Empresa empresa, Externo externo) {
        this.empresa = empresa;
        this.externo = externo;
        boolean cliente = externo.getRol().equals(Externo.CLIENTE);

        nombreLabel.setText(externo.getNombre());
        rolLabel.setText(externo.getRol());
        rolLabel.getStyleClass().add(cliente ? "cliente" : "proveedor");
        idLabel.setText("ID " + externo.getId() + (cliente ? " · cliente de la empresa" : " · proveedor de la empresa"));
        nifTitulo.setText(cliente ? "NIF" : "CIF");
        nifLabel.setText(externo.getNif());
        telefonoLabel.setText(externo.getTelefono());
        emailLabel.setText(externo.getEmail());
        tablaTitulo.setText(cliente ? "Ventas a este cliente" : "Compras a este proveedor");
        tabla.setPlaceholder(new Label(cliente ? "Todavía no se le ha vendido nada."
                                               : "Todavía no se le ha comprado nada."));

        FilteredList<Operacion> suyas = new FilteredList<>(empresa.getOperaciones(), o -> o.getExterno() == externo);
        SortedList<Operacion> ordenadas = new SortedList<>(suyas);
        ordenadas.comparatorProperty().bind(tabla.comparatorProperty());
        tabla.setItems(ordenadas);
        actualizarCifras();
    }

    private void actualizarCifras() {
        boolean cliente = externo.getRol().equals(Externo.CLIENTE);
        int n = tabla.getItems().size();
        int pendiente = empresa.totalDeExterno(externo, true);
        int vencidas = empresa.contarVencidasDeExterno(externo);
        cifrasBox.getChildren().clear();
        anadir(Utils.cifra("documento", "OPERACIONES", String.valueOf(n), cliente ? "ventas" : "compras", Utils.NEUTRA));
        anadir(Utils.cifra(cliente ? "ventas" : "stock", cliente ? "TOTAL VENDIDO" : "TOTAL COMPRADO",
                Utils.euros(empresa.totalDeExterno(externo, false)), "desde el principio", Utils.NEUTRA));
        anadir(Utils.cifra(cliente ? "cobro" : "pago", cliente ? "FALTA POR COBRAR" : "FALTA POR PAGAR",
                Utils.euros(pendiente), pendiente == 0 ? "todo al día" : "pendiente de " + (cliente ? "cobro" : "pago"),
                pendiente == 0 ? Utils.BIEN : Utils.ATENCION));
        anadir(Utils.cifra("alerta", "VENCIDAS", String.valueOf(vencidas),
                vencidas == 0 ? "ninguna fuera de plazo" : "fuera de plazo", vencidas > 0 ? Utils.MAL : Utils.BIEN));
    }

    /**
     * Realimentación dentro de la ficha: la banda verde está en la ventana principal, que queda
     * DETRÁS de esta ventana modal, así que el cobro o el pago se confirma también aquí.
     */
    private void confirmar(Operacion operacion) {
        confirmacionLabel.setText((operacion.isVenta() ? "Cobro registrado:  " : "Pago registrado:  ")
                + Utils.euros(operacion.getImporte()) + "  ·  " + operacion.getProducto()
                + "  ·  " + operacion.getFechaRealizacion().format(Utils.FORMATO_FECHA));
        confirmacionLabel.setVisible(true);
    }

    private void anadir(VBox cifra) {
        cifrasBox.getChildren().add(cifra);
    }

    @FXML
    private void handleCerrar(ActionEvent event) {
        Utils.cerrarVentana(cerrarButton);
    }
}
