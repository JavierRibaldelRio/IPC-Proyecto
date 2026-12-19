package javafxmlapplication;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;
import javafx.beans.Observable;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import modelo.Empresa;
import modelo.Externo;
import modelo.Operacion;
import modelo.Producto;
import modelo.Usuario;

/**
 * Inicio → Resumen: la pantalla que se ve al iniciar sesión. Muestra lo que le importa a cada rol:
 *   - Administrador: ventas del mes, saldo, lo que falta por cobrar y por pagar.
 *   - Ventas: ventas del mes y de hoy, lo que falta por cobrar y los cobros vencidos.
 *   - Almacén: productos bajo su umbral, unidades en stock, lo que falta por pagar y los pagos vencidos.
 * Debajo, las últimas operaciones de su área, accesos rápidos y sus avisos.
 * Para ir a otras pantallas necesita el MainController (setMain, como en ContenedorIPO).
 */
public class ResumenController implements Initializable {

    @FXML private Label saludoLabel, fechaLabel, rolLabel, ultimasLabel;
    @FXML private HBox cifrasBox;
    @FXML private VBox avisosBox;
    @FXML private GridPane accesosGrid;
    @FXML private TableView<Operacion> tabla;
    @FXML private TableColumn<Operacion, LocalDate> fechaCol;
    @FXML private TableColumn<Operacion, String> tipoCol, estadoCol;
    @FXML private TableColumn<Operacion, Externo> externoCol;
    @FXML private TableColumn<Operacion, Integer> importeCol;

    private Empresa empresa;
    private MainController main;
    private Usuario usuario;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        fechaCol.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        fechaCol.setCellFactory(c -> new Utils.CeldaFecha<>());
        tipoCol.setCellValueFactory(new PropertyValueFactory<>("tipo"));
        externoCol.setCellValueFactory(new PropertyValueFactory<>("externo"));
        importeCol.setCellValueFactory(new PropertyValueFactory<>("importe"));
        importeCol.setCellFactory(c -> new Utils.CeldaEuros<>());
        estadoCol.setCellValueFactory(c -> c.getValue().estadoProperty());
        estadoCol.setCellFactory(c -> new Utils.CeldaEstado<>());
        tabla.setPlaceholder(new Label("Todavía no hay operaciones."));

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

    /** Lo llama MainController al crear la ventana principal. */
    public void setEmpresa(Empresa empresa, MainController main) {
        this.empresa = empresa;
        this.main = main;
        this.usuario = empresa.getUsuarioActual();
        rolLabel.setText(usuario.getRol());

        // las operaciones de su área (FilteredList, sesión 7), la más reciente arriba (SortedList)
        FilteredList<Operacion> suyas = new FilteredList<>(empresa.getOperaciones(),
                o -> o.isVenta() ? usuario.puedeVentas() : usuario.puedeAlmacen());
        tabla.setItems(new SortedList<>(suyas, (a, b) -> b.getFecha().compareTo(a.getFecha())));
        ultimasLabel.setText(usuario.esAdmin() ? "Últimas operaciones"
                : usuario.puedeVentas() ? "Últimas ventas" : "Últimos pedidos");
        if (!usuario.esAdmin()) {
            tipoCol.setVisible(false);                  // todas son del mismo tipo
            externoCol.setText(usuario.puedeVentas() ? "Cliente" : "Proveedor");
        }
        Utils.repartirColumnas(tabla);                  // después de ocultar: reparte entre las visibles

        crearAccesos();

        // las cifras y los avisos se recalculan solos cuando cambia algo (listener, sesión 4)
        empresa.getOperaciones().addListener((Observable obs) -> actualizar());
        empresa.getProductos().addListener((Observable obs) -> actualizar());
        actualizar();
    }

    /** Público: MainController lo llama al mostrar la vista (las cifras del mes dependen de hoy). */
    public void actualizar() {
        LocalDate hoy = LocalDate.now();
        int hora = LocalTime.now().getHour();
        String saludo = hora < 14 ? "Buenos días" : hora < 21 ? "Buenas tardes" : "Buenas noches";
        saludoLabel.setText(saludo + ", " + usuario.getNombre());
        // "miércoles, 17 de diciembre de 2026" (el Locale es-ES lo pone JavaFXMLApplication.start)
        String fecha = hoy.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy"));
        fechaLabel.setText(fecha.substring(0, 1).toUpperCase() + fecha.substring(1) + ". Esto es lo más importante de hoy.");

        cifrasBox.getChildren().clear();
        if (usuario.esAdmin()) {
            cifraVentasMes(hoy);
            int saldo = empresa.saldoDisponible();
            int prevision = empresa.prevision();
            cifrasBox.getChildren().add(Utils.clicable(
                    Utils.cifra("monedas", "SALDO DISPONIBLE", Utils.euros(saldo),
                            "previsto: " + Utils.euros(prevision), saldo < 0 ? Utils.MAL : Utils.DESTACADA),
                    "Ver la previsión de tesorería", e -> main.mostrarPrevision()));
            cifraPendiente(true);
            cifraPendiente(false);
        } else if (usuario.puedeVentas()) {
            cifraVentasMes(hoy);
            int hoyN = 0;
            for (Operacion o : empresa.getOperaciones()) {
                if (o.isVenta() && o.getFecha().equals(hoy)) {
                    hoyN++;
                }
            }
            cifrasBox.getChildren().add(Utils.clicable(
                    Utils.cifra("check", "VENTAS DE HOY", String.valueOf(hoyN),
                            hoyN == 1 ? "venta registrada hoy" : "ventas registradas hoy", Utils.NEUTRA),
                    "Ver las ventas", e -> main.mostrarVentas()));
            cifraPendiente(true);
            cifraVencidas(true);
        } else {
            int bajos = empresa.productosBajoUmbral().size();
            int unidades = 0;
            for (Producto p : empresa.getProductos()) {
                unidades += p.getStock();
            }
            cifrasBox.getChildren().add(Utils.clicable(
                    Utils.cifra("alerta", "BAJO UMBRAL", String.valueOf(bajos),
                            bajos == 0 ? "todos los productos por encima" : bajos == 1 ? "producto por reponer" : "productos por reponer",
                            bajos > 0 ? Utils.MAL : Utils.BIEN),
                    "Ver el stock", e -> main.mostrarStock()));
            cifrasBox.getChildren().add(Utils.clicable(
                    Utils.cifra("stock", "UNIDADES EN STOCK", String.valueOf(unidades),
                            "entre " + empresa.getProductos().size() + " productos", Utils.DESTACADA),
                    "Ver el stock", e -> main.mostrarStock()));
            cifraPendiente(false);
            cifraVencidas(false);
        }
        pintarAvisos();
    }

    private void cifraVentasMes(LocalDate hoy) {
        int n = empresa.contarOperacionesEnMes(true, hoy);
        cifrasBox.getChildren().add(Utils.clicable(
                Utils.cifra("ventas", "VENTAS DE " + hoy.format(DateTimeFormatter.ofPattern("MMMM")).toUpperCase(),
                        Utils.euros(empresa.totalOperacionesEnMes(true, hoy)),
                        n + (n == 1 ? " venta este mes" : " ventas este mes"), Utils.NEUTRA),
                "Ver las ventas", e -> main.mostrarVentas()));
    }

    /** Lo que falta por cobrar (cobros = true) o por pagar; ámbar si hay alguno vencido. */
    private void cifraPendiente(boolean cobros) {
        int n = empresa.contarPendientes(cobros);
        int vencidas = empresa.contarVencidas(cobros);
        String nota = n + (cobros ? (n == 1 ? " cobro" : " cobros") : (n == 1 ? " pago" : " pagos"))
                + (vencidas > 0 ? " · " + vencidas + (vencidas == 1 ? " vencido" : " vencidos") : "");
        EventHandler<MouseEvent> ir = cobros ? e -> main.mostrarCobros() : e -> main.mostrarPagos();
        cifrasBox.getChildren().add(Utils.clicable(
                Utils.cifra(cobros ? "cobro" : "pago", cobros ? "FALTA POR COBRAR" : "FALTA POR PAGAR",
                        Utils.euros(empresa.totalPendiente(cobros)), nota, vencidas > 0 ? Utils.ATENCION : Utils.NEUTRA),
                cobros ? "Ver los cobros" : "Ver los pagos", ir));
    }

    private void cifraVencidas(boolean cobros) {
        int vencidas = empresa.contarVencidas(cobros);
        int pronto = empresa.contarVencenPronto(cobros);
        EventHandler<MouseEvent> ir = cobros ? e -> main.mostrarCobros() : e -> main.mostrarPagos();
        cifrasBox.getChildren().add(Utils.clicable(
                Utils.cifra("alerta", cobros ? "COBROS VENCIDOS" : "PAGOS VENCIDOS", String.valueOf(vencidas),
                        pronto + " más vencen en 10 días", vencidas > 0 ? Utils.MAL : Utils.BIEN),
                cobros ? "Ver los cobros" : "Ver los pagos", ir));
    }

    /** Botones de acceso rápido: solo los que el rol puede usar. */
    private void crearAccesos() {
        accesosGrid.getChildren().clear();
        if (usuario.puedeVentas()) {
            anadirAcceso("Registrar Venta", "ventas", accesosGrid.getChildren().isEmpty(), e -> {
                try {
                    main.registrarVenta();
                } catch (IOException ex) {
                    Utils.mostrarError("No se ha podido abrir la ventana", ex.getMessage());
                }
            });
        }
        if (usuario.puedeAlmacen()) {
            anadirAcceso("Registrar Pedido", "stock", accesosGrid.getChildren().isEmpty(), e -> {
                try {
                    main.registrarPedido();
                } catch (IOException ex) {
                    Utils.mostrarError("No se ha podido abrir la ventana", ex.getMessage());
                }
            });
        }
        if (usuario.puedeVentas()) {
            anadirAcceso("Registrar Cliente", "usuario", false, e -> {
                try {
                    main.registrarCliente();
                } catch (IOException ex) {
                    Utils.mostrarError("No se ha podido abrir la ventana", ex.getMessage());
                }
            });
        }
        if (usuario.puedeAlmacen()) {
            anadirAcceso("Registrar Proveedor", "externos", false, e -> {
                try {
                    main.registrarProveedor();
                } catch (IOException ex) {
                    Utils.mostrarError("No se ha podido abrir la ventana", ex.getMessage());
                }
            });
        }
    }

    /** El primer acceso es el botón principal (relleno); los demás, secundarios. */
    private void anadirAcceso(String texto, String icono, boolean principal, EventHandler<ActionEvent> accion) {
        Button boton = new Button(texto.replace("Registrar ", ""), Utils.icono(icono + (principal ? "-blanco" : "-teal"), 16));
        boton.setTooltip(new Tooltip(texto + "…"));
        boton.getStyleClass().add(principal ? "primario" : "secundario");
        boton.setMaxWidth(Double.MAX_VALUE);
        boton.setAlignment(Pos.CENTER_LEFT);
        boton.setGraphicTextGap(6);
        boton.setOnAction(accion);
        int n = accesosGrid.getChildren().size();
        accesosGrid.add(boton, n % 2, n / 2);          // dos columnas: 0 1 / 0 1
    }

    /** Una línea por cada aviso activo del rol; si no hay ninguno, "Todo en orden". */
    private void pintarAvisos() {
        avisosBox.getChildren().clear();
        boolean cobros = usuario.puedeVentas();
        boolean pagos = usuario.puedeAlmacen();
        if (pagos) {
            for (Producto p : empresa.productosBajoUmbral()) {
                anadirAviso("stock", Utils.MAL, p.getNombre() + " bajo su umbral",
                        p.getStock() + " uds. · umbral " + p.getUmbral(), e -> main.mostrarStock());
            }
        }
        int vencidas = empresa.contarVencidas(cobros, pagos);
        if (vencidas > 0) {
            anadirAviso("alerta", Utils.MAL, vencidas + (vencidas == 1 ? " vencimiento pasado" : " vencimientos pasados"),
                    "pendientes fuera de plazo", e -> main.mostrarTesoreria());
        }
        int pronto = empresa.contarVencenPronto(cobros, pagos);
        if (pronto > 0) {
            anadirAviso("reloj", Utils.ATENCION, pronto + (pronto == 1 ? " vence pronto" : " vencen pronto"),
                    "en los próximos 10 días", e -> main.mostrarTesoreria());
        }
        if (usuario.esAdmin() && empresa.saldoDisponible() < 0) {
            anadirAviso("monedas", Utils.MAL, "Saldo negativo", Utils.euros(empresa.saldoDisponible()),
                    e -> main.mostrarPrevision());
        }
        if (avisosBox.getChildren().isEmpty()) {
            anadirAviso("check", Utils.BIEN, "Todo en orden", "no hay avisos activos", e -> main.mostrarAvisos());
        }
        // caben 2 líneas; el resto se resume en un enlace a la pantalla de Avisos
        int sobran = avisosBox.getChildren().size() - 2;
        if (sobran > 0) {
            avisosBox.getChildren().remove(2, avisosBox.getChildren().size());
            Button mas = new Button("y " + sobran + (sobran == 1 ? " aviso más  ›" : " avisos más  ›"));
            mas.getStyleClass().add("enlace");
            mas.setOnAction(e -> main.mostrarAvisos());
            avisosBox.getChildren().add(mas);
        }
    }

    /** Línea de aviso: icono en un círculo de color, título y detalle, y una flecha. Un clic lleva a su pantalla. */
    private void anadirAviso(String icono, String tono, String titulo, String detalle, EventHandler<MouseEvent> ir) {
        StackPane circulo = new StackPane(Utils.icono(icono + "-blanco", 14));
        circulo.getStyleClass().add("cifra-icono");
        Label tituloLabel = new Label(titulo);
        tituloLabel.getStyleClass().add("aviso-titulo");
        Label detalleLabel = new Label(detalle);
        detalleLabel.getStyleClass().add("nota");
        VBox textos = new VBox(0, tituloLabel, detalleLabel);
        HBox.setHgrow(textos, Priority.ALWAYS);
        Label flecha = new Label("›");
        flecha.getStyleClass().add("cifra-flecha");
        HBox linea = new HBox(10, circulo, textos, flecha);
        linea.setAlignment(Pos.CENTER_LEFT);
        linea.setMinHeight(Region.USE_PREF_SIZE);
        linea.getStyleClass().addAll("aviso-linea", tono);
        linea.setOnMouseClicked(ir);
        avisosBox.getChildren().add(linea);
    }

    // ---------- enlaces ----------
    @FXML
    private void handleVerTesoreria(ActionEvent event) {
        main.mostrarTesoreria();
    }

    @FXML
    private void handleVerAvisos(ActionEvent event) {
        main.mostrarAvisos();
    }
}
