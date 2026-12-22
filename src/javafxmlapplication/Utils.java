package javafxmlapplication;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import javafx.beans.binding.BooleanExpression;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.css.PseudoClass;
import javafx.event.EventHandler;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Control;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.time.LocalTime;
import modelo.Operacion;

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
    public static void validarAlPerderFoco(Control campo, Label errorLabel, BooleanExpression valido) {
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

    /**
     * Muestra u oculta el mensaje de error y el borde rojo del campo.
     * Control es la clase madre de TextField, ComboBox y DatePicker: sirve para los tres.
     */
    public static void marcarError(Control campo, Label errorLabel, boolean hayError) {
        errorLabel.setVisible(hayError);
        campo.pseudoClassStateChanged(ERROR, hayError);
    }

    // ===================== Diálogos estándar (sesión 8) =====================

    // Los diálogos solo se usan para PREGUNTAR (confirmar) y para los ERRORES.
    // Lo que ha ido bien se confirma en la banda verde y en la barra de estado (avisar), sin interrumpir.

    /** Pregunta Aceptar / Cancelar. Devuelve true solo si el usuario pulsa Aceptar (la X devuelve un Optional vacío). */
    public static boolean confirmar(String titulo, String mensaje) {
        Alert alerta = new Alert(AlertType.CONFIRMATION, mensaje);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        darEstilo(alerta);
        Optional<ButtonType> resultado = alerta.showAndWait();
        return resultado.isPresent() && resultado.get() == ButtonType.OK;
    }

    public static void mostrarError(String cabecera, String detalle) {
        Alert alerta = new Alert(AlertType.ERROR);
        alerta.setTitle("Error");
        alerta.setHeaderText(cabecera);
        alerta.setContentText(detalle);
        darEstilo(alerta);
        alerta.showAndWait();
    }

    /** Para avisos importantes que el usuario debe leer sí o sí (no son errores ni preguntas). */
    public static void mostrarAviso(String cabecera, String detalle) {
        Alert alerta = new Alert(AlertType.WARNING);
        alerta.setTitle("Aviso");
        alerta.setHeaderText(cabecera);
        alerta.setContentText(detalle);
        darEstilo(alerta);
        alerta.showAndWait();
    }

    /**
     * El Alert es una ventana más: le añadimos nuestra hoja de estilos (sesión 9) para que combine
     * con el resto de la aplicación, y el icono de la aplicación (sesión 9: stage.getIcons()).
     */
    private static void darEstilo(Alert alerta) {
        ocultarConfirmacion();                 // la confirmación de la acción anterior ya no viene a cuento
        alerta.getDialogPane().getStylesheets().add(Utils.class.getResource("estilo.css").toExternalForm());
        Stage ventana = (Stage) alerta.getDialogPane().getScene().getWindow();
        ventana.getIcons().add(ICONO_APP);
    }

    // ===================== Realimentación: confirmar lo que ha ido bien, sin interrumpir =====================

    // Principio de realimentación: después de cada acción, la aplicación dice qué ha pasado. En dos sitios:
    //   - la banda verde, debajo del menú: se ve bien y dura hasta que se cambia de pantalla, se empieza
    //     otra acción o se pulsa su X (si no, parecería que confirma algo que no se ha hecho);
    //   - la barra de estado, abajo: se queda siempre con el último resultado y su hora.

    // la ponen en MainController; null mientras no hay sesión
    private static Label barraEstado;      // el resultado, en negrita y con un icono de "hecho"
    private static Label barraDetalle;     // los datos del resultado, en gris
    private static HBox banda;             // la banda verde y sus dos etiquetas
    private static Label bandaResultado;
    private static Label bandaDetalle;

    /** MainController le da a Utils las dos etiquetas de la barra de estado de la ventana principal. */
    public static void setBarraEstado(Label resultado, Label detalle) {
        barraEstado = resultado;
        barraDetalle = detalle;
    }

    /** Lo mismo con la banda verde de confirmación. */
    public static void setBanda(HBox caja, Label resultado, Label detalle) {
        banda = caja;
        bandaResultado = resultado;
        bandaDetalle = detalle;
    }

    /** Quita la banda verde. La barra de estado no se toca: sigue diciendo cuál fue el último resultado. */
    public static void ocultarConfirmacion() {
        if (banda != null) {
            banda.setVisible(false);
        }
    }

    /**
     * Confirma que algo ha ido bien (banda verde + barra de estado), sin abrir ninguna ventana:
     * "✔ Venta registrada   3 × Grapadoras · Cliente 2 · 450 € a cobrar antes del 16/01/2027   · 10:42".
     * resultado = qué ha pasado (corto); detalle = los datos que interesan.
     */
    public static void avisar(String resultado, String detalle) {
        if (barraEstado != null) {
            String hora = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            barraEstado.setText(resultado);
            barraEstado.setGraphic(icono("check-verde", 16));
            barraDetalle.setText(detalle + "   ·  " + hora);
        }
        if (banda != null) {
            bandaResultado.setText(resultado);
            bandaDetalle.setText(detalle);
            banda.setVisible(true);
        }
    }

    // ===================== Ventanas modales (sesiones 6 y 7) =====================

    /**
     * Crea (sin mostrarla) una ventana modal con el root ya cargado de un FXML.
     * 'propietario' es cualquier nodo de la ventana que la abre: la modal se centra sobre ella.
     * Quien la llama hace después showAndWait() y pregunta al controlador qué ha pasado.
     */
    public static Stage crearModal(Parent root, String titulo, Node propietario) {
        ocultarConfirmacion();                 // empieza otra acción: si se cancela, no debe quedar un "hecho"
        Stage stage = new Stage();
        stage.setTitle(titulo);
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.initOwner(propietario.getScene().getWindow());
        stage.setScene(new Scene(root));
        stage.setResizable(false);
        stage.getIcons().add(ICONO_APP);
        return stage;
    }

    // ===================== Iconos (imágenes PNG del paquete, práctica 3 y sesión 6) =====================

    /** Icono de la aplicación: ventana principal, modales y diálogos. */
    public static final Image ICONO_APP = new Image(Utils.class.getResourceAsStream("iconos/app.png"));

    /**
     * ImageView con un icono de la carpeta iconos/ (por ejemplo icono("alerta-rojo", 20)).
     * Los PNG miden 64 px: se reducen al tamaño pedido con suavizado (smooth = true).
     */
    public static ImageView icono(String nombre, double tamano) {
        Image imagen = new Image(Utils.class.getResourceAsStream("iconos/" + nombre + ".png"),
                                 tamano, tamano, true, true);
        return new ImageView(imagen);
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

    /** Importe en euros con separador de miles: 1234 -> "1.234 €" (Locale es-ES, puesto en start()). */
    public static String euros(int importe) {
        return String.format("%,d €", importe);
    }

    /** Celda que muestra un importe como "1.234 €". La columna guarda el Integer, así que ordena bien. */
    public static class CeldaEuros<T> extends TableCell<T, Integer> {
        @Override
        protected void updateItem(Integer importe, boolean empty) {
            super.updateItem(importe, empty);
            if (importe == null || empty) {
                setText(null);
            } else {
                setText(euros(importe));
            }
        }
    }

    /**
     * Celda del estado de una operación (Pendiente / Cobrada / Pagada) dibujada como una "etiqueta"
     * de color: en vez de setText() se pone un Label con setGraphic() (como la imagen de ImagenTabCell, sesión 7).
     */
    public static class CeldaEstado<T> extends TableCell<T, String> {
        @Override
        protected void updateItem(String estado, boolean empty) {
            super.updateItem(estado, empty);
            setText(null);
            if (estado == null || empty) {
                setGraphic(null);
            } else {
                Label etiqueta = new Label(estado);
                etiqueta.getStyleClass().addAll("etiqueta",
                        estado.equals(Operacion.PENDIENTE) ? "pendiente" : "realizada");
                setGraphic(etiqueta);
            }
        }
    }

    // ===================== Filas de color de las operaciones (Tesorería, detalles) =====================

    // pseudoclases propias (sesión 9): en estilo.css, ".table-row-cell:vencida" etc.
    private static final PseudoClass FINALIZADA = PseudoClass.getPseudoClass("finalizada");
    private static final PseudoClass VENCE_PRONTO = PseudoClass.getPseudoClass("vence-pronto");
    private static final PseudoClass VENCIDA = PseudoClass.getPseudoClass("vencida");

    /**
     * Fila de una tabla de operaciones con los colores del prototipo: gris = finalizada,
     * borde rojo = vence en 10 días o menos, fondo rojo = vencida.
     * Es el mismo patrón que las celdas de la sesión 7 (ImagenTabCell): se redefine updateItem(), que JavaFX
     * llama cada vez que la fila pasa a mostrar otra operación o cuando la operación cambia.
     * Aquí, en vez de poner un texto, se activan las pseudoclases de color.
     */
    public static class FilaOperacion extends TableRow<Operacion> {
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

    // ===================== Tarjetas de cifras (Resumen, Tesorería, Previsión) =====================

    // tono de una cifra: cambia el color del icono y del valor, nunca el borde de la tarjeta
    public static final String NEUTRA = "neutra";       // teal: un dato sin más
    public static final String BIEN = "bien";           // verde: algo positivo (saldo > 0, todo cobrado…)
    public static final String ATENCION = "atencion";   // ámbar: conviene mirarlo (vence pronto…)
    public static final String MAL = "mal";             // rojo: un problema (vencidos, negativo…)
    public static final String DESTACADA = "destacada"; // fondo teal: la cifra principal de la pantalla

    /**
     * Crea por código una tarjeta de cifra (VBox con Label y clases CSS, sesión 9):
     *   [icono redondo] TÍTULO
     *   valor grande
     *   nota pequeña
     * El tono (una de las constantes de arriba) pinta el círculo del icono y el valor.
     * El icono es el nombre de un PNG blanco de iconos/ (sin "-blanco.png").
     */
    public static VBox cifra(String icono, String titulo, String valor, String nota, String tono) {
        StackPane circulo = new StackPane(icono(icono + "-blanco", 16));
        circulo.getStyleClass().add("cifra-icono");
        Label tituloLabel = new Label(titulo);
        tituloLabel.getStyleClass().add("cifra-titulo");
        HBox cabecera = new HBox(10, circulo, tituloLabel);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        Label valorLabel = new Label(valor);
        valorLabel.getStyleClass().add("cifra-valor");
        Label notaLabel = new Label(nota);
        notaLabel.getStyleClass().add("cifra-nota");

        VBox tarjeta = new VBox(6, cabecera, valorLabel, notaLabel);
        tarjeta.getStyleClass().addAll("cifra", tono);
        tarjeta.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(tarjeta, Priority.ALWAYS);       // en un HBox, las tarjetas se reparten el ancho
        return tarjeta;
    }

    /** Hace que la tarjeta lleve a otra pantalla al hacer clic en ella (onMouseClicked, sesión 3). */
    public static VBox clicable(VBox tarjeta, String ayuda, EventHandler<MouseEvent> accion) {
        tarjeta.getStyleClass().add("clicable");
        tarjeta.setOnMouseClicked(accion);
        Tooltip.install(tarjeta, new Tooltip(ayuda));
        Label flecha = new Label("›");
        flecha.getStyleClass().add("cifra-flecha");
        Region hueco = new Region();
        HBox.setHgrow(hueco, Priority.ALWAYS);
        ((HBox) tarjeta.getChildren().get(0)).getChildren().addAll(hueco, flecha);
        return tarjeta;
    }

    // ===================== Anchura de las columnas =====================

    /**
     * Reparte el ancho de la tabla entre sus columnas VISIBLES según los pesos de cada una, para que
     * no quede una columna vacía a la derecha. Es un binding (sesión 4): si la ventana cambia de tamaño,
     * las columnas también. Se resta un poco para la barra de desplazamiento vertical.
     * Como el ancho queda enlazado, el usuario ya no puede arrastrar el borde de la columna
     * (un valor enlazado no se puede cambiar a mano): por eso se ponen no redimensionables.
     */
    public static void repartirColumnas(TableView<?> tabla) {
        double total = 0;
        for (TableColumn<?, ?> c : tabla.getColumns()) {
            if (c.isVisible()) {
                total += c.getPrefWidth();          // el prefWidth del FXML hace de "peso"
            }
        }
        for (TableColumn<?, ?> c : tabla.getColumns()) {
            if (c.isVisible()) {
                double parte = c.getPrefWidth() / total;
                c.prefWidthProperty().bind(tabla.widthProperty().subtract(30).multiply(parte));
                c.setResizable(false);
            }
        }
    }

    /**
     * Limita los días que se pueden elegir en el calendario de un DatePicker: los que quedan fuera de
     * [mínimo, máximo] salen deshabilitados (grises) y no se pueden pulsar. Como los DatePicker de la
     * aplicación no son editables (editable="false"), el calendario es la única forma de poner una fecha.
     * Es el mismo patrón que las celdas de la sesión 7: el calendario está hecho de celdas (DateCell),
     * y en updateItem() se decide si cada día se puede elegir.
     * Los límites se pasan como lambdas (Supplier, "algo que devuelve un valor") para que se lean en el
     * momento de abrir el calendario: así "hasta" puede depender de lo que valga ahora "desde".
     * Si una lambda devuelve null, ese lado no tiene límite.
     */
    public static void limitarFechas(DatePicker picker, Supplier<LocalDate> minimo, Supplier<LocalDate> maximo) {
        picker.setDayCellFactory(p -> new DateCell() {
            @Override
            public void updateItem(LocalDate dia, boolean empty) {
                super.updateItem(dia, empty);
                LocalDate min = minimo.get();
                LocalDate max = maximo.get();
                boolean fuera = dia != null && ((min != null && dia.isBefore(min)) || (max != null && dia.isAfter(max)));
                setDisable(empty || fuera);
            }
        });
    }

    /**
     * Filtro Desde / Hasta (Ventas y Stock): ninguna de las dos fechas puede ser futura, y no se puede
     * elegir un periodo "al revés": "Desde" no puede pasar de "Hasta" ni "Hasta" quedar antes de "Desde".
     */
    public static void filtroDesdeHasta(DatePicker desde, DatePicker hasta) {
        limitarFechas(desde, () -> null,
                () -> hasta.getValue() != null ? hasta.getValue() : LocalDate.now());
        limitarFechas(hasta, () -> desde.getValue(), () -> LocalDate.now());
    }

    /** ¿Está la fecha entre desde y hasta (ambas incluidas)? Si desde o hasta son null, no limitan. */
    public static boolean entreFechas(LocalDate fecha, LocalDate desde, LocalDate hasta) {
        return (desde == null || !fecha.isBefore(desde))
            && (hasta == null || !fecha.isAfter(hasta));
    }
}
