package javafxmlapplication;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;
import javafx.beans.Observable;
import javafx.css.Styleable;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import modelo.DatosIO;
import modelo.Empresa;
import modelo.Externo;
import modelo.Usuario;

/**
 * Contenedor principal (el "Contenedor Principal" del diagrama de contenidos).
 * Tiene el menú y decide qué vista se ve en el center del BorderPane.
 * Reparte el objeto Empresa a las vistas que lo necesitan (sesión 6).
 * También guarda y abre los datos en un fichero CSV (sesión 8).
 * Según el rol del usuario oculta las opciones que no le corresponden (aplicarPermisos).
 */
public class MainController implements Initializable {

    @FXML private BorderPane rootPane;
    @FXML private MenuBar menuBar, usuarioBar;
    @FXML private Menu inicioMenu, ventasMenu, stockMenu, tesoreriaMenu, externosMenu, usuarioMenu;
    @FXML private MenuItem rolItem, globalItem, cobrosItem, pagosItem, previsionItem, todosItem, clientesItem, proveedoresItem,
                             umbralesItem, pedidoItem, gestionItem;
    @FXML private SeparatorMenuItem previsionSep;
    @FXML private Button avisosButton, ayudaButton;
    @FXML private Label mensajeLabel, detalleLabel, sinGuardarLabel;
    @FXML private HBox confirmacionBox;                             // banda verde: "✔ Venta registrada ..."
    @FXML private Label confirmacionLabel, confirmacionDetalleLabel;

    // las vistas (Node) y sus controladores: <fx:include fx:id="xxxView"> => campo xxxViewController
    @FXML private Node resumenView, usuarioView, usuariosView, ventasView, stockView, globalView, pagosView, cobrosView,
                       previsionView, todosView, clientesView, proveedoresView, avisosView, ayudaView;
    @FXML private ResumenController resumenViewController;
    @FXML private UsuarioController usuarioViewController;
    @FXML private UsuariosController usuariosViewController;
    @FXML private VentasController ventasViewController;
    @FXML private StockController stockViewController;
    @FXML private TesoreriaController globalViewController, pagosViewController, cobrosViewController;
    @FXML private PrevisionController previsionViewController;
    @FXML private ExternosController todosViewController, clientesViewController, proveedoresViewController;
    @FXML private AvisosController avisosViewController;

    private Empresa empresa;
    private Usuario usuario;        // el de la sesión: su rol decide qué se ve
    private Styleable menuActivo;   // la opción de la barra de la vista que se está viendo (resaltada)
    private File ultimoFichero;     // para que el FileChooser se abra en la misma carpeta la próxima vez

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Los menús de la barra los dibuja el "skin" de la MenuBar, que JavaFX crea al mostrar la ventana.
        // La clase CSS "activo" que pongamos ANTES de eso no llega a verse, así que cuando el skin
        // aparece (listener sobre una property, sesión 4) volvemos a marcar el menú activo.
        menuBar.skinProperty().addListener((obs, antes, ahora) -> marcarMenu(menuActivo));
        usuarioBar.skinProperty().addListener((obs, antes, ahora) -> marcarMenu(menuActivo));
        // si la banda de confirmación no se ve, que tampoco ocupe sitio (managed enlazado a visible, sesión 4)
        confirmacionBox.managedProperty().bind(confirmacionBox.visibleProperty());
    }

    /** Lo llama JavaFXMLApplication justo después de cargar MainView.fxml. */
    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
        this.usuario = empresa.getUsuarioActual();
        usuarioMenu.setText(usuario.getNombreCompleto());
        rolItem.setText("Rol: " + usuario.getRol());   // deshabilitado: solo informa
        aplicarPermisos();

        // realimentación: Utils.avisar() escribe en la banda verde y en la barra de estado; "Cambios sin guardar"
        // solo se ve mientras la empresa tenga cambios pendientes (binding con una BooleanProperty, sesión 4)
        Utils.setBarraEstado(mensajeLabel, detalleLabel);
        Utils.setBanda(confirmacionBox, confirmacionLabel, confirmacionDetalleLabel);
        sinGuardarLabel.visibleProperty().bind(empresa.sinGuardarProperty());

        // cada vista que necesita los datos recibe la empresa; las repetidas, además, su modo.
        // Resumen y Avisos reciben también este controlador (setMain, como en ContenedorIPO) porque
        // sus botones y tarjetas llevan a otras pantallas.
        resumenViewController.setEmpresa(empresa, this);
        usuarioViewController.setEmpresa(empresa, this);
        usuariosViewController.setEmpresa(empresa, this);
        ventasViewController.setEmpresa(empresa);
        stockViewController.setEmpresa(empresa);
        globalViewController.configurar(empresa, TesoreriaController.GLOBAL);
        pagosViewController.configurar(empresa, TesoreriaController.PAGOS);
        cobrosViewController.configurar(empresa, TesoreriaController.COBROS);
        previsionViewController.setEmpresa(empresa);
        todosViewController.configurar(empresa, ExternosController.TODOS);
        clientesViewController.configurar(empresa, Externo.CLIENTE);
        proveedoresViewController.configurar(empresa, Externo.PROVEEDOR);
        avisosViewController.setEmpresa(empresa, this);

        // el menú Avisos dice cuántos avisos hay activos, y se actualiza solo
        empresa.getProductos().addListener((Observable obs) -> actualizarMenuAvisos());
        empresa.getOperaciones().addListener((Observable obs) -> actualizarMenuAvisos());
        actualizarMenuAvisos();

        mostrarResumen();                               // vista inicial: Inicio -> Resumen
        Utils.avisar("Sesión iniciada", usuario.getNombreCompleto() + " · " + usuario.getRol());
    }

    /**
     * Permisos según el rol: lo que no le corresponde al usuario NO se ve (setVisible(false)).
     *   Administrador: todo. Ventas: ventas, clientes y cobros. Almacén: stock, proveedores y pagos.
     *   Tesorería global, Previsión y Externos -> Todos son solo del administrador.
     */
    private void aplicarPermisos() {
        boolean admin = usuario.esAdmin();
        boolean ventas = usuario.puedeVentas();
        boolean almacen = usuario.puedeAlmacen();
        ventasMenu.setVisible(ventas);
        // Stock: Ventas también lo ve (para saber cuánto puede vender), pero solo para consultar;
        // cambiar umbrales y registrar pedidos sigue siendo cosa de Almacén
        stockMenu.setVisible(ventas || almacen);
        umbralesItem.setVisible(almacen);
        pedidoItem.setVisible(almacen);
        stockViewController.setSoloConsulta(!almacen);
        globalItem.setVisible(admin);
        cobrosItem.setVisible(ventas);
        pagosItem.setVisible(almacen);
        previsionSep.setVisible(admin);
        previsionItem.setVisible(admin);
        todosItem.setVisible(admin);
        clientesItem.setVisible(ventas);
        proveedoresItem.setVisible(almacen);
        gestionItem.setVisible(admin);                 // Gestión de usuarios: solo administradores
    }

    private void actualizarMenuAvisos() {
        int n = empresa.contarAvisosActivos();
        avisosButton.setText(n == 0 ? "A_visos" : "A_visos (" + n + ")");
    }

    /** Pone la vista en el centro y resalta la opción de la barra a la que pertenece (clase CSS "activo", sesión 9). */
    private void mostrar(Node vista, Styleable opcion) {
        Utils.ocultarConfirmacion();                    // era de lo que se hizo en la otra pantalla
        rootPane.setCenter(vista);
        marcarMenu(opcion);
    }

    /**
     * Resalta una opción de la barra. Puede ser un Menu o un Button: los dos son Styleable
     * (tienen getStyleClass()), que es lo único que hace falta para cambiarles la clase CSS.
     */
    private void marcarMenu(Styleable opcion) {
        menuActivo = opcion;
        for (Menu m : menuBar.getMenus()) {
            m.getStyleClass().remove("activo");
        }
        usuarioMenu.getStyleClass().remove("activo");
        avisosButton.getStyleClass().remove("activo");
        ayudaButton.getStyleClass().remove("activo");
        if (opcion != null) {
            opcion.getStyleClass().add("activo");
        }
    }

    /** La X de la banda de confirmación. */
    @FXML
    private void handleOcultarConfirmacion(ActionEvent event) {
        Utils.ocultarConfirmacion();
    }

    // ---------- Navegación que usan otras vistas (Resumen y Avisos) ----------
    public void mostrarResumen() {
        resumenViewController.actualizar();             // las cifras del mes dependen del día de hoy
        mostrar(resumenView, inicioMenu);
    }

    public void mostrarVentas() {
        mostrar(ventasView, ventasMenu);
    }

    public void mostrarStock() {
        mostrar(stockView, stockMenu);
    }

    public void mostrarCobros() {
        mostrar(cobrosView, tesoreriaMenu);
    }

    public void mostrarPagos() {
        mostrar(pagosView, tesoreriaMenu);
    }

    public void mostrarGlobal() {
        mostrar(globalView, tesoreriaMenu);
    }

    public void mostrarPrevision() {
        previsionViewController.actualizar();           // los días que faltan dependen de hoy
        mostrar(previsionView, tesoreriaMenu);
    }

    public void mostrarAvisos() {
        avisosViewController.actualizar();              // los vencimientos dependen del día de hoy
        mostrar(avisosView, avisosButton);
    }

    /** La tesorería que le toca a cada rol: global (admin), cobros (ventas) o pagos (almacén). */
    public void mostrarTesoreria() {
        if (usuario.esAdmin()) {
            mostrarGlobal();
        } else if (usuario.puedeVentas()) {
            mostrarCobros();
        } else {
            mostrarPagos();
        }
    }

    public void registrarVenta() throws IOException {
        mostrar(ventasView, ventasMenu);                // la venta nueva se verá en la tabla de detrás
        ventasViewController.abrirRegistrarVenta();
    }

    public void registrarPedido() throws IOException {
        mostrar(stockView, stockMenu);
        stockViewController.abrirRegistrarPedido();
    }

    public void registrarCliente() throws IOException {
        mostrar(clientesView, externosMenu);
        clientesViewController.abrirRegistro(Externo.CLIENTE);
    }

    public void registrarProveedor() throws IOException {
        mostrar(proveedoresView, externosMenu);
        proveedoresViewController.abrirRegistro(Externo.PROVEEDOR);
    }

    // ---------- Inicio ----------
    @FXML
    private void handleResumen(ActionEvent event) {
        mostrarResumen();
    }

    @FXML
    private void handleUsuario(ActionEvent event) {
        usuarioViewController.refrescar();            // por si se cambió desde Gestión de usuarios
        mostrar(usuarioView, usuarioMenu);
    }

    /** Usuario -> Gestión de usuarios (solo administradores: el menú lo oculta a los demás). */
    @FXML
    private void handleGestionUsuarios(ActionEvent event) {
        mostrar(usuariosView, usuarioMenu);
    }

    /** El usuario de la sesión ha cambiado su nombre: se pone en el menú y en el título de la ventana. */
    public void actualizarNombreUsuario() {
        usuarioMenu.setText(usuario.getNombreCompleto());
        ((Stage) rootPane.getScene().getWindow()).setTitle("Gestión G2 — " + usuario.getNombreCompleto());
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
            Utils.avisar("Datos guardados", fichero.getName());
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
            // (la ventana nueva tiene su propia barra de estado: el mensaje se escribe después)
            JavaFXMLApplication.mostrarPrincipal();
            Utils.avisar("Datos abiertos", fichero.getName());
        } else {
            Utils.mostrarAviso("Su usuario no está en " + fichero.getName(),
                    "Se han cargado los datos, pero su usuario no aparece en ellos.\n"
                    + "Inicie sesión con un usuario de ese fichero.");
            Utils.setBarraEstado(null, null);
            Utils.setBanda(null, null, null);
            JavaFXMLApplication.mostrarLogin(null);     // el aviso ya ha explicado qué ha pasado
        }
    }

    /** FileChooser que solo enseña ficheros .csv y empieza en la carpeta del último fichero usado. */
    private FileChooser crearSelector(String titulo) {
        Utils.ocultarConfirmacion();                    // empieza otra acción (como en Utils.crearModal)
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
            Utils.setBarraEstado(null, null);           // ya no hay ventana principal
            Utils.setBanda(null, null, null);
            JavaFXMLApplication.mostrarLogin("Sesión cerrada correctamente.");
        }
    }

    // ---------- Ventas ----------
    @FXML
    private void handleVentas(ActionEvent event) {
        mostrarVentas();
    }

    @FXML
    private void handleRegistrarVenta(ActionEvent event) throws IOException {
        registrarVenta();
    }

    // ---------- Stock ----------
    @FXML
    private void handleStock(ActionEvent event) {
        mostrarStock();
    }

    @FXML
    private void handleUmbrales(ActionEvent event) throws IOException {
        mostrar(stockView, stockMenu);
        stockViewController.abrirUmbrales();
    }

    @FXML
    private void handleRegistrarPedido(ActionEvent event) throws IOException {
        registrarPedido();
    }

    // ---------- Tesorería ----------
    @FXML
    private void handleGlobal(ActionEvent event) {
        mostrarGlobal();
    }

    @FXML
    private void handlePagos(ActionEvent event) {
        mostrarPagos();
    }

    @FXML
    private void handleCobros(ActionEvent event) {
        mostrarCobros();
    }

    @FXML
    private void handlePrevision(ActionEvent event) {
        mostrarPrevision();
    }

    // ---------- Externos ----------
    @FXML
    private void handleTodos(ActionEvent event) {
        mostrar(todosView, externosMenu);
    }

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
        mostrarAvisos();
    }

    // ---------- Ayuda ----------
    @FXML
    private void handleAyuda(ActionEvent event) {
        mostrar(ayudaView, ayudaButton);
    }
}
