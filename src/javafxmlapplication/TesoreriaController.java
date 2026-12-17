package javafxmlapplication;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;
import javafx.beans.Observable;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import modelo.Empresa;
import modelo.Externo;
import modelo.Operacion;
import modelo.Producto;

/**
 * B11 - Tesorería global (T17, T18, T22, T23), B13 - Cobros (T19, T20) y B14 - Pagos (T21, T24).
 * Un solo controlador para las tres vistas: configurar() fija el modo.
 * Colores de las filas (prototipo): gris = finalizada, borde rojo = vence en 10 días o menos,
 * fondo rojo = vencida. Se hace con pseudoclases CSS (sesión 9) puestas en cada fila de la tabla.
 */
public class TesoreriaController implements Initializable {

    public static final String GLOBAL = "Global";
    public static final String COBROS = "Cobros";
    public static final String PAGOS = "Pagos";

    private static final PseudoClass FINALIZADA = PseudoClass.getPseudoClass("finalizada");
    private static final PseudoClass VENCE_PRONTO = PseudoClass.getPseudoClass("vence-pronto");
    private static final PseudoClass VENCIDA = PseudoClass.getPseudoClass("vencida");

    @FXML private Label migaLabel;
    @FXML private VBox resumenBox;
    @FXML private ToggleGroup filtroGroup;
    @FXML private ToggleButton todosToggle, segundoToggle, tercerToggle;
    @FXML private TableView<Operacion> tabla;
    @FXML private TableColumn<Operacion, String> accionCol, estadoCol;
    @FXML private TableColumn<Operacion, LocalDate> fechaCol, vencimientoCol;
    @FXML private TableColumn<Operacion, Externo> externoCol;
    @FXML private TableColumn<Operacion, Producto> productoCol;
    @FXML private TableColumn<Operacion, Integer> cantidadCol, importeCol;

    private Empresa empresa;
    private String modo;                          // GLOBAL, COBROS o PAGOS
    private FilteredList<Operacion> filtrada;

    /**
     * Fila de la tabla de tesorería. Es el mismo patrón que las celdas de la sesión 7 (ImagenTabCell):
     * se redefine updateItem(), que JavaFX llama cada vez que la fila pasa a mostrar otra operación
     * o cuando la operación cambia. Aquí, en vez de poner un texto, se activan las pseudoclases de color.
     */
    private class FilaTesoreria extends TableRow<Operacion> {
        @Override
        protected void updateItem(Operacion operacion, boolean empty) {
            super.updateItem(operacion, empty);
            boolean hay = operacion != null && !empty;
            LocalDate hoy = LocalDate.now();
            pseudoClassStateChanged(FINALIZADA, hay && operacion.isRealizada());
            pseudoClassStateChanged(VENCE_PRONTO, hay && operacion.vencePronto(hoy));
            pseudoClassStateChanged(VENCIDA, hay && operacion.estaVencida(hoy));
        }
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        accionCol.setCellValueFactory(new PropertyValueFactory<>("tipo"));
        fechaCol.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        fechaCol.setCellFactory(c -> new Utils.CeldaFecha<>());
        externoCol.setCellValueFactory(new PropertyValueFactory<>("externo"));
        productoCol.setCellValueFactory(new PropertyValueFactory<>("producto"));
        cantidadCol.setCellValueFactory(new PropertyValueFactory<>("cantidad"));
        importeCol.setCellValueFactory(new PropertyValueFactory<>("importe"));
        vencimientoCol.setCellValueFactory(new PropertyValueFactory<>("vencimiento"));
        vencimientoCol.setCellFactory(c -> new Utils.CeldaFecha<>());
        estadoCol.setCellValueFactory(c -> c.getValue().estadoProperty());   // cambia: Property
        tabla.setPlaceholder(new Label("No hay operaciones con este filtro"));

        // cada fila es una FilaTesoreria (colores) y un clic en ella abre el detalle (B7 / B15)
        tabla.setRowFactory(t -> {
            FilaTesoreria fila = new FilaTesoreria();
            fila.setOnMouseClicked(e -> {
                if (!fila.isEmpty()) {
                    abrirDetalle(fila.getItem());
                }
            });
            return fila;
        });

        // Al pulsar el botón que ya está seleccionado, el ToggleGroup lo deselecciona y no quedaría
        // ninguno: en ese caso volvemos a seleccionar el anterior.
        filtroGroup.selectedToggleProperty().addListener((obs, antes, ahora) -> {
            if (ahora == null) {
                antes.setSelected(true);
            } else {
                aplicarFiltro();
            }
        });
    }

    /** Lo llama MainController: modo es GLOBAL, COBROS o PAGOS. */
    public void configurar(Empresa empresa, String modo) {
        this.empresa = empresa;
        this.modo = modo;
        migaLabel.setText("Tesorería → " + modo);
        if (modo.equals(GLOBAL)) {
            segundoToggle.setText("Cobros");
            tercerToggle.setText("Pagos");
        } else {
            segundoToggle.setText("Pendientes");
            tercerToggle.setText(modo.equals(COBROS) ? "Cobradas" : "Pagadas");
            externoCol.setText(modo.equals(COBROS) ? "Cliente" : "Proveedor");
            accionCol.setVisible(false);              // todas son del mismo tipo: la columna sobra
        }

        filtrada = new FilteredList<>(empresa.getOperaciones());
        SortedList<Operacion> ordenada = new SortedList<>(filtrada);
        ordenada.comparatorProperty().bind(tabla.comparatorProperty());
        tabla.setItems(ordenada);
        aplicarFiltro();

        // si cambia cualquier operación (nueva, cobrada...) se recalcula el resumen
        empresa.getOperaciones().addListener((Observable obs) -> actualizarResumen());
        actualizarResumen();
    }

    /** Filtra según el modo de la vista y el botón de filtro pulsado. */
    private void aplicarFiltro() {
        if (filtrada == null) {
            return;
        }
        boolean segundo = segundoToggle.isSelected();
        boolean tercero = tercerToggle.isSelected();
        filtrada.setPredicate(o -> {
            if (modo.equals(GLOBAL)) {                 // Todos / Cobros / Pagos
                return (!segundo || o.isVenta()) && (!tercero || !o.isVenta());
            }
            boolean delModo = modo.equals(COBROS) ? o.isVenta() : !o.isVenta();
            return delModo                             // Todos / Pendientes / Cobradas-Pagadas
                && (!segundo || !o.isRealizada())
                && (!tercero || o.isRealizada());
        });
    }

    /** Recuadro de arriba a la izquierda: totales del año, saldo y previsión (B11, B12). */
    private void actualizarResumen() {
        resumenBox.getChildren().clear();
        int anio = LocalDate.now().getYear();
        if (modo.equals(GLOBAL)) {
            int cobros = empresa.totalRealizadoEnAnio(true, anio);
            int pagos = empresa.totalRealizadoEnAnio(false, anio);
            anadirLinea("Año actual (" + anio + ")", "seccion");
            anadirLinea("Cobros: " + cobros + " €    Pagos: " + pagos + " €    Total: " + (cobros - pagos) + " €", null);
            int saldo = empresa.saldoDisponible();
            int prevision = empresa.prevision();
            anadirLinea("Saldo disponible: " + saldo + " €", saldo < 0 ? "negativo" : null);
            anadirLinea("Previsión (cobrando y pagando lo pendiente): " + prevision + " €",
                        prevision < 0 ? "negativo" : null);
        } else {
            boolean cobros = modo.equals(COBROS);
            anadirLinea(cobros ? "Cobros" : "Pagos", "seccion");
            anadirLinea("Pendientes: " + empresa.contarPendientes(cobros) + "  ("
                        + empresa.totalPendiente(cobros) + " €)", null);
            anadirLinea((cobros ? "Cobrado" : "Pagado") + " en " + anio + ": "
                        + empresa.totalRealizadoEnAnio(cobros, anio) + " €", null);
        }
    }

    private void anadirLinea(String texto, String claseCss) {
        Label linea = new Label(texto);
        if (claseCss != null) {
            linea.getStyleClass().add(claseCss);
        }
        resumenBox.getChildren().add(linea);
    }

    private void abrirDetalle(Operacion operacion) {
        try {
            DetalleOperacionController.abrir(empresa, operacion, tabla);
        } catch (IOException e) {
            Utils.mostrarError("No se ha podido abrir el detalle", e.getMessage());
        }
    }
}
