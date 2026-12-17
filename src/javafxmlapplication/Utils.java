package javafxmlapplication;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.function.Predicate;
import javafx.beans.binding.BooleanExpression;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;

/** Código que se repite en varios controladores: validación de formularios, diálogos y ventanas modales. */
public final class Utils {

    private Utils() { }

    // ===================== Validación de formularios (sesión 5) =====================

    // Pseudoclase propia (sesión 9): en estilo.css, ".text-field:error" pinta el borde en rojo
    private static final PseudoClass ERROR = PseudoClass.getPseudoClass("error");

    /**
     * Crea una BooleanProperty que vale true mientras el texto del campo cumple la regla.
     * Es lo mismo que el BooleanBinding de la sesión 5, pero para reglas que no se pueden escribir
     * con length(), isEmpty()... (por ejemplo, la letra del DNI): un listener sobre el texto (sesión 4).
     * La regla es una función lambda: recibe el texto y devuelve true si es válido.
     */
    public static BooleanProperty validoSi(TextField campo, Predicate<String> regla) {
        BooleanProperty valido = new SimpleBooleanProperty(regla.test(campo.getText()));
        campo.textProperty().addListener((obs, antes, ahora) -> valido.set(regla.test(ahora)));
        return valido;
    }

    /**
     * Patrón de la sesión 5: la validez se calcula siempre (binding / property);
     * el foco solo decide CUÁNDO se enseña el error: al salir del campo.
     * En cuanto el valor vuelve a ser válido, el error desaparece sin esperar a perder el foco.
     * (BooleanExpression es la clase madre de BooleanBinding y de BooleanProperty: vale cualquiera de las dos)
     */
    public static void validarAlPerderFoco(TextField campo, Label errorLabel, BooleanExpression valido) {
        marcarError(campo, errorLabel, false);
        campo.focusedProperty().addListener((obs, eraFoco, tieneFoco) -> {
            if (!tieneFoco) {                              // acaba de perder el foco
                marcarError(campo, errorLabel, !valido.get());
            }
        });
        valido.addListener((obs, eraValido, esValido) -> {
            if (esValido) {
                marcarError(campo, errorLabel, false);
            }
        });
    }

    /** Muestra u oculta el mensaje de error y el borde rojo del campo. */
    public static void marcarError(TextField campo, Label errorLabel, boolean hayError) {
        errorLabel.setVisible(hayError);
        campo.pseudoClassStateChanged(ERROR, hayError);
    }

    // ===================== Diálogos estándar (sesión 8) =====================

    /** Pregunta Aceptar / Cancelar. Devuelve true solo si el usuario pulsa Aceptar (la X devuelve un Optional vacío). */
    public static boolean confirmar(String titulo, String mensaje) {
        Alert alerta = new Alert(AlertType.CONFIRMATION, mensaje);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        Optional<ButtonType> resultado = alerta.showAndWait();
        return resultado.isPresent() && resultado.get() == ButtonType.OK;
    }

    public static void mostrarInfo(String titulo, String mensaje) {
        Alert alerta = new Alert(AlertType.INFORMATION, mensaje);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }

    public static void mostrarError(String cabecera, String detalle) {
        Alert alerta = new Alert(AlertType.ERROR);
        alerta.setTitle("Error");
        alerta.setHeaderText(cabecera);
        alerta.setContentText(detalle);
        alerta.showAndWait();
    }

    // ===================== Ventanas modales (sesiones 6 y 7) =====================

    /**
     * Crea (sin mostrarla) una ventana modal con el root ya cargado de un FXML.
     * 'propietario' es cualquier nodo de la ventana que la abre: la modal se centra sobre ella.
     * Quien la llama hace después showAndWait() y pregunta al controlador qué ha pasado.
     */
    public static Stage crearModal(Parent root, String titulo, Node propietario) {
        Stage stage = new Stage();
        stage.setTitle(titulo);
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.initOwner(propietario.getScene().getWindow());
        stage.setScene(new Scene(root));
        stage.setResizable(false);
        return stage;
    }

    /** Cierra la ventana en la que está el nodo (para los botones Cancelar / Registrar de las modales). */
    public static void cerrarVentana(Node nodo) {
        ((Stage) nodo.getScene().getWindow()).close();
    }

    // ===================== Fechas en tablas y filtros =====================

    public static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /**
     * Celda de tabla que muestra una fecha como dd/MM/aaaa. Es el mismo esquema que ImagenTabCell de la
     * sesión 7 (setCellFactory + updateItem). La columna guarda el LocalDate, así que ordena bien por fecha.
     * <T> es el tipo de las filas de la tabla (Operacion...).
     */
    public static class CeldaFecha<T> extends TableCell<T, LocalDate> {
        @Override
        protected void updateItem(LocalDate fecha, boolean empty) {
            super.updateItem(fecha, empty);
            if (fecha == null || empty) {
                setText(null);
            } else {
                setText(fecha.format(FORMATO_FECHA));
            }
        }
    }

    /** ¿Está la fecha entre desde y hasta (ambas incluidas)? Si desde o hasta son null, no limitan. */
    public static boolean entreFechas(LocalDate fecha, LocalDate desde, LocalDate hasta) {
        return (desde == null || !fecha.isBefore(desde))
            && (hasta == null || !fecha.isAfter(hasta));
    }
}
