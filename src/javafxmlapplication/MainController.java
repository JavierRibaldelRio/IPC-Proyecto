package javafxmlapplication;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.beans.Observable;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.layout.BorderPane;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import modelo.DatosIO;
import modelo.Empresa;
import modelo.Externo;

/**
 * Contenedor principal (el "Contenedor Principal" del diagrama de contenidos).
 * Tiene el menú y decide qué vista se ve en el center del BorderPane.
 * Reparte el objeto Empresa a las vistas que lo necesitan (sesión 6).
 * También guarda y abre los datos en un fichero CSV (sesión 8).
 */
public class MainController implements Initializable {

    @FXML private BorderPane rootPane;
    @FXML private MenuBar menuBar;
    @FXML private Menu inicioMenu, ventasMenu, stockMenu, tesoreriaMenu, externosMenu, avisosMenu, ayudaMenu;
    @FXML private Label sesionLabel;

    // las vistas (Node) y sus controladores: <fx:include fx:id="xxxView"> => campo xxxViewController
    @FXML private Node usuarioView, ventasView, stockView, globalView, pagosView, cobrosView,
                       clientesView, proveedoresView, avisosView, ayudaView;
    @FXML private UsuarioController usuarioViewController;
    @FXML private VentasController ventasViewController;
    @FXML private StockController stockViewController;
    @FXML private TesoreriaController globalViewController, pagosViewController, cobrosViewController;
    @FXML private ExternosController clientesViewController, proveedoresViewController;
    @FXML private AvisosController avisosViewController;

    private Empresa empresa;
    private Menu menuActivo;        // el menú que se ve en azul
    private File ultimoFichero;     // para que el FileChooser se abra en la misma carpeta la próxima vez

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Los menús de la barra los dibuja el "skin" de la MenuBar, que JavaFX crea al mostrar la ventana.
        // La clase CSS "activo" que pongamos ANTES de eso no llega a verse, así que cuando el skin
        // aparece (listener sobre una property, sesión 4) volvemos a marcar el menú activo.
        menuBar.skinProperty().addListener((obs, antes, ahora) -> marcarMenu(menuActivo));
    }

    /** Lo llama JavaFXMLApplication justo después de cargar MainView.fxml. */
    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
        sesionLabel.setText(empresa.getUsuarioActual().getNombreCompleto());

        // cada vista que necesita los datos recibe la empresa; las repetidas, además, su modo
        usuarioViewController.setEmpresa(empresa);
        ventasViewController.setEmpresa(empresa);
        stockViewController.setEmpresa(empresa);
        globalViewController.configurar(empresa, TesoreriaController.GLOBAL);
        pagosViewController.configurar(empresa, TesoreriaController.PAGOS);
        cobrosViewController.configurar(empresa, TesoreriaController.COBROS);
        clientesViewController.configurar(empresa, Externo.CLIENTE);
        proveedoresViewController.configurar(empresa, Externo.PROVEEDOR);
        avisosViewController.setEmpresa(empresa);

        // el menú Avisos dice cuántos avisos hay activos, y se actualiza solo
        empresa.getProductos().addListener((Observable obs) -> actualizarMenuAvisos());
        empresa.getOperaciones().addListener((Observable obs) -> actualizarMenuAvisos());
        actualizarMenuAvisos();

        mostrar(usuarioView, inicioMenu);               // vista inicial: Inicio -> Usuario
    }

    private void actualizarMenuAvisos() {
        int n = empresa.contarAvisosActivos();
        avisosMenu.setText(n == 0 ? "A_visos" : "A_visos (" + n + ")");
    }

    /** Pone la vista en el centro y marca en azul el menú al que pertenece (clase CSS "activo", sesión 9). */
    private void mostrar(Node vista, Menu menu) {
        rootPane.setCenter(vista);
        marcarMenu(menu);
    }

    private void marcarMenu(Menu menu) {
        menuActivo = menu;
        for (Menu m : menuBar.getMenus()) {
            m.getStyleClass().remove("activo");
        }
        if (menu != null) {
            menu.getStyleClass().add("activo");
        }
    }

    // ---------- Inicio ----------
    @FXML
    private void handleUsuario(ActionEvent event) {
        mostrar(usuarioView, inicioMenu);
    }

    /** Inicio -> Guardar datos…: todo el estado de la aplicación a un fichero CSV (sesión 8). */
    @FXML
    private void handleGuardar(ActionEvent event) {
        FileChooser selector = crearSelector("Guardar datos");
        selector.setInitialFileName(ultimoFichero != null ? ultimoFichero.getName() : "datos.csv");
        File fichero = selector.showSaveDialog(rootPane.getScene().getWindow());
        if (fichero == null) {                          // ha cancelado
            return;
        }
        try {
            DatosIO.guardar(empresa, fichero.toPath());
            empresa.setSinGuardar(false);
            ultimoFichero = fichero;
            Utils.mostrarInfo("Datos guardados", "Se han guardado los datos en " + fichero.getName() + ".");
        } catch (IOException e) {
            Utils.mostrarError("No se han podido guardar los datos", e.getMessage());
        }
    }

    /**
     * Inicio -> Abrir datos…: sustituye TODOS los datos por los del fichero.
     * Si el fichero está mal, no se cambia nada. Si el usuario de la sesión no está en el fichero,
     * se vuelve a la pantalla de inicio de sesión.
     */
    @FXML
    private void handleAbrir(ActionEvent event) throws IOException {
        if (empresa.isSinGuardar() && !Utils.confirmar("Abrir datos",
                "Hay cambios sin guardar que se perderán. ¿Continuar?")) {
            return;
        }
        File fichero = crearSelector("Abrir datos").showOpenDialog(rootPane.getScene().getWindow());
        if (fichero == null) {
            return;
        }
        Empresa leida;
        try {
            leida = DatosIO.cargar(fichero.toPath());
        } catch (IOException e) {
            Utils.mostrarError("No se ha podido abrir el fichero", e.getMessage());
            return;
        }
        String dni = empresa.getUsuarioActual().getDni();
        empresa.copiarDe(leida);
        ultimoFichero = fichero;
        if (empresa.recuperarSesion(dni)) {
            // se vuelve a cargar la ventana principal para que todas las vistas partan de los datos nuevos
            JavaFXMLApplication.mostrarPrincipal();
            Utils.mostrarInfo("Datos abiertos", "Se han cargado los datos de " + fichero.getName() + ".");
        } else {
            Utils.mostrarInfo("Datos abiertos", "Su usuario no está en " + fichero.getName()
                    + ".\nInicie sesión con un usuario de ese fichero.");
            JavaFXMLApplication.mostrarLogin();
        }
    }

    /** FileChooser que solo enseña ficheros .csv y empieza en la carpeta del último fichero usado. */
    private FileChooser crearSelector(String titulo) {
        FileChooser selector = new FileChooser();
        selector.setTitle(titulo);
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("Ficheros CSV", "*.csv"));
        if (ultimoFichero != null) {
            selector.setInitialDirectory(ultimoFichero.getParentFile());
        }
        return selector;
    }

    /** Inicio -> Salir. close() NO avisa a setOnCloseRequest; enviamos el mismo evento que la X (sesión 8). */
    @FXML
    private void handleSalir(ActionEvent event) {
        Window ventana = rootPane.getScene().getWindow();
        ventana.fireEvent(new WindowEvent(ventana, WindowEvent.WINDOW_CLOSE_REQUEST));
    }

    @FXML
    private void handleCerrarSesion(ActionEvent event) throws IOException {
        if (Utils.confirmar("Cerrar sesión", "¿Seguro que quiere cerrar la sesión?")) {
            empresa.cerrarSesion();
            JavaFXMLApplication.mostrarLogin();
        }
    }

    // ---------- Ventas ----------
    @FXML
    private void handleVentas(ActionEvent event) {
        mostrar(ventasView, ventasMenu);
    }

    @FXML
    private void handleRegistrarVenta(ActionEvent event) throws IOException {
        mostrar(ventasView, ventasMenu);              // la venta nueva se verá en la tabla de detrás
        ventasViewController.abrirRegistrarVenta();
    }

    // ---------- Stock ----------
    @FXML
    private void handleStock(ActionEvent event) {
        mostrar(stockView, stockMenu);
    }

    @FXML
    private void handleUmbrales(ActionEvent event) throws IOException {
        mostrar(stockView, stockMenu);
        stockViewController.abrirUmbrales();
    }

    @FXML
    private void handleRegistrarPedido(ActionEvent event) throws IOException {
        mostrar(stockView, stockMenu);
        stockViewController.abrirRegistrarPedido();
    }

    // ---------- Tesorería ----------
    @FXML
    private void handleGlobal(ActionEvent event) {
        mostrar(globalView, tesoreriaMenu);
    }

    @FXML
    private void handlePagos(ActionEvent event) {
        mostrar(pagosView, tesoreriaMenu);
    }

    @FXML
    private void handleCobros(ActionEvent event) {
        mostrar(cobrosView, tesoreriaMenu);
    }

    // ---------- Externos ----------
    @FXML
    private void handleClientes(ActionEvent event) {
        mostrar(clientesView, externosMenu);
    }

    @FXML
    private void handleProveedores(ActionEvent event) {
        mostrar(proveedoresView, externosMenu);
    }

    // ---------- Avisos ----------
    @FXML
    private void handleAvisos(ActionEvent event) {
        avisosViewController.actualizar();             // los vencimientos dependen del día de hoy
        mostrar(avisosView, avisosMenu);
    }

    // ---------- Ayuda ----------
    @FXML
    private void handleAyuda(ActionEvent event) {
        mostrar(ayudaView, ayudaMenu);
    }
}
