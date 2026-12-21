package modelo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Guardar y abrir TODOS los datos de la aplicación en un fichero CSV (sesión 8, como HistorialIO).
 * Los controladores solo llaman a guardar() y cargar(); el FileChooser lo pone el MainController.
 *
 * Formato: una línea por objeto, campos separados por ";" y el TIPO de objeto en el primer campo.
 * La primera línea es una cabecera. Las fechas van como AAAA-MM-DD (LocalDate.toString()).
 *   USUARIO;dni;nombre;apellidos;telefono;email;contraseña;rol
 *   EXTERNO;id;rol;nif;nombre;telefono;email
 *   PRODUCTO;id;nombre;stock;umbral
 *   OPERACION;tipo;fecha;idExterno;idProducto;cantidad;importe;vencimiento;estado;fechaCobroPago
 * Las operaciones guardan el id del cliente/proveedor y del producto, por eso se escriben las últimas.
 */
public final class DatosIO {

    private static final String CABECERA = "tipo;datos... (fichero de datos de la aplicación de gestión)";

    private DatosIO() { }

    public static void guardar(Empresa empresa, Path fichero) throws IOException {
        List<String> lineas = new ArrayList<>();
        lineas.add(CABECERA);
        for (Usuario u : empresa.getUsuarios()) {
            lineas.add(String.join(";", "USUARIO", u.getDni(), limpiar(u.getNombre()), limpiar(u.getApellidos()),
                    u.getTelefono(), u.getEmail(), limpiar(u.getContrasena()), u.getRol()));
        }
        for (Externo e : empresa.getExternos()) {
            lineas.add(String.join(";", "EXTERNO", String.valueOf(e.getId()), e.getRol(), e.getNif(),
                    limpiar(e.getNombre()), e.getTelefono(), e.getEmail()));
        }
        for (Producto p : empresa.getProductos()) {
            lineas.add(String.join(";", "PRODUCTO", String.valueOf(p.getId()), limpiar(p.getNombre()),
                    String.valueOf(p.getStock()), String.valueOf(p.getUmbral())));
        }
        for (Operacion o : empresa.getOperaciones()) {
            String fechaRealizacion = o.isRealizada() ? o.getFechaRealizacion().toString() : "";
            lineas.add(String.join(";", "OPERACION", o.getTipo(), o.getFecha().toString(),
                    String.valueOf(o.getExterno().getId()), String.valueOf(o.getProducto().getId()),
                    String.valueOf(o.getCantidad()), String.valueOf(o.getImporte()),
                    o.getVencimiento().toString(), o.getEstado(), fechaRealizacion));
        }
        Files.write(fichero, lineas, StandardCharsets.UTF_8);
    }

    // el separador y los saltos de línea romperían el formato: los cambiamos por un espacio
    private static String limpiar(String texto) {
        return texto.replaceAll("[;\r\n]", " ");
    }

    /**
     * Lee un fichero y devuelve una Empresa NUEVA con sus datos (la actual no se toca).
     * Si una línea no se entiende, lanza IOException diciendo cuál: así, si el fichero está mal,
     * los datos de la aplicación no cambian.
     */
    public static Empresa cargar(Path fichero) throws IOException {
        List<String> lineas = Files.readAllLines(fichero, StandardCharsets.UTF_8);
        Empresa empresa = new Empresa();
        // para enlazar cada operación con su externo y su producto a partir del id
        Map<Integer, Externo> externosPorId = new HashMap<>();
        Map<Integer, Producto> productosPorId = new HashMap<>();

        for (int i = 1; i < lineas.size(); i++) {                // la línea 0 es la cabecera
            String linea = lineas.get(i);
            if (linea.isBlank()) {
                continue;
            }
            String[] c = linea.split(";", -1);
            try {
                switch (c[0]) {
                    case "USUARIO":
                        // los ficheros antiguos tenían el rol único "Trabajador": pasa a Administrador
                        String rol = c[7].equals("Trabajador") ? Empresa.ROL_ADMIN : c[7];
                        if (!java.util.Arrays.asList(Empresa.ROLES).contains(rol)) {
                            throw new IllegalArgumentException("rol incorrecto");
                        }
                        empresa.getUsuarios().add(new Usuario(c[1], c[2], c[3], c[4], c[5], c[6], rol));
                        break;
                    case "EXTERNO":
                        if (!(c[2].equals(Externo.CLIENTE) || c[2].equals(Externo.PROVEEDOR))) {
                            throw new IllegalArgumentException("rol incorrecto");
                        }
                        Externo externo = new Externo(Integer.parseInt(c[1]), c[2], c[3], c[4], c[5], c[6]);
                        empresa.getExternos().add(externo);
                        externosPorId.put(externo.getId(), externo);
                        break;
                    case "PRODUCTO":
                        Producto producto = new Producto(Integer.parseInt(c[1]), c[2],
                                Integer.parseInt(c[3]), Integer.parseInt(c[4]));
                        empresa.getProductos().add(producto);
                        productosPorId.put(producto.getId(), producto);
                        break;
                    case "OPERACION":
                        Externo ext = externosPorId.get(Integer.parseInt(c[3]));
                        Producto prod = productosPorId.get(Integer.parseInt(c[4]));
                        if (ext == null || prod == null
                                || !(c[1].equals(Operacion.VENTA) || c[1].equals(Operacion.COMPRA))) {
                            throw new IllegalArgumentException("externo, producto o tipo incorrecto");
                        }
                        LocalDate fecha = LocalDate.parse(c[2]);
                        LocalDate vencimiento = LocalDate.parse(c[7]);
                        // fechas coherentes: la operación no es futura y no vence antes de hacerse
                        if (fecha.isAfter(LocalDate.now()) || vencimiento.isBefore(fecha)) {
                            throw new IllegalArgumentException("fechas incoherentes");
                        }
                        Operacion o = new Operacion(c[1], fecha, ext, prod,
                                Integer.parseInt(c[5]), Integer.parseInt(c[6]), vencimiento);
                        if (!c[8].equals(Operacion.PENDIENTE)) {
                            // el cobro/pago, entre la fecha de la operación y hoy
                            LocalDate realizada = LocalDate.parse(c[9]);
                            if (realizada.isBefore(fecha) || realizada.isAfter(LocalDate.now())) {
                                throw new IllegalArgumentException("fecha de cobro/pago incoherente");
                            }
                            o.realizar(realizada);
                        }
                        empresa.getOperaciones().add(o);
                        break;
                    default:
                        throw new IllegalArgumentException("tipo desconocido");
                }
            } catch (RuntimeException e) {           // número mal escrito, fecha rara, faltan campos…
                throw new IOException("Línea " + (i + 1) + " incorrecta: " + linea);
            }
        }
        if (empresa.getUsuarios().isEmpty() || empresa.getProductos().isEmpty()) {
            throw new IOException("El fichero no tiene usuarios o productos: no es un fichero de esta aplicación.");
        }
        return empresa;
    }
}
