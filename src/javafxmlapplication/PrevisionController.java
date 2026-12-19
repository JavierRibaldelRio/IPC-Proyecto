package javafxmlapplication;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.ResourceBundle;
import javafx.beans.Observable;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import modelo.Empresa;
import modelo.Externo;
import modelo.Operacion;

/**
 * B12 - Previsión de tesorería (T18).
 * Arriba: saldo disponible + pendiente de cobro − pendiente de pago = previsión.
 * Abajo: los cobros y pagos pendientes en orden de vencimiento, con el saldo que quedaría tras cada uno.
 * Un clic en una fila abre el detalle para registrar el cobro o el pago (como en Tesorería).
 */
public class PrevisionController implements Initializable {

    @FXML private HBox cifrasBox;
    @FXML private Label totalLabel;
    @FXML private TableView<Operacion> tabla;
    @FXML private TableColumn<Operacion, LocalDate> vencimientoCol;
    @FXML private TableColumn<Operacion, String> plazoCol, tipoCol;
    @FXML private TableColumn<Operacion, Externo> externoCol;
    @FXML private TableColumn<Operacion, Number> importeCol, saldoCol;

    private Empresa empresa;
    private FilteredList<Operacion> pendientes;
    // saldo previsto después de cada operación; se calcula en actualizar() y lo leen las celdas
    private final Map<Operacion, Integer> saldoTras = new HashMap<>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        vencimientoCol.setCellValueFactory(new PropertyValueFactory<>("vencimiento"));
        vencimientoCol.setCellFactory(c -> new Utils.CeldaFecha<>());
        externoCol.setCellValueFactory(new PropertyValueFactory<>("externo"));
        // Columnas calculadas: la lambda crea una property con el valor que se quiere ver (sesión 7)
        tipoCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isVenta() ? "Cobro" : "Pago"));
        plazoCol.setCellValueFactory(c -> new SimpleStringProperty(plazo(c.getValue())));
        importeCol.setCellValueFactory(c -> new SimpleIntegerProperty(
                c.getValue().isVenta() ? c.getValue().getImporte() : -c.getValue().getImporte()));
        saldoCol.setCellValueFactory(c -> new SimpleIntegerProperty(saldoTras.getOrDefault(c.getValue(), 0)));
        importeCol.setCellFactory(c -> new CeldaConSigno(true));
        saldoCol.setCellFactory(c -> new CeldaConSigno(false));

        tabla.setPlaceholder(new Label("No hay cobros ni pagos pendientes."));
        Utils.repartirColumnas(tabla);
        tabla.setRowFactory(t -> {
            Utils.FilaOperacion fila = new Utils.FilaOperacion();
            fila.getStyleClass().add("fila-clicable");
            fila.setOnMouseClicked(e -> {
                if (!fila.isEmpty()) {
                    try {
                        DetalleOperacionController.abrir(empresa, fila.getItem(), tabla);
                    } catch (IOException ex) {
                        Utils.mostrarError("No se ha podido abrir el detalle", ex.getMessage());
                    }
                }
            });
            return fila;
        });
    }

    /**
     * Celda de euros con signo: verde si entra dinero, rojo si sale. Para el saldo (conSigno = false)
     * solo se pinta de rojo cuando queda en negativo.
     */
    private static class CeldaConSigno extends TableCell<Operacion, Number> {
        private final boolean conSigno;

        CeldaConSigno(boolean conSigno) {
            this.conSigno = conSigno;
        }

        @Override
        protected void updateItem(Number valor, boolean empty) {
            super.updateItem(valor, empty);
            getStyleClass().removeAll("exito", "negativo");
            if (valor == null || empty) {
                setText(null);
            } else {
                int v = valor.intValue();
                setText((conSigno && v > 0 ? "+" : "") + Utils.euros(v));
                if (v < 0) {
                    getStyleClass().add("negativo");
                } else if (conSigno) {
                    getStyleClass().add("exito");
                }
            }
        }
    }

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
        // solo las pendientes, ordenadas por vencimiento (SortedList con un Comparator fijo, sesión 7)
        pendientes = new FilteredList<>(empresa.getOperaciones(), o -> !o.isRealizada());
        SortedList<Operacion> ordenadas = new SortedList<>(pendientes,
                (a, b) -> a.getVencimiento().compareTo(b.getVencimiento()));
        tabla.setItems(ordenadas);
        // cualquier cambio (venta, pedido, cobro, pago) vuelve a calcular las cifras y el saldo de cada fila
        empresa.getOperaciones().addListener((Observable obs) -> actualizar());
        actualizar();
    }

    /** "vence en 8 días", "vence hoy", "vencido hace 3 días". */
    private String plazo(Operacion o) {
        long dias = ChronoUnit.DAYS.between(LocalDate.now(), o.getVencimiento());
        if (dias == 0) {
            return "vence hoy";
        } else if (dias > 0) {
            return "vence en " + dias + (dias == 1 ? " día" : " días");
        } else {
            return "vencido hace " + (-dias) + (dias == -1 ? " día" : " días");
        }
    }

    /** Público: MainController lo llama al mostrar la vista (los plazos dependen del día de hoy). */
    public void actualizar() {
        int saldo = empresa.saldoDisponible();
        int cobros = empresa.totalPendiente(true);
        int pagos = empresa.totalPendiente(false);
        int prevision = empresa.prevision();

        // saldo + cobros − pagos = previsión, con los signos entre las tarjetas
        cifrasBox.getChildren().clear();
        anadir(Utils.cifra("monedas", "SALDO DISPONIBLE", Utils.euros(saldo), "hoy",
                saldo < 0 ? Utils.MAL : Utils.NEUTRA));
        anadirSigno("+");
        anadir(Utils.cifra("cobro", "FALTA POR COBRAR", Utils.euros(cobros),
                empresa.contarPendientes(true) + " cobros pendientes", Utils.NEUTRA));
        anadirSigno("−");
        anadir(Utils.cifra("pago", "FALTA POR PAGAR", Utils.euros(pagos),
                empresa.contarPendientes(false) + " pagos pendientes", Utils.NEUTRA));
        anadirSigno("=");
        anadir(Utils.cifra("prevision", "SALDO PREVISTO", Utils.euros(prevision),
                prevision < 0 ? "¡quedaría en negativo!" : "cuando se cobre y pague todo",
                prevision < 0 ? Utils.MAL : Utils.DESTACADA));

        // saldo previsto tras cada vencimiento, en el orden de la tabla
        saldoTras.clear();
        int acumulado = saldo;
        for (Operacion o : tabla.getItems()) {
            acumulado += o.isVenta() ? o.getImporte() : -o.getImporte();
            saldoTras.put(o, acumulado);
        }
        tabla.refresh();                     // que las celdas vuelvan a leer saldoTras
        int n = pendientes.size();
        totalLabel.setText(n + (n == 1 ? " pendiente" : " pendientes"));
    }

    private void anadir(VBox cifra) {
        cifrasBox.getChildren().add(cifra);
    }

    private void anadirSigno(String signo) {
        Label etiqueta = new Label(signo);
        etiqueta.getStyleClass().add("cifra-signo");
        cifrasBox.getChildren().add(etiqueta);
    }
}
