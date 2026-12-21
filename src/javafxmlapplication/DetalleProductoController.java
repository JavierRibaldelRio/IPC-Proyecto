package javafxmlapplication;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import modelo.Empresa;
import modelo.Externo;
import modelo.MovimientoStock;
import modelo.Producto;

/**
 * T11 - Consultar detalles del stock de un producto y T12 - Consultar la evolución de su stock.
 * Ventana modal de solo lectura: cifras del producto y una tabla con cada movimiento (venta = sale,
 * compra = entra) y el stock que quedó después. La lista la calcula Empresa.evolucionStock().
 */
public class DetalleProductoController implements Initializable {

    @FXML private Label tituloLabel;
    @FXML private HBox cifrasBox;
    @FXML private TableView<MovimientoStock> tabla;
    @FXML private TableColumn<MovimientoStock, LocalDate> fechaCol;
    @FXML private TableColumn<MovimientoStock, String> tipoCol;
    @FXML private TableColumn<MovimientoStock, Externo> externoCol;
    @FXML private TableColumn<MovimientoStock, Integer> cambioCol, stockCol;
    @FXML private Button cerrarButton;

    private Producto producto;

    /** Abre la ventana para un producto. static, como DetalleOperacionController.abrir(). */
    public static void abrir(Empresa empresa, Producto producto, Node propietario) throws IOException {
        FXMLLoader loader = new FXMLLoader(DetalleProductoController.class.getResource("DetalleProducto.fxml"));
        Parent root = loader.load();
        DetalleProductoController controlador = loader.getController();
        controlador.initData(empresa, producto);
        Utils.crearModal(root, producto.getNombre(), propietario).showAndWait();
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        fechaCol.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        fechaCol.setCellFactory(c -> new Utils.CeldaFecha<>());
        tipoCol.setCellValueFactory(new PropertyValueFactory<>("tipo"));
        externoCol.setCellValueFactory(new PropertyValueFactory<>("externo"));
        cambioCol.setCellValueFactory(new PropertyValueFactory<>("cambio"));
        stockCol.setCellValueFactory(new PropertyValueFactory<>("stockResultante"));

        // +20 en verde (entra), −5 en rojo (sale): celda propia (sesión 7)
        cambioCol.setCellFactory(c -> new TableCell<MovimientoStock, Integer>() {
            @Override
            protected void updateItem(Integer cambio, boolean empty) {
                super.updateItem(cambio, empty);
                getStyleClass().removeAll("exito", "negativo");
                if (cambio == null || empty) {
                    setText(null);
                } else {
                    setText(cambio > 0 ? "+" + cambio : "−" + (-cambio));
                    getStyleClass().add(cambio > 0 ? "exito" : "negativo");
                }
            }
        });
        // el stock resultante en rojo si quedó en el umbral o por debajo
        stockCol.setCellFactory(c -> new TableCell<MovimientoStock, Integer>() {
            @Override
            protected void updateItem(Integer stock, boolean empty) {
                super.updateItem(stock, empty);
                getStyleClass().remove("negativo");
                if (stock == null || empty) {
                    setText(null);
                } else {
                    setText(String.valueOf(stock));
                    if (stock <= producto.getUmbral()) {
                        getStyleClass().add("negativo");
                    }
                }
            }
        });
        tabla.setPlaceholder(new Label("Este producto todavía no tiene movimientos."));
        Utils.repartirColumnas(tabla);
    }

    public void initData(Empresa empresa, Producto producto) {
        this.producto = producto;
        tituloLabel.setText(producto.getNombre());
        boolean bajo = producto.bajoUmbral();
        cifrasBox.getChildren().addAll(
            Utils.cifra("stock", "STOCK ACTUAL", String.valueOf(producto.getStock()),
                    bajo ? "unidades · en su umbral o por debajo" : "unidades disponibles",
                    bajo ? Utils.MAL : Utils.DESTACADA),
            Utils.cifra("alerta", "UMBRAL MÍNIMO", String.valueOf(producto.getUmbral()),
                    "se avisa al llegar a él", Utils.NEUTRA),
            Utils.cifra("ventas", "VENDIDAS", String.valueOf(empresa.unidades(producto, true)),
                    "unidades que han salido", Utils.NEUTRA),
            Utils.cifra("mas", "COMPRADAS", String.valueOf(empresa.unidades(producto, false)),
                    "unidades que han entrado", Utils.NEUTRA));
        tabla.setItems(FXCollections.observableArrayList(empresa.evolucionStock(producto)));
    }

    @FXML
    private void handleCerrar(ActionEvent event) {
        Utils.cerrarVentana(cerrarButton);
    }
}
