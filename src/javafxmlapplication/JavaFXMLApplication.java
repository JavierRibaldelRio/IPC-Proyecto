package javafxmlapplication;

import java.io.IOException;
import java.util.Locale;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import modelo.Empresa;

/**
 * Clase principal. La aplicación tiene UNA sola ventana (Stage) y UNA sola escena: lo que cambia es
 * el nodo raíz de la escena (Anexo I de la práctica 3: "ventana única, varias escenas").
 *   - Al arrancar y al cerrar sesión: la raíz es LoginView.fxml
 *   - Tras iniciar sesión: la raíz es MainView.fxml (menú + vista central)
 */
public class JavaFXMLApplication extends Application {

    private static Stage ventana;
    private static Scene escena;

    // Los datos de toda la aplicación. Se crean una vez y se pasan a cada controlador (sesión 6).
    private static final Empresa empresa = Empresa.conDatosDePrueba();

    @Override
    public void start(Stage stage) throws Exception {
        // Idioma español: los DatePicker escriben dd/mm/aaaa y los diálogos dicen "Aceptar" / "Cancelar"
        Locale.setDefault(new Locale("es", "ES"));

        ventana = stage;
        escena = new Scene(new Pane(), 1120, 720);    // la raíz de verdad la pone mostrarLogin()
        stage.setScene(escena);
        stage.setMinWidth(1040);                       // por debajo de esto el menú y las tablas no caben
        stage.setMinHeight(660);
        stage.getIcons().add(Utils.ICONO_APP);         // icono de la ventana (sesión 9)

        // Antes de cerrar la ventana (la X o Inicio -> Salir): si hay cambios sin guardar, preguntamos (sesión 8)
        stage.setOnCloseRequest(event -> {
            if (empresa.isSinGuardar() && !Utils.confirmar("Salir",
                    "Hay cambios que no se han guardado. ¿Salir de todas formas?")) {
                event.consume();                       // consumir el evento = cancelar el cierre
            }
        });

        mostrarLogin(null);
        stage.show();
    }

    /**
     * Pone la pantalla de inicio de sesión en la ventana.
     * confirmacion = lo que se acaba de hacer ("Sesión cerrada..."), o null si no hay nada que confirmar.
     */
    public static void mostrarLogin(String confirmacion) throws IOException {
        FXMLLoader loader = new FXMLLoader(JavaFXMLApplication.class.getResource("LoginView.fxml"));
        Parent root = loader.load();
        LoginController controlador = loader.getController();
        controlador.setEmpresa(empresa);
        if (confirmacion != null) {
            controlador.confirmar(confirmacion);
        }
        escena.setRoot(root);
        ventana.setTitle("Gestión G2 — Iniciar sesión");
    }

    /** Pone la ventana principal (menú + vistas). Se carga de nuevo en cada inicio de sesión. */
    public static void mostrarPrincipal() throws IOException {
        FXMLLoader loader = new FXMLLoader(JavaFXMLApplication.class.getResource("MainView.fxml"));
        Parent root = loader.load();
        MainController controlador = loader.getController();
        controlador.setEmpresa(empresa);
        escena.setRoot(root);
        ventana.setTitle("Gestión G2 — " + empresa.getUsuarioActual().getNombreCompleto());
    }

    public static void main(String[] args) {
        launch(args);
    }
}
