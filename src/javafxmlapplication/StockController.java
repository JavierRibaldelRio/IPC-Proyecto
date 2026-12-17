package javafxmlapplication;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.util.List;
import java.util.ResourceBundle;
import javafx.beans.Observable;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.css.PseudoClass;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import modelo.Empresa;
import modelo.Operacion;
import modelo.Producto;

/**
 * B8 - Stock (T10, T11, T12, T16): stock actual, movimientos filtrados por fecha y producto,
 * y acceso a B9 - Umbrales (T14, T15) y B10 - Registrar pedido (T13).
 */
public class StockController implements Initializable {

    // pseudoclase propia (sesión 9): ".stock-producto:bajo" pinta el borde rojo
    private static final PseudoClass BAJO = PseudoClass.getPseudoClass("bajo");

    @FXML private HBox stockBox;
    @FXML private DatePicker desdePicker, hastaPicker;
    @FXML private ComboBox<Producto> productoCombo;
    @FXML private TableView<Operacion> tabla;
    @FXML private TableColumn<Operacion, String> accionCol;
    @FXML private TableColumn<Operacion, LocalDate> fechaCol;
    @FXML private TableColumn<Operacion, Producto> productoCol;
    @FXML private TableColumn<Operacion, Integer> cantidadCol, importeCol;

    private Empresa empresa;
    private FilteredList<Operacion> filtrada;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        accionCol.setCellValueFactory(new PropertyValueFactory<>("tipo"));
        fechaCol.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        fechaCol.setCellFactory(c -> new Utils.CeldaFecha<>());          // dd/MM/aaaa (sesión 7)
        productoCol.setCellValueFactory(new PropertyValueFactory<>("producto"));
        cantidadCol.setCellValueFactory(new PropertyValueFactory<>("cantidad"));
        importeCol.setCellValueFactory(new PropertyValueFactory<>("importe"));
        tabla.setPlaceholder(new Label("No hay movimientos con estos filtros"));

        // cualquier cambio en un filtro vuelve a calcular qué filas se ven
        desdePicker.valueProperty().addListener((obs, antes, ahora) -> aplicarFiltros());
        hastaPicker.valueProperty().addListener((obs, antes, ahora) -> aplicarFiltros());
        productoCombo.valueProperty().addListener((obs, antes, ahora) -> aplicarFiltros());
    }

    /** Lo llama MainController al crear la ventana principal. */
    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
        productoCombo.setItems(empresa.getProductos());

        filtrada = new FilteredList<>(empresa.getOperaciones(), o -> true);
        SortedList<Operacion> ordenada = new SortedList<>(filtrada);
        ordenada.comparatorProperty().bind(tabla.comparatorProperty());
        tabla.setItems(ordenada);

        // el recuadro "Stock Actual" se vuelve a pintar cuando cambia el stock o el umbral de un producto
        // (la lista de productos tiene extractor, ver Empresa)
        empresa.getProductos().addListener((Observable obs) -> pintarStock());
        pintarStock();
    }

    /** "Producto 1: 105  Producto 2: 190 ..." con borde rojo en los que están en su umbral o por debajo. */
    private void pintarStock() {
        stockBox.getChildren().clear();
        for (Producto p : empresa.getProductos()) {
            Label etiqueta = new Label(p.getNombre() + ": " + p.getStock());
            etiqueta.getStyleClass().add("stock-producto");
            etiqueta.pseudoClassStateChanged(BAJO, p.bajoUmbral());
            stockBox.getChildren().add(etiqueta);
        }
    }

    private void aplicarFiltros() {
        if (filtrada == null) {
            return;
        }
        LocalDate desde = desdePicker.getValue();
        LocalDate hasta = hastaPicker.getValue();
        Producto producto = productoCombo.getValue();          // null = todos
        filtrada.setPredicate(o -> Utils.entreFechas(o.getFecha(), desde, hasta)
                                && (producto == null || o.getProducto() == producto));
    }

    @FXML
    private void handleQuitarFiltros(ActionEvent event) {
        desdePicker.setValue(null);
        hastaPicker.setValue(null);
        productoCombo.setValue(null);
    }

    // ---------- B9 - Umbrales ----------
    @FXML
    private void handleUmbrales(ActionEvent event) throws IOException {
        abrirUmbrales();
    }

    /** Público: también lo usa el menú Stock -> Umbrales… */
    public void abrirUmbrales() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("Umbrales.fxml"));
        Parent root = loader.load();
        UmbralesController controlador = loader.getController();
        controlador.initData(empresa.getProductos());

        Utils.crearModal(root, "Umbrales", tabla).showAndWait();

        if (controlador.isAceptado()) {
            List<Integer> umbrales = controlador.getUmbrales();     // en el mismo orden que los productos
            for (int i = 0; i < umbrales.size(); i++) {
                empresa.cambiarUmbral(empresa.getProductos().get(i), umbrales.get(i));
            }
        }
    }

    // ---------- B10 - Registrar pedido ----------
    @FXML
    private void handleRegistrarPedido(ActionEvent event) throws IOException {
        abrirRegistrarPedido();
    }

    /** Público: también lo usa el menú Stock -> Registrar pedido… */
    public void abrirRegistrarPedido() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("RegistrarPedido.fxml"));
        Parent root = loader.load();
        RegistrarPedidoController controlador = loader.getController();
        controlador.initData(empresa);

        Utils.crearModal(root, "Registrar pedido", tabla).showAndWait();

        if (controlador.isAceptado()) {
            Operacion compra = empresa.registrarPedido(controlador.getProveedor(), controlador.getProducto(),
                    controlador.getCantidad(), controlador.getImporte());
            Utils.mostrarInfo("Pedido registrado",
                "El stock de " + compra.getProducto() + " es ahora " + compra.getProducto().getStock()
                + ".\nSe ha generado un pago pendiente de " + compra.getImporte() + " € que vence el "
                + compra.getVencimiento().format(Utils.FORMATO_FECHA) + ".");
        }
    }
}
