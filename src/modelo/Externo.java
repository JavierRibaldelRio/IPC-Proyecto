package modelo;

/**
 * Un cliente o un proveedor de la empresa (objeto de tarea "Externo").
 * Una vez registrado no se modifica, así que no necesita Properties: la tabla lee sus getters
 * con PropertyValueFactory (sesión 7).
 */
public class Externo {

    public static final String CLIENTE = "Cliente";
    public static final String PROVEEDOR = "Proveedor";

    private final int id;
    private final String rol;          // CLIENTE o PROVEEDOR
    private final String nif;
    private final String nombre;
    private final String telefono;
    private final String email;

    public Externo(int id, String rol, String nif, String nombre, String telefono, String email) {
        this.id = id;
        this.rol = rol;
        this.nif = nif;
        this.nombre = nombre;
        this.telefono = telefono;
        this.email = email;
    }

    public int getId() { return id; }
    public String getRol() { return rol; }
    public String getNif() { return nif; }
    public String getNombre() { return nombre; }
    public String getTelefono() { return telefono; }
    public String getEmail() { return email; }

    /** Lo que se ve en los ComboBox y en las columnas de tipo Externo. */
    @Override
    public String toString() {
        return nombre;
    }
}
