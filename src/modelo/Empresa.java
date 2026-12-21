package modelo;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javafx.beans.Observable;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;

/**
 * Todos los datos de la aplicación y las reglas de negocio (el MODELO del patrón MVC).
 *
 * Hay un único objeto Empresa para toda la aplicación: lo crea JavaFXMLApplication y se lo pasa
 * a cada controlador (paso de parámetros entre controladores, sesión 6).
 * Las listas son ObservableList: las vistas que las muestran se actualizan solas (sesión 7).
 * Los controladores NO modifican las listas directamente: llaman a los métodos de esta clase,
 * que aplican las reglas y apuntan que hay cambios sin guardar (sinGuardar, sesión 8).
 */
public class Empresa {

    // Roles (objeto Usuario, atributo Rol). Cada uno solo ve y hace lo de su área (ver Usuario.puede...):
    //   - Administrador: todo.
    //   - Ventas: ventas, clientes y cobros.
    //   - Almacén: stock (umbrales y pedidos), proveedores y pagos.
    public static final String ROL_ADMIN = "Administrador";
    public static final String ROL_VENTAS = "Ventas";
    public static final String ROL_ALMACEN = "Almacén";
    public static final String[] ROLES = { ROL_ADMIN, ROL_VENTAS, ROL_ALMACEN };
    public static final int DIAS_VENCIMIENTO = 30;       // plazo de cobro/pago desde la fecha de la operación

    // ===================== Datos =====================
    private final ObservableList<Usuario> usuarios = FXCollections.observableArrayList();
    private final ObservableList<Externo> externos = FXCollections.observableArrayList();

    // Listas con "extractor" (sesión 8): además de avisar al añadir o quitar elementos, avisan cuando
    // cambia el stock/umbral de un producto o el estado de una operación. Gracias a eso las tablas,
    // el stock actual y los avisos se actualizan solos.
    private final ObservableList<Producto> productos = FXCollections.observableArrayList(
            p -> new Observable[] { p.stockProperty(), p.umbralProperty() });
    private final ObservableList<Operacion> operaciones = FXCollections.observableArrayList(
            o -> new Observable[] { o.estadoProperty() });

    // Clientes y proveedores son la misma lista filtrada por rol (FilteredList, sesión 7): siempre al día
    private final FilteredList<Externo> clientes =
            new FilteredList<>(externos, e -> e.getRol().equals(Externo.CLIENTE));
    private final FilteredList<Externo> proveedores =
            new FilteredList<>(externos, e -> e.getRol().equals(Externo.PROVEEDOR));

    private int siguienteIdExterno = 1;
    private Usuario usuarioActual;           // el que ha iniciado sesión (null si nadie)
    // ¿hay cambios que no están en ningún fichero? (sesión 8). Es una Property (sesión 4) para que
    // la barra de estado muestre "Cambios sin guardar" en cuanto cambia, sin que nadie la avise.
    private final BooleanProperty sinGuardar = new SimpleBooleanProperty(false);

    /** Crea la empresa con unos datos de ejemplo para poder probar la aplicación desde el principio. */
    public static Empresa conDatosDePrueba() {
        Empresa e = new Empresa();
        e.usuarios.add(new Usuario("12345678Z", "Ana", "García López", "600111222",
                "ana@empresa.es", "1234", ROL_ADMIN));
        // USUARIOS DE PRUEBA: los miembros del grupo G2, uno por rol, para probar los permisos.
        // DNI, teléfono y correo inventados (no son los reales). NO se incluirían en la versión final de la aplicación.
        e.usuarios.add(new Usuario("11111111H", "Javier", "Ribal del Río", "611111111",
                "javier@empresa.es", "1234", ROL_ADMIN));
        e.usuarios.add(new Usuario("22222222J", "Pau", "Minguet Micó", "622222222",
                "pau@empresa.es", "1234", ROL_VENTAS));
        e.usuarios.add(new Usuario("33333333P", "Xumiao", "Cheng", "633333333",
                "xumiao@empresa.es", "1234", ROL_ALMACEN));
        e.usuarios.add(new Usuario("44444444A", "Sonia", "Chimeno", "644444444",
                "sonia@empresa.es", "1234", ROL_VENTAS));

        // catálogo fijo (stock y umbrales del prototipo: los Lápices están por debajo de su umbral)
        Producto p1 = new Producto(1, "Grapadoras", 105, 100);
        Producto p2 = new Producto(2, "Cuadernos", 190, 150);
        Producto p3 = new Producto(3, "Bolígrafos", 122, 100);
        Producto p4 = new Producto(4, "Lápices", 50, 90);
        e.productos.addAll(p1, p2, p3, p4);

        Externo levante = e.nuevoExterno(Externo.CLIENTE, "B9612345A", "Comercial Levante S.L.", "961234567", "compras@levante.es");
        Externo marta = e.nuevoExterno(Externo.CLIENTE, "87654321X", "Marta Ruiz Pérez", "655443322", "marta.ruiz@correo.es");
        Externo iberica = e.nuevoExterno(Externo.PROVEEDOR, "A0812345B", "Suministros Ibéricos S.A.", "934567890", "ventas@ibericos.es");
        Externo norte = e.nuevoExterno(Externo.PROVEEDOR, "B2812345C", "Distribuciones Norte S.L.", "912345678", "pedidos@dnorte.es");

        // operaciones con fechas relativas a hoy, para que se vean todos los colores de Tesorería
        LocalDate hoy = LocalDate.now();
        e.operaciones.add(operacion(Operacion.VENTA, hoy.minusDays(3), marta, p1, 4, 100));     // pendiente
        e.operaciones.add(operacion(Operacion.COMPRA, hoy.minusDays(22), norte, p2, 20, 400));  // vence en 8 días
        e.operaciones.add(operacion(Operacion.VENTA, hoy.minusDays(25), marta, p2, 5, 120));    // vence en 5 días
        Operacion pagada = operacion(Operacion.COMPRA, hoy.minusDays(35), iberica, p4, 30, 600);
        pagada.realizar(hoy.minusDays(20));
        e.operaciones.add(pagada);
        e.operaciones.add(operacion(Operacion.VENTA, hoy.minusDays(40), levante, p1, 10, 250)); // vencida
        e.operaciones.add(operacion(Operacion.COMPRA, hoy.minusDays(45), iberica, p3, 15, 300)); // vencida
        Operacion cobrada = operacion(Operacion.VENTA, hoy.minusDays(50), levante, p3, 8, 200);
        cobrada.realizar(hoy.minusDays(30));
        e.operaciones.add(cobrada);
        return e;
    }

    private static Operacion operacion(String tipo, LocalDate fecha, Externo externo, Producto producto,
                                       int cantidad, int importe) {
        return new Operacion(tipo, fecha, externo, producto, cantidad, importe,
                             fecha.plusDays(DIAS_VENCIMIENTO));
    }

    // ===================== Usuarios y sesión =====================
    public ObservableList<Usuario> getUsuarios() {
        return usuarios;
    }

    /**
     * Inicia sesión con el DNI/NIE o el email y la contraseña.
     * Devuelve el usuario si las credenciales son correctas, o null si no lo son.
     */
    public Usuario iniciarSesion(String dniOEmail, String contrasena) {
        for (Usuario u : usuarios) {
            boolean mismoUsuario = u.getDni().equalsIgnoreCase(dniOEmail)
                                || u.getEmail().equalsIgnoreCase(dniOEmail);
            if (mismoUsuario && u.getContrasena().equals(contrasena)) {
                usuarioActual = u;
                return u;
            }
        }
        return null;
    }

    public void cerrarSesion() {
        usuarioActual = null;
    }

    public Usuario getUsuarioActual() {
        return usuarioActual;
    }

    /** ¿Hay algún usuario, distinto de 'excepto', con ese DNI/NIE? (excepto puede ser null) */
    public boolean existeDni(String dni, Usuario excepto) {
        for (Usuario u : usuarios) {
            if (u != excepto && u.getDni().equalsIgnoreCase(dni.trim())) {
                return true;
            }
        }
        return false;
    }

    /** ¿Hay algún usuario, distinto de 'excepto', con ese email? (excepto puede ser null) */
    public boolean existeEmail(String email, Usuario excepto) {
        for (Usuario u : usuarios) {
            if (u != excepto && u.getEmail().equalsIgnoreCase(email.trim())) {
                return true;
            }
        }
        return false;
    }

    public void registrarUsuario(Usuario usuario) {
        usuarios.add(usuario);
        sinGuardar.set(true);
    }

    public void modificarUsuario(Usuario u, String dni, String nombre, String apellidos,
                                 String telefono, String email) {
        u.setDni(dni);
        u.setNombre(nombre);
        u.setApellidos(apellidos);
        u.setTelefono(telefono);
        u.setEmail(email);
        sinGuardar.set(true);
    }

    /** Cambia la contraseña (desde Mis datos). Cada usuario solo puede cambiar la suya, ni siquiera un administrador la de otro. */
    public void cambiarContrasena(Usuario u, String nueva) {
        if (u != usuarioActual) {
            throw new IllegalArgumentException("Solo puede cambiar su propia contraseña");
        }
        u.setContrasena(nueva);
        sinGuardar.set(true);
    }

    /** ¿Cuántos administradores hay? Siempre tiene que quedar al menos uno. */
    public int contarAdmins() {
        int n = 0;
        for (Usuario u : usuarios) {
            if (u.esAdmin()) {
                n++;
            }
        }
        return n;
    }

    /** Cambia el rol de un usuario (solo administradores). No se puede quitar el último administrador. */
    public void cambiarRol(Usuario u, String rol) {
        if (u.esAdmin() && !rol.equals(ROL_ADMIN) && contarAdmins() == 1) {
            throw new IllegalArgumentException("Tiene que quedar al menos un administrador");
        }
        u.setRol(rol);
        sinGuardar.set(true);
    }

    /**
     * Da de baja a un usuario (solo administradores). No se puede eliminar al usuario que tiene la
     * sesión iniciada ni al último administrador. Sus ventas y compras no se tocan: no guardan quién las hizo.
     */
    public void eliminarUsuario(Usuario u) {
        if (u == usuarioActual) {
            throw new IllegalArgumentException("No puede eliminar su propio usuario");
        }
        if (u.esAdmin() && contarAdmins() == 1) {
            throw new IllegalArgumentException("Tiene que quedar al menos un administrador");
        }
        usuarios.remove(u);
        sinGuardar.set(true);
    }

    // ===================== Externos (clientes y proveedores) =====================
    public ObservableList<Externo> getExternos() { return externos; }
    public ObservableList<Externo> getClientes() { return clientes; }
    public ObservableList<Externo> getProveedores() { return proveedores; }

    /** ¿Hay ya un cliente (o un proveedor, según el rol) con ese NIF? No se admiten duplicados. */
    public boolean existeNif(String nif, String rol) {
        for (Externo e : externos) {
            if (e.getRol().equals(rol) && e.getNif().equalsIgnoreCase(nif.trim())) {
                return true;
            }
        }
        return false;
    }

    /** B19/B21: registra un cliente o un proveedor y le asigna un identificador. */
    public Externo registrarExterno(String rol, String nif, String nombre, String telefono, String email) {
        Externo nuevo = nuevoExterno(rol, nif, nombre, telefono, email);
        sinGuardar.set(true);
        return nuevo;
    }

    private Externo nuevoExterno(String rol, String nif, String nombre, String telefono, String email) {
        Externo nuevo = new Externo(siguienteIdExterno, rol, nif, nombre, telefono, email);
        siguienteIdExterno++;
        externos.add(nuevo);
        return nuevo;
    }

    // ===================== Productos y stock =====================
    public ObservableList<Producto> getProductos() {
        return productos;
    }

    /** B9: cambia el umbral mínimo de un producto. */
    public void cambiarUmbral(Producto producto, int umbral) {
        if (producto.getUmbral() != umbral) {
            producto.setUmbral(umbral);
            sinGuardar.set(true);
        }
    }

    public List<Producto> productosBajoUmbral() {
        List<Producto> bajos = new ArrayList<>();
        for (Producto p : productos) {
            if (p.bajoUmbral()) {
                bajos.add(p);
            }
        }
        return bajos;
    }

    // ===================== Operaciones: ventas y pedidos =====================
    public ObservableList<Operacion> getOperaciones() {
        return operaciones;
    }

    /**
     * B6: registra una venta. Resta el stock y genera el cobro pendiente (el estado de la operación).
     * El formulario ya impide vender más de lo que hay; aquí se comprueba otra vez por seguridad.
     */
    public Operacion registrarVenta(Externo cliente, Producto producto, int cantidad, int importe) {
        if (cantidad > producto.getStock()) {
            throw new IllegalArgumentException("La cantidad supera el stock disponible");
        }
        Operacion venta = operacion(Operacion.VENTA, LocalDate.now(), cliente, producto, cantidad, importe);
        producto.setStock(producto.getStock() - cantidad);
        operaciones.add(0, venta);                  // al principio: la más reciente arriba
        sinGuardar.set(true);
        return venta;
    }

    /** B10: registra un pedido a un proveedor. Suma el stock y genera el pago pendiente. */
    public Operacion registrarPedido(Externo proveedor, Producto producto, int cantidad, int importe) {
        Operacion compra = operacion(Operacion.COMPRA, LocalDate.now(), proveedor, producto, cantidad, importe);
        producto.setStock(producto.getStock() + cantidad);
        operaciones.add(0, compra);
        sinGuardar.set(true);
        return compra;
    }

    /** B16/B17: registra el cobro (venta) o el pago (compra). Solo si está pendiente. */
    public void marcarRealizada(Operacion operacion, LocalDate fecha) {
        if (operacion.isRealizada()) {
            throw new IllegalArgumentException("La operación ya estaba cobrada/pagada");
        }
        // no se puede cobrar/pagar antes de la venta/compra ni con una fecha futura
        if (fecha == null || fecha.isBefore(operacion.getFecha()) || fecha.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de cobro/pago debe estar entre la de la operación y hoy");
        }
        operacion.realizar(fecha);
        sinGuardar.set(true);
    }

    // ===================== Tesorería =====================
    /** B11: el saldo disponible se calcula SOLO con los cobros y pagos realizados. */
    public int saldoDisponible() {
        int saldo = 0;
        for (Operacion o : operaciones) {
            if (o.isRealizada()) {
                saldo += o.isVenta() ? o.getImporte() : -o.getImporte();
            }
        }
        return saldo;
    }

    /** B12: saldo previsto si se cobra y se paga todo lo pendiente. */
    public int prevision() {
        int prevision = saldoDisponible();
        for (Operacion o : operaciones) {
            if (!o.isRealizada()) {
                prevision += o.isVenta() ? o.getImporte() : -o.getImporte();
            }
        }
        return prevision;
    }

    /** Suma de los cobros (ventas=true) o de los pagos (ventas=false) realizados en un año. */
    public int totalRealizadoEnAnio(boolean ventas, int anio) {
        int total = 0;
        for (Operacion o : operaciones) {
            if (o.isVenta() == ventas && o.isRealizada() && o.getFechaRealizacion().getYear() == anio) {
                total += o.getImporte();
            }
        }
        return total;
    }

    /** Suma de los cobros (ventas=true) o de los pagos (ventas=false) que siguen pendientes. */
    public int totalPendiente(boolean ventas) {
        int total = 0;
        for (Operacion o : operaciones) {
            if (o.isVenta() == ventas && !o.isRealizada()) {
                total += o.getImporte();
            }
        }
        return total;
    }

    /** Número de cobros (ventas=true) o de pagos (ventas=false) pendientes. */
    public int contarPendientes(boolean ventas) {
        int n = 0;
        for (Operacion o : operaciones) {
            if (o.isVenta() == ventas && !o.isRealizada()) {
                n++;
            }
        }
        return n;
    }

    /** Importe total de las ventas (ventas=true) o compras (ventas=false) hechas en un mes. */
    public int totalOperacionesEnMes(boolean ventas, LocalDate mes) {
        int total = 0;
        for (Operacion o : operaciones) {
            if (o.isVenta() == ventas && o.getFecha().getYear() == mes.getYear()
                    && o.getFecha().getMonth() == mes.getMonth()) {
                total += o.getImporte();
            }
        }
        return total;
    }

    /** Número de ventas (ventas=true) o compras (ventas=false) hechas en un mes. */
    public int contarOperacionesEnMes(boolean ventas, LocalDate mes) {
        int n = 0;
        for (Operacion o : operaciones) {
            if (o.isVenta() == ventas && o.getFecha().getYear() == mes.getYear()
                    && o.getFecha().getMonth() == mes.getMonth()) {
                n++;
            }
        }
        return n;
    }

    // ===================== Detalle de un cliente o proveedor (T28, T30) =====================
    /** Suma de los importes de las operaciones de un externo; solo pendientes si pendientes=true. */
    public int totalDeExterno(Externo externo, boolean soloPendientes) {
        int total = 0;
        for (Operacion o : operaciones) {
            if (o.getExterno() == externo && (!soloPendientes || !o.isRealizada())) {
                total += o.getImporte();
            }
        }
        return total;
    }

    /** Número de operaciones de un externo ya vencidas sin cobrar/pagar. */
    public int contarVencidasDeExterno(Externo externo) {
        int n = 0;
        for (Operacion o : operaciones) {
            if (o.getExterno() == externo && o.estaVencida(LocalDate.now())) {
                n++;
            }
        }
        return n;
    }

    // ===================== Evolución del stock de un producto (T11, T12) =====================
    /**
     * Movimientos de un producto en orden de fecha, con el stock que quedó después de cada uno.
     * Solo se guarda el stock ACTUAL, así que se calcula hacia atrás: el stock antes de todos los
     * movimientos es el actual menos las entradas más las salidas; luego se recorre hacia delante.
     */
    public List<MovimientoStock> evolucionStock(Producto producto) {
        List<Operacion> suyas = new ArrayList<>();
        int inicial = producto.getStock();
        for (Operacion o : operaciones) {
            if (o.getProducto() == producto) {
                suyas.add(o);
                inicial += o.isVenta() ? o.getCantidad() : -o.getCantidad();
            }
        }
        // ordenar por fecha (Comparator con lambda, como el comparador de la SortedList de la sesión 7)
        suyas.sort((a, b) -> a.getFecha().compareTo(b.getFecha()));

        List<MovimientoStock> movimientos = new ArrayList<>();
        int stock = inicial;
        for (Operacion o : suyas) {
            int cambio = o.isVenta() ? -o.getCantidad() : o.getCantidad();
            stock += cambio;
            movimientos.add(new MovimientoStock(o, cambio, stock));
        }
        return movimientos;
    }

    /** Unidades vendidas (ventas=true) o compradas (ventas=false) de un producto. */
    public int unidades(Producto producto, boolean ventas) {
        int n = 0;
        for (Operacion o : operaciones) {
            if (o.getProducto() == producto && o.isVenta() == ventas) {
                n += o.getCantidad();
            }
        }
        return n;
    }

    // ===================== Avisos (B22) =====================
    /**
     * Cuántos de los cuatro avisos están activos PARA EL USUARIO DE LA SESIÓN (cada rol ve los de su área):
     * productos bajo su umbral, cobros/pagos que vencen en 10 días, cobros/pagos vencidos y saldo negativo.
     * Lo usa el botón "Avisos (n)" de la barra superior.
     */
    public int contarAvisosActivos() {
        Usuario u = usuarioActual;
        int n = 0;
        if (u.puedeAlmacen() && !productosBajoUmbral().isEmpty()) {
            n++;
        }
        if (contarVencenPronto(u.puedeVentas(), u.puedeAlmacen()) > 0) {
            n++;
        }
        if (contarVencidas(u.puedeVentas(), u.puedeAlmacen()) > 0) {
            n++;
        }
        if (u.esAdmin() && saldoDisponible() < 0) {
            n++;
        }
        return n;
    }

    /** Cobros (si cobros=true) más pagos (si pagos=true) que vencen en 10 días o menos. */
    public int contarVencenPronto(boolean cobros, boolean pagos) {
        return (cobros ? contarVencenPronto(true) : 0) + (pagos ? contarVencenPronto(false) : 0);
    }

    /** Cobros (si cobros=true) más pagos (si pagos=true) ya vencidos. */
    public int contarVencidas(boolean cobros, boolean pagos) {
        return (cobros ? contarVencidas(true) : 0) + (pagos ? contarVencidas(false) : 0);
    }

    /** Número de cobros (ventas=true) o pagos (ventas=false) pendientes que vencen en 10 días o menos. */
    public int contarVencenPronto(boolean ventas) {
        int n = 0;
        for (Operacion o : operaciones) {
            if (o.isVenta() == ventas && o.vencePronto(LocalDate.now())) {
                n++;
            }
        }
        return n;
    }

    /** Número de cobros (ventas=true) o pagos (ventas=false) pendientes ya vencidos. */
    public int contarVencidas(boolean ventas) {
        int n = 0;
        for (Operacion o : operaciones) {
            if (o.isVenta() == ventas && o.estaVencida(LocalDate.now())) {
                n++;
            }
        }
        return n;
    }

    // ===================== Ficheros (sesión 8) =====================
    public BooleanProperty sinGuardarProperty() {
        return sinGuardar;
    }

    public boolean isSinGuardar() {
        return sinGuardar.get();
    }

    public void setSinGuardar(boolean sinGuardar) {
        this.sinGuardar.set(sinGuardar);
    }

    /**
     * Sustituye todos los datos por los de otra empresa (la leída de un fichero).
     * Se usa setAll() sobre las MISMAS listas: así las vistas que las muestran se actualizan solas.
     */
    public void copiarDe(Empresa otra) {
        usuarios.setAll(otra.usuarios);
        externos.setAll(otra.externos);
        productos.setAll(otra.productos);
        operaciones.setAll(otra.operaciones);
        siguienteIdExterno = 1;
        for (Externo e : externos) {
            siguienteIdExterno = Math.max(siguienteIdExterno, e.getId() + 1);
        }
        sinGuardar.set(false);
    }

    /** Tras abrir un fichero: busca en los datos nuevos al usuario con ese DNI. false si no está. */
    public boolean recuperarSesion(String dni) {
        usuarioActual = null;
        for (Usuario u : usuarios) {
            if (u.getDni().equalsIgnoreCase(dni)) {
                usuarioActual = u;
            }
        }
        return usuarioActual != null;
    }

    // ===================== Validaciones (las usan los formularios) =====================
    private static final String LETRAS_DNI = "TRWAGMYFPDXBNJZSQVHLCKE";

    /**
     * DNI: 8 cifras y la letra de control. NIE: X, Y o Z, 7 cifras y la letra de control.
     * La letra es LETRAS_DNI[número % 23]; en el NIE la X, Y, Z valen 0, 1, 2.
     */
    public static boolean dniValido(String texto) {
        String dni = texto.trim().toUpperCase();
        if (dni.matches("[XYZ]\\d{7}[A-Z]")) {
            dni = "XYZ".indexOf(dni.charAt(0)) + dni.substring(1);   // X1234567L -> 01234567L
        }
        if (!dni.matches("\\d{8}[A-Z]")) {
            return false;
        }
        int numero = Integer.parseInt(dni.substring(0, 8));
        return dni.charAt(8) == LETRAS_DNI.charAt(numero % 23);
    }

    /**
     * NIF de un cliente o proveedor: el DNI/NIE de una persona, o el CIF de una empresa
     * (letra de tipo de sociedad + 7 cifras + carácter de control; solo se comprueba el formato).
     */
    public static boolean nifValido(String texto) {
        return dniValido(texto) || texto.trim().toUpperCase().matches("[ABCDEFGHJNPQRSUVW]\\d{7}[0-9A-J]");
    }

    /** 9 cifras, sin espacios. */
    public static boolean telefonoValido(String texto) {
        return texto.trim().matches("\\d{9}");
    }

    /** Algo@algo.algo, sin espacios. */
    public static boolean emailValido(String texto) {
        return texto.trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    }

    /** Número entero mayor que 0 y sin decimales (como mucho 9 cifras, para que quepa en un int). */
    public static boolean esEnteroPositivo(String texto) {
        return texto.trim().matches("[1-9]\\d{0,8}");
    }

    /** Número entero mayor o igual que 0 (los umbrales). */
    public static boolean esEnteroNoNegativo(String texto) {
        return texto.trim().matches("\\d{1,9}");
    }
}
