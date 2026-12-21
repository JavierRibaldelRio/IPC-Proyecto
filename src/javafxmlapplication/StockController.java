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
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableCell;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import modelo.Empresa;
import modelo.Externo;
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
    @FXML private Label subtituloLabel;
    @FXML private Button umbralesButton, pedidoButton;
    @FXML private DatePicker desdePicker, hastaPicker;
    @FXML private ComboBox<Producto> productoCombo;
    @FXML private TableView<Operacion> tabla;
    @FXML private TableColumn<Operacion, String> accionCol;
    @FXML private TableColumn<Operacion, LocalDate> fechaCol;
    @FXML private TableColumn<Operacion, Externo> externoCol;
    @FXML private TableColumn<Operacion, Producto> productoCol;
    @FXML private TableColumn<Operacion, Integer> cantidadCol, importeCol;
    @FXML private Label totalLabel;
    @FXML private Button quitarButton;

    private Empresa empresa;
    private FilteredList<Operacion> filtrada;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        accionCol.setCellValueFactory(new PropertyValueFactory<>("tipo"));
        fechaCol.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        fechaCol.setCellFactory(c -> new Utils.CeldaFecha<>());          // dd/MM/aaaa (sesión 7)
        externoCol.setCellValueFactory(new PropertyValueFactory<>("externo"));
        productoCol.setCellValueFactory(new PropertyValueFactory<>("producto"));
        cantidadCol.setCellValueFactory(new PropertyValueFactory<>("cantidad"));
        importeCol.setCellValueFactory(new PropertyValueFactory<>("importe"));
        importeCol.setCellFactory(c -> new Utils.CeldaEuros<>());
        // Unidades con signo: las compras ENTRAN (+, verde) y las ventas SALEN (−, rojo).
        // Celda propia como las de la sesión 7: updateItem decide el texto y el color.
        cantidadCol.setCellFactory(c -> new TableCell<Operacion, Integer>() {
            @Override
            protected void updateItem(Integer cantidad, boolean empty) {
                super.updateItem(cantidad, empty);
                getStyleClass().removeAll("exito", "negativo");
                Operacion o = getTableRow() == null ? null : getTableRow().getItem();
                if (cantidad == null || empty || o == null) {
                    setText(null);
                } else {
                    setText((o.isVenta() ? "−" : "+") + cantidad);
                    getStyleClass().add(o.isVenta() ? "negativo" : "exito");
                }
            }
        });
        tabla.setPlaceholder(new Label("No hay movimientos con estos filtros."));
        Utils.repartirColumnas(tabla);

        // cualquier cambio en un filtro vuelve a calcular qué filas se ven
        // sin fechas futuras ni periodos al revés (Desde posterior a Hasta)
        Utils.filtroDesdeHasta(desdePicker, hastaPicker);
        desdePicker.valueProperty().addListener((obs, antes, ahora) -> aplicarFiltros());
        hastaPicker.valueProperty().addListener((obs, antes, ahora) -> aplicarFiltros());
        productoCombo.valueProperty().addListener((obs, antes, ahora) -> aplicarFiltros());
    }

    /**
     * Perfil Ventas: puede consultar el stock (para saber cuánto puede vender) pero no cambiarlo.
     * Se ocultan Umbrales y Registrar Pedido; setManaged(false) hace que no dejen hueco.
     */
    public void setSoloConsulta(boolean soloConsulta) {
        umbralesButton.setVisible(!soloConsulta);
        umbralesButton.setManaged(!soloConsulta);
        pedidoButton.setVisible(!soloConsulta);
        pedidoButton.setManaged(!soloConsulta);
        if (soloConsulta) {
            subtituloLabel.setText("Solo consulta: unidades disponibles para vender. "
                    + "Haga clic en un producto para ver cómo ha evolucionado su stock.");
        }
    }

    /** Lo llama MainController al crear la ventana principal. */
    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
        productoCombo.setItems(empresa.getProductos());

        filtrada = new FilteredList<>(empresa.getOperaciones(), o -> true);
        SortedList<Operacion> ordenada = new SortedList<>(filtrada);
        ordenada.comparatorProperty().bind(tabla.comparatorProperty());
        tabla.setItems(ordenada);
        filtrada.addListener((Observable obs) -> {
            int n = filtrada.size();
            totalLabel.setText(n + (n == 1 ? " movimiento" : " movimientos"));
        });
        totalLabel.setText(filtrada.size() + " movimientos");
        quitarButton.setDisable(true);

        // el recuadro "Stock Actual" se vuelve a pintar cuando cambia el stock o el umbral de un producto
        // (la lista de productos tiene extractor, ver Empresa)
        empresa.getProductos().addListener((Observable obs) -> pintarStock());
        pintarStock();
    }

    /**
     * Stock actual: una tarjeta por producto (nombre, unidades, umbral) creada por código, porque el número
     * de productos lo dice la lista. Las que están en su umbral o por debajo llevan la pseudoclase ":bajo"
     * (borde rojo) y la etiqueta "Bajo umbral". Un clic en la tarjeta abre la evolución del producto (sesión 3).
     */
    private void pintarStock() {
        stockBox.getChildren().clear();
        for (Producto p : empresa.getProductos()) {
            Label nombre = new Label(p.getNombre());
            nombre.getStyleClass().add("cifra-titulo");
            Label unidades = new Label(String.valueOf(p.getStock()));
            unidades.getStyleClass().add("cifra-valor");
            Label umbral = new Label("unidades · umbral " + p.getUmbral());
            umbral.getStyleClass().add("cifra-nota");

            HBox arriba = new HBox(8, nombre);
            arriba.setMinHeight(22);                         // misma altura con y sin la etiqueta "Bajo umbral"
            if (p.bajoUmbral()) {
                Label aviso = new Label("Bajo umbral");
                aviso.getStyleClass().addAll("etiqueta", "vencida");
                arriba.getChildren().add(aviso);
            }
            VBox tarjeta = new VBox(2, arriba, unidades, umbral);
            tarjeta.getStyleClass().add("stock-producto");
            tarjeta.pseudoClassStateChanged(BAJO, p.bajoUmbral());
            tarjeta.setPrefWidth(200);
            Tooltip.install(tarjeta, new Tooltip("Ver la evolución del stock de " + p.getNombre()));
            tarjeta.setOnMouseClicked(e -> abrirDetalleProducto(p));
            HBox.setHgrow(tarjeta, Priority.ALWAYS);       // las tarjetas se reparten el ancho
            tarjeta.setMaxWidth(Double.MAX_VALUE);
            stockBox.getChildren().add(tarjeta);
        }
    }

    /** T11/T12: ventana con los datos del producto y la evolución de su stock. */
    public void abrirDetalleProducto(Producto producto) {
        try {
            DetalleProductoController.abrir(empresa, producto, tabla);
        } catch (IOException e) {
            Utils.mostrarError("No se ha podido abrir el detalle", e.getMessage());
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
        quitarButton.setDisable(desde == null && hasta == null && producto == null);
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
            int bajos = empresa.productosBajoUmbral().size();
            Utils.avisar("Umbrales guardados", bajos == 0 ? "ningún producto está bajo su umbral"
                    : bajos + (bajos == 1 ? " producto está" : " productos están") + " en su umbral o por debajo");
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
            handleQuitarFiltros(null);
            tabla.getSelectionModel().select(compra);
            tabla.scrollTo(compra);
            Utils.avisar("Pedido registrado", compra.getCantidad() + " × " + compra.getProducto() + " a "
                + compra.getExterno() + "  ·  stock: " + compra.getProducto().getStock() + " unidades  ·  "
                + Utils.euros(compra.getImporte()) + " a pagar antes del "
                + compra.getVencimiento().format(Utils.FORMATO_FECHA));
        }
    }
}
