package javafxmlapplication;

import java.util.List;
import javafx.beans.Observable;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import modelo.Empresa;
import modelo.Producto;

/**
 * B22 - Avisos (T25, T26). Cada indicador se activa si se cumple su condición:
 *   - algún producto con stock menor o igual que su umbral;
 *   - cobros/pagos pendientes que vencen en 10 días o menos;
 *   - cobros/pagos pendientes ya vencidos;
 *   - saldo disponible negativo.
 * Los que no se cumplen se deshabilitan (setDisable): JavaFX los dibuja atenuados.
 * Se recalculan solos con un listener sobre las listas de la empresa (sesión 4 y extractor de la sesión 8).
 */
public class AvisosController {

    @FXML private VBox umbralBox, vencenBox, vencidosBox, balanceBox;
    @FXML private Label umbralLabel, cobrosVencenLabel, pagosVencenLabel,
                        cobrosVencidosLabel, pagosVencidosLabel, balanceLabel, balanceNota;

    private Empresa empresa;

    public void setEmpresa(Empresa empresa) {
        this.empresa = empresa;
        empresa.getProductos().addListener((Observable obs) -> actualizar());     // stock o umbral
        empresa.getOperaciones().addListener((Observable obs) -> actualizar());   // ventas, pedidos, cobros...
        actualizar();
    }

    /** Público: MainController lo llama también al mostrar la vista (los vencimientos dependen del día). */
    public void actualizar() {
        // 1. Umbral >= Stock
        List<Producto> bajos = empresa.productosBajoUmbral();
        if (bajos.isEmpty()) {
            umbralLabel.setText("Todos los productos están por encima de su umbral.");
        } else {
            String texto = "";
            for (Producto p : bajos) {
                texto += p.getNombre() + ": stock " + p.getStock() + ", umbral " + p.getUmbral() + "\n";
            }
            umbralLabel.setText(texto.trim());
        }
        umbralBox.setDisable(bajos.isEmpty());

        // 2. Vencimiento en 10 días
        int cobrosVencen = empresa.contarVencenPronto(true);
        int pagosVencen = empresa.contarVencenPronto(false);
        cobrosVencenLabel.setText(String.valueOf(cobrosVencen));
        pagosVencenLabel.setText(String.valueOf(pagosVencen));
        vencenBox.setDisable(cobrosVencen + pagosVencen == 0);

        // 3. Vencidos
        int cobrosVencidos = empresa.contarVencidas(true);
        int pagosVencidos = empresa.contarVencidas(false);
        cobrosVencidosLabel.setText(String.valueOf(cobrosVencidos));
        pagosVencidosLabel.setText(String.valueOf(pagosVencidos));
        vencidosBox.setDisable(cobrosVencidos + pagosVencidos == 0);

        // 4. Balance de tesorería
        int saldo = empresa.saldoDisponible();
        balanceLabel.setText("Balance Tesorería: " + saldo + " €");
        balanceNota.setText(saldo < 0 ? "El saldo disponible es negativo." : "El saldo disponible no es negativo.");
        balanceBox.setDisable(saldo >= 0);
    }
}
