package javafxmlapplication;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;
import javafx.beans.Observable;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import modelo.Empresa;
import modelo.Externo;
import modelo.Operacion;
import modelo.Producto;

/**
 * B11 - Tesorería global (T17), B13 - Cobros (T19, T21, T23, T25) y B14 - Pagos (T20, T22, T24, T26).
 * Un solo controlador para las tres vistas: configurar() fija el modo.
 * Colores de las filas (prototipo): gris = finalizada, borde rojo = vence en 10 días o menos,
 * fondo rojo = vencida. Lo hace Utils.FilaOperacion con pseudoclases CSS (sesión 9).
 */
public class TesoreriaController implements Initializable {

    public static final String GLOBAL = "Global";
    public static final String COBROS = "Cobros";
    public static final String PAGOS = "Pagos";

    @FXML private Label migaLabel, tituloLabel, totalLabel;
    @FXML private HBox resumenBox;
    @FXML private ToggleGroup filtroGroup;
    @FXML private ToggleButton todosToggle, segundoToggle, tercerToggle;
    @FXML private DatePicker desdePicker, hastaPicker;
    @FXML private Button quitarButton;
    @FXML private TableView<Operacion> tabla;
    @FXML private TableColumn<Operacion, String> accionCol, estadoCol;
    @FXML private TableColumn<Operacion, LocalDate> fechaCol, vencimientoCol;
    @FXML private TableColumn<Operacion, Externo> externoCol;
    @FXML private TableColumn<Operacion, Producto> productoCol;
    @FXML private TableColumn<Operacion, Integer> cantidadCol, importeCol;

    private Empresa empresa;
    private String modo;                          // GLOBAL, COBROS o PAGOS
    private FilteredList<Operacion> filtrada;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        accionCol.setCellValueFactory(new PropertyValueFactory<>("tipo"));
        fechaCol.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        fechaCol.setCellFactory(c -> new Utils.CeldaFecha<>());
        externoCol.setCellValueFactory(new PropertyValueFactory<>("externo"));
        productoCol.setCellValueFactory(new PropertyValueFactory<>("producto"));
        cantidadCol.setCellValueFactory(new PropertyValueFactory<>("cantidad"));
        importeCol.setCellValueFactory(new PropertyValueFactory<>("importe"));
        importeCol.setCellFactory(c -> new Utils.CeldaEuros<>());
        vencimientoCol.setCellValueFactory(new PropertyValueFactory<>("vencimiento"));
        vencimientoCol.setCellFactory(c -> new Utils.CeldaFecha<>());
        estadoCol.setCellValueFactory(c -> c.getValue().estadoProperty());   // cambia: Property
        estadoCol.setCellFactory(c -> new Utils.CeldaEstado<>());
        tabla.setPlaceholder(new Label("No hay operaciones con estos filtros."));

        // cada fila es una FilaOperacion (colores) y un clic en ella abre el detalle (B7 / B15)
        tabla.setRowFactory(t -> {
            Utils.FilaOperacion fila = new Utils.FilaOperacion();
            fila.getStyleClass().add("fila-clicable");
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

        // filtro de fechas: sin fechas futuras ni periodos al revés (Desde posterior a Hasta)
        Utils.filtroDesdeHasta(desdePicker, hastaPicker);
        desdePicker.valueProperty().addListener((obs, antes, ahora) -> aplicarFiltro());
        hastaPicker.valueProperty().addListener((obs, antes, ahora) -> aplicarFiltro());
        quitarButton.setDisable(true);                 // al principio no hay filtros que quitar
    }

    /** Lo llama MainController: modo es GLOBAL, COBROS o PAGOS. */
    public void configurar(Empresa empresa, String modo) {
        this.empresa = empresa;
        this.modo = modo;
        migaLabel.setText("Tesorería  ›  " + modo);
        if (modo.equals(GLOBAL)) {
            tituloLabel.setText("Tesorería global");
            segundoToggle.setText("Cobros");
            tercerToggle.setText("Pagos");
        } else {
            tituloLabel.setText(modo);
            segundoToggle.setText("Pendientes");
            tercerToggle.setText(modo.equals(COBROS) ? "Cobradas" : "Pagadas");
            externoCol.setText(modo.equals(COBROS) ? "Cliente" : "Proveedor");
            accionCol.setVisible(false);              // todas son del mismo tipo: la columna sobra
        }
        Utils.repartirColumnas(tabla);                 // después de ocultar la columna que sobra

        filtrada = new FilteredList<>(empresa.getOperaciones());
        SortedList<Operacion> ordenada = new SortedList<>(filtrada);
        ordenada.comparatorProperty().bind(tabla.comparatorProperty());
        tabla.setItems(ordenada);
        aplicarFiltro();
        filtrada.addListener((Observable obs) -> {
            int n = filtrada.size();
            totalLabel.setText(n + (n == 1 ? " operación" : " operaciones"));
        });
        totalLabel.setText(filtrada.size() + " operaciones");

        // si cambia cualquier operación (nueva, cobrada...) se recalcula el resumen
        empresa.getOperaciones().addListener((Observable obs) -> actualizarResumen());
        actualizarResumen();
    }

    /** Filtra según el modo de la vista, el botón de filtro pulsado y las fechas Desde / Hasta. */
    private void aplicarFiltro() {
        if (filtrada == null) {
            return;
        }
        boolean segundo = segundoToggle.isSelected();
        boolean tercero = tercerToggle.isSelected();
        LocalDate desde = desdePicker.getValue();       // null = sin límite
        LocalDate hasta = hastaPicker.getValue();
        filtrada.setPredicate(o -> {
            if (!Utils.entreFechas(o.getFecha(), desde, hasta)) {
                return false;
            }
            if (modo.equals(GLOBAL)) {                 // Todos / Cobros / Pagos
                return (!segundo || o.isVenta()) && (!tercero || !o.isVenta());
            }
            boolean delModo = modo.equals(COBROS) ? o.isVenta() : !o.isVenta();
            return delModo                             // Todos / Pendientes / Cobradas-Pagadas
                && (!segundo || !o.isRealizada())
                && (!tercero || o.isRealizada());
        });
        quitarButton.setDisable(desde == null && hasta == null && todosToggle.isSelected());
    }

    /** Quitar filtros: sin fechas y con el botón "Todos" pulsado. */
    @FXML
    private void handleQuitarFiltros(ActionEvent event) {
        desdePicker.setValue(null);
        hastaPicker.setValue(null);
        todosToggle.setSelected(true);
    }

    /** Tarjetas de cifras de arriba (B11: año actual y saldo; B13/B14: pendientes y vencidos). */
    private void actualizarResumen() {
        resumenBox.getChildren().clear();
        int anio = LocalDate.now().getYear();
        if (modo.equals(GLOBAL)) {
            int cobros = empresa.totalRealizadoEnAnio(true, anio);
            int pagos = empresa.totalRealizadoEnAnio(false, anio);
            int saldo = empresa.saldoDisponible();
            anadirCifra("cobro", "COBRADO EN " + anio, Utils.euros(cobros), "dinero que ha entrado", Utils.NEUTRA);
            anadirCifra("pago", "PAGADO EN " + anio, Utils.euros(pagos), "dinero que ha salido", Utils.NEUTRA);
            anadirCifra("tesoreria", "RESULTADO " + anio, Utils.euros(cobros - pagos),
                    cobros - pagos < 0 ? "este año se ha pagado más de lo cobrado" : "cobrado − pagado",
                    cobros - pagos < 0 ? Utils.MAL : Utils.BIEN);
            anadirCifra("monedas", "SALDO DISPONIBLE", Utils.euros(saldo),
                    saldo < 0 ? "¡en negativo!" : "con todo lo cobrado y pagado", saldo < 0 ? Utils.MAL : Utils.DESTACADA);
        } else {
            boolean cobros = modo.equals(COBROS);
            int vencidas = empresa.contarVencidas(cobros);
            int pronto = empresa.contarVencenPronto(cobros);
            int pendientes = empresa.contarPendientes(cobros);
            anadirCifra(cobros ? "cobro" : "pago", cobros ? "PENDIENTE DE COBRO" : "PENDIENTE DE PAGO",
                    Utils.euros(empresa.totalPendiente(cobros)),
                    pendientes + (cobros ? (pendientes == 1 ? " cobro sin cobrar" : " cobros sin cobrar")
                                         : (pendientes == 1 ? " pago sin pagar" : " pagos sin pagar")), Utils.DESTACADA);
            anadirCifra("reloj", "VENCEN EN 10 DÍAS", String.valueOf(pronto),
                    pronto == 0 ? "ninguno a punto de vencer" : pronto == 1 ? "operación por atender" : "operaciones por atender",
                    pronto > 0 ? Utils.ATENCION : Utils.BIEN);
            anadirCifra("alerta", "VENCIDOS", String.valueOf(vencidas),
                    vencidas == 0 ? "todo dentro de plazo" : vencidas == 1 ? "fuera de plazo" : "fuera de plazo",
                    vencidas > 0 ? Utils.MAL : Utils.BIEN);
            anadirCifra("check", (cobros ? "COBRADO EN " : "PAGADO EN ") + anio,
                    Utils.euros(empresa.totalRealizadoEnAnio(cobros, anio)), "ya realizados", Utils.NEUTRA);
        }
    }

    /** Añade una tarjeta de cifra (Utils.cifra) a la fila de arriba. */
    private void anadirCifra(String icono, String titulo, String valor, String nota, String tono) {
        resumenBox.getChildren().add(Utils.cifra(icono, titulo, valor, nota, tono));
    }

    private void abrirDetalle(Operacion operacion) {
        try {
            DetalleOperacionController.abrir(empresa, operacion, tabla);
        } catch (IOException e) {
            Utils.mostrarError("No se ha podido abrir el detalle", e.getMessage());
        }
    }
}
