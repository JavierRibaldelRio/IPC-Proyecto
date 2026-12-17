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
import javafx.scene.Parent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import modelo.Empresa;
import modelo.Externo;
import modelo.Operacion;
import modelo.Producto;

/**
 * B5 - Ventas (T4, T5): ventas filtradas por fecha y cliente, acceso a B6 - Registrar venta
 * y, con un clic en una fila, a B7 - Detalle de la venta (y su cobro).
 */
public class VentasController implements Initializable {

    @FXML private DatePicker desdePicker, hastaPicker;
    @FXML private ComboBox<Externo> clienteCombo;
    @FXML private TableView<Operacion> tabla;
    @FXML private TableColumn<Operacion, LocalDate> fechaCol;
    @FXML private TableColumn<Operacion, Externo> clienteCol;
    @FXML private TableColumn<Operacion, Producto> productoCol;
    @FXML private TableColumn<Operacion, Integer> cantidadCol, importeCol;
    @FXML private TableColumn<Operacion, String> estadoCol;

    private Empresa empresa;
    private FilteredList<Operacion> filtrada;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        fechaCol.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        fechaCol.setCellFactory(c -> new Utils.CeldaFecha<>());
        clienteCol.setCellValueFactory(new PropertyValueFactory<>("externo"));       // usa Externo.toString()
        productoCol.setCellValueFactory(new PropertyValueFactory<>("producto"));
        cantidadCol.setCellValueFactory(new PropertyValueFactory<>("cantidad"));
        importeCol.setCellValueFactory(new PropertyValueFactory<>("importe"));
        // el estado cambia (Pendiente -> Cobrada): con una lambda que devuelve la Property, la celda se actualiza sola
        estadoCol.setCellValueFactory(c -> c.getValue().estadoProperty());
        tabla.setPlaceholder(new Label("No hay ventas con estos filtros"));

        // Clic en una fila con datos -> detalle de la venta. Se pone en la FILA (TableRow) y no en la
        // tabla para que un clic en la zona vacía de debajo no abra nada.
        tabla.setRowFactory(t -> {
            TableRow<Operacion> fila = new TableRow<>();
            fila.setOnMouseClicked(e -> {
                if (!fila.isEmpty()) {
                    abrirDetalle(fila.getItem());
                }
            });
            return fila;
        });

        desdePicker.valueProperty().addListener((obs, antes, ahora) -> aplicarFiltros());
        hastaPicker.valueProperty().addListener((obs, antes, ahora) -> aplicarFiltros());
        clienteCombo.valueProperty().addListener((obs, antes, ahora) -> aplicarFiltros());
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
        clienteCombo.setItems(empresa.getClientes());

        // de todas las operaciones, solo las ventas (y luego, los filtros)
        filtrada = new FilteredList<>(empresa.getOperaciones(), o -> o.isVenta());
        SortedList<Operacion> ordenada = new SortedList<>(filtrada);
        ordenada.comparatorProperty().bind(tabla.comparatorProperty());
        tabla.setItems(ordenada);
    }

    private void aplicarFiltros() {
        LocalDate desde = desdePicker.getValue();
        LocalDate hasta = hastaPicker.getValue();
        Externo cliente = clienteCombo.getValue();             // null = todos
        filtrada.setPredicate(o -> o.isVenta()
                                && Utils.entreFechas(o.getFecha(), desde, hasta)
                                && (cliente == null || o.getExterno() == cliente));
    }

    @FXML
    private void handleQuitarFiltros(ActionEvent event) {
        desdePicker.setValue(null);
        hastaPicker.setValue(null);
        clienteCombo.setValue(null);
    }

    private void abrirDetalle(Operacion venta) {
        try {
            DetalleOperacionController.abrir(empresa, venta, tabla);
        } catch (IOException e) {
            Utils.mostrarError("No se ha podido abrir el detalle", e.getMessage());
        }
    }

    // ---------- B6 - Registrar venta ----------
    @FXML
    private void handleRegistrarVenta(ActionEvent event) throws IOException {
        abrirRegistrarVenta();
    }

    /** Público: también lo usa el menú Ventas -> Registrar venta… */
    public void abrirRegistrarVenta() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("RegistrarVenta.fxml"));
        Parent root = loader.load();
        RegistrarVentaController controlador = loader.getController();
        controlador.initData(empresa);

        Utils.crearModal(root, "Registrar venta", tabla).showAndWait();

        if (controlador.isAceptado()) {
            Operacion venta = empresa.registrarVenta(controlador.getCliente(), controlador.getProducto(),
                    controlador.getCantidad(), controlador.getImporte());
            handleQuitarFiltros(null);                        // que la venta nueva se vea
            tabla.getSelectionModel().select(venta);
            Utils.mostrarInfo("Venta registrada",
                "Quedan " + venta.getProducto().getStock() + " unidades de " + venta.getProducto() + ".\n"
                + "Se ha generado un cobro pendiente de " + venta.getImporte() + " € que vence el "
                + venta.getVencimiento().format(Utils.FORMATO_FECHA) + ".");
        }
    }
}
