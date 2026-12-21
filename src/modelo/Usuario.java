package modelo;

/**
 * Un trabajador de la empresa que puede iniciar sesión (objeto de tarea "Usuario").
 * Su rol (Administrador, Ventas o Almacén) decide qué partes de la aplicación ve.
 * Sus datos se ven y se editan en formularios, no en tablas, por eso basta con atributos normales.
 */
public class Usuario {

    private String dni;
    private String nombre;
    private String apellidos;
    private String telefono;
    private String email;
    private String contrasena;
    private String rol;                     // lo puede cambiar un administrador (Gestión de usuarios)

    public Usuario(String dni, String nombre, String apellidos, String telefono,
                   String email, String contrasena, String rol) {
        this.dni = dni;
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.telefono = telefono;
        this.email = email;
        this.contrasena = contrasena;
        this.rol = rol;
    }

    public String getDni() { return dni; }
    public void setDni(String dni) { this.dni = dni; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }

    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }

    public String getNombreCompleto() {
        return nombre + " " + apellidos;
    }

    // ---------- Permisos según el rol: qué partes de la aplicación puede ver y usar ----------
    public boolean esAdmin() {
        return rol.equals(Empresa.ROL_ADMIN);
    }

    /** Ventas, clientes y cobros: Administrador y Ventas. */
    public boolean puedeVentas() {
        return esAdmin() || rol.equals(Empresa.ROL_VENTAS);
    }

    /** Stock, umbrales, pedidos, proveedores y pagos: Administrador y Almacén. */
    public boolean puedeAlmacen() {
        return esAdmin() || rol.equals(Empresa.ROL_ALMACEN);
    }
}
