package javafxmlapplication;

import java.util.List;
import javafx.beans.Observable;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import modelo.Empresa;
import modelo.Producto;
import modelo.Usuario;

/**
 * B22 - Avisos (T31, T32). Cada indicador se activa si se cumple su condición:
 *   - algún producto con stock menor o igual que su umbral;
 *   - cobros/pagos pendientes que vencen en 10 días o menos;
 *   - cobros/pagos pendientes ya vencidos;
 *   - saldo disponible negativo.
 * Los que no se cumplen se deshabilitan (setDisable): salen tenues, como pide el prototipo, con la etiqueta "Sin avisos".
 * Cada indicador lleva (botón enlace) a la pantalla donde se resuelve.
 * Cada rol ve solo lo de su área: Ventas, los cobros; Almacén, el stock y los pagos; el administrador, todo.
 * Se recalculan solos con un listener sobre las listas de la empresa (sesión 4 y extractor de la sesión 8).
 */
public class AvisosController {

    @FXML private HBox umbralBox, balanceBox;                 // las dos cajas del prototipo
    @FXML private VBox vencenBox, vencidosBox;                 // las dos tablas: cabecera + fila de cobros + fila de pagos
    @FXML private HBox cobrosVencenDato, pagosVencenDato, cobrosVencidosDato, pagosVencidosDato;   // las filas
    @FXML private Label umbralLabel, vencenLabel, vencidosLabel, cobrosVencenLabel, pagosVencenLabel,
                        cobrosVencidosLabel, pagosVencidosLabel, balanceLabel, balanceNota,
                        umbralEstado, vencenEstado, vencidosEstado, balanceEstado, resumenLabel;

    private Empresa empresa;
    private MainController main;           // para ir a otras pantallas (setMain, como en ContenedorIPO)
    private Usuario usuario;

    public void setEmpresa(Empresa empresa, MainController main) {
        this.empresa = empresa;
        this.main = main;
        this.usuario = empresa.getUsuarioActual();

        // lo que el rol no ve no ocupa sitio: visible=false y managed=false (sesión 3)
        ocultarSi(umbralBox, !usuario.puedeAlmacen());
        ocultarSi(balanceBox, !usuario.esAdmin());
        ocultarSi(cobrosVencenDato, !usuario.puedeVentas());
        ocultarSi(cobrosVencidosDato, !usuario.puedeVentas());
        ocultarSi(pagosVencenDato, !usuario.puedeAlmacen());
        ocultarSi(pagosVencidosDato, !usuario.puedeAlmacen());

        empresa.getProductos().addListener((Observable obs) -> actualizar());     // stock o umbral
        empresa.getOperaciones().addListener((Observable obs) -> actualizar());   // ventas, pedidos, cobros...
        actualizar();
    }

    private void ocultarSi(Node nodo, boolean ocultar) {
        nodo.setVisible(!ocultar);
        nodo.setManaged(!ocultar);
    }

    /** Público: MainController lo llama también al mostrar la vista (los vencimientos dependen del día). */
    public void actualizar() {
        boolean cobros = usuario.puedeVentas();
        boolean pagos = usuario.puedeAlmacen();
        String operaciones = cobros && pagos ? "cobros o pagos" : cobros ? "cobros" : "pagos";

        // 1. Umbral >= Stock
        List<Producto> bajos = empresa.productosBajoUmbral();
        if (bajos.isEmpty()) {
            umbralLabel.setText("Todos los productos están por encima de su umbral.");
        } else {
            String texto = "";
            for (Producto p : bajos) {
                texto += (texto.isEmpty() ? "" : "  ·  ") + p.getNombre() + ": " + p.getStock()
                        + " uds. (umbral " + p.getUmbral() + ")";
            }
            umbralLabel.setText(texto);
        }
        marcar(umbralBox, umbralEstado, !bajos.isEmpty());

        // 2. Vencimiento en 10 días
        int cobrosVencen = empresa.contarVencenPronto(true);
        int pagosVencen = empresa.contarVencenPronto(false);
        cobrosVencenLabel.setText(String.valueOf(cobrosVencen));
        pagosVencenLabel.setText(String.valueOf(pagosVencen));
        boolean vencen = empresa.contarVencenPronto(cobros, pagos) > 0;
        vencenLabel.setText(vencen ? "Hay " + operaciones + " pendientes que vencen en los próximos 10 días."
                                   : "Ningún " + (cobros && pagos ? "cobro ni pago" : cobros ? "cobro" : "pago")
                                     + " pendiente vence en los próximos 10 días.");
        marcar(vencenBox, vencenEstado, vencen);

        // 3. Vencidos
        int cobrosVencidos = empresa.contarVencidas(true);
        int pagosVencidos = empresa.contarVencidas(false);
        cobrosVencidosLabel.setText(String.valueOf(cobrosVencidos));
        pagosVencidosLabel.setText(String.valueOf(pagosVencidos));
        boolean vencidos = empresa.contarVencidas(cobros, pagos) > 0;
        vencidosLabel.setText(vencidos ? "Hay " + operaciones + " que ya han pasado su fecha de vencimiento."
                                       : "Todo está dentro de plazo.");
        marcar(vencidosBox, vencidosEstado, vencidos);

        // 4. Balance de tesorería
        int saldo = empresa.saldoDisponible();
        balanceLabel.setText(Utils.euros(saldo));
        balanceNota.setText(saldo < 0 ? "El saldo disponible es negativo: se ha pagado más de lo cobrado."
                                      : "El saldo disponible no es negativo.");
        marcar(balanceBox, balanceEstado, saldo < 0);

        int activos = empresa.contarAvisosActivos();
        resumenLabel.setText(activos == 0 ? "No hay ningún aviso activo: todo está en orden."
                : activos + (activos == 1 ? " aviso activo." : " avisos activos.")
                  + " Los que salen atenuados no se cumplen en este momento.");
    }

    /** Activa o deshabilita un indicador y pone su etiqueta: "Activo" o "Sin avisos". */
    private void marcar(Node indicador, Label estado, boolean activo) {     // Node: vale para HBox y VBox
        indicador.setDisable(!activo);
        estado.setText(activo ? "Activo" : "Sin avisos");
        estado.getStyleClass().removeAll("vencida", "pendiente", "realizada");
        if (!activo) {
            estado.getStyleClass().add("realizada");                     // verde
        } else {
            estado.getStyleClass().add(indicador == vencenBox ? "pendiente" : "vencida");   // ámbar o rojo
        }
    }

    // ---------- enlaces a las pantallas donde se resuelve cada aviso ----------
    @FXML
    private void handleVerStock(ActionEvent event) {
        main.mostrarStock();
    }

    @FXML
    private void handleVerTesoreria(ActionEvent event) {
        main.mostrarTesoreria();
    }

    @FXML
    private void handleVerPrevision(ActionEvent event) {
        main.mostrarPrevision();
    }
}
