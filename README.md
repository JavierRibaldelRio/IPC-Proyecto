# Gestión G2: proyecto de IPC

Aplicación de escritorio de **gestión empresarial** hecha con **JavaFX + FXML** para la asignatura
*Interfaces Persona-Computador* (DSIC, Universitat Politècnica de València), curso 2026-27,
grupo G2 del Doble Grado en ADE e Ingeniería Informática.

Gestiona usuarios, ventas, stock, tesorería (cobros y pagos), externos (clientes y proveedores) y avisos.
La interfaz, el código y los comentarios están en español.

## Funcionalidades

| Área | Qué se puede hacer |
|---|---|
| **Inicio** | Resumen con cifras clicables, últimas operaciones, accesos rápidos y avisos. Guardar y abrir los datos en CSV (Ctrl+S / Ctrl+O). |
| **Ventas** | Consultar ventas filtrando por fechas y cliente; registrar una venta (no deja vender más de lo que hay en stock). |
| **Stock** | Stock actual de cada producto (aviso si está en su umbral o por debajo), movimientos, evolución de cada producto, umbrales y pedidos a proveedores. |
| **Tesorería** | Global, Cobros y Pagos con filtros por estado y por fechas; registrar un cobro o un pago; previsión de tesorería. |
| **Externos** | Clientes y proveedores: buscador, ficha con sus operaciones y registro de nuevos. |
| **Avisos** | Stock bajo umbral, cobros y pagos que vencen en 10 días o ya vencidos, y balance de tesorería. |
| **Usuario** | Mis datos (modificar los datos personales y cambiar la contraseña). Los administradores tienen además **Gestión de usuarios**: dar de alta, modificar y eliminar usuarios. |

Algunas reglas:

- Una venta descuenta stock y crea un **cobro pendiente**; un pedido suma stock y crea un **pago pendiente**. Vencen a los 30 días.
- El saldo disponible solo cuenta los cobros y pagos ya realizados.
- Las fechas son coherentes: no se pueden elegir fechas futuras ni periodos al revés en los filtros, y un cobro o pago no puede ser anterior a su venta o compra.
- Cada usuario solo puede cambiar su propia contraseña. Un administrador no puede eliminarse a sí mismo y siempre queda al menos un administrador.

### Roles

| Rol | Puede usar |
|---|---|
| **Administrador** | Todo, incluida la Gestión de usuarios, Tesorería Global, Previsión y Externos → Todos. |
| **Ventas** | Ventas, clientes y cobros. El stock, solo para consultarlo. |
| **Almacén** | Stock, umbrales, pedidos, proveedores y pagos. |

Lo que un rol no puede usar no aparece en los menús.

### Usuarios de prueba

Datos inventados, solo para probar los permisos de cada rol. La contraseña de todos es `1234`.
También se puede entrar con el correo (`nombre@empresa.es`).

| DNI / NIE | Nombre | Rol |
|---|---|---|
| `12345678Z` | Ana García López | Administrador |
| `11111111H` | Javier Ribal del Río | Administrador |
| `22222222J` | Pau Minguet Micó | Ventas |
| `33333333P` | Xumiao Cheng | Almacén |
| `44444444A` | Sonia Chimeno | Ventas |

Para probar más deprisa, el inicio de sesión sale relleno con el primer administrador.

## Requisitos

- JDK 11 o posterior (el proyecto compila con `source`/`target` 11).
- [OpenJFX](https://openjfx.io/) con los módulos `javafx.controls` y `javafx.fxml`.
- Opcional: NetBeans con una librería de usuario llamada `JAVAFX` que apunte a los JAR de OpenJFX, y Scene Builder para editar los FXML.

## Compilar y ejecutar

**Con NetBeans:** abrir la carpeta como proyecto y ejecutarlo (clase principal `javafxmlapplication.JavaFXMLApplication`).

**Desde la terminal**, cambiando `FX` por la carpeta `lib` de OpenJFX:

```bash
FX=/ruta/a/javafx/lib
OUT=build/classes
mkdir -p $OUT
javac --release 11 --module-path $FX --add-modules javafx.controls,javafx.fxml \
      -d $OUT $(find src -name '*.java')
(cd src && find . -type f ! -name '*.java' -exec cp --parents {} ../$OUT \;)   # FXML, CSS e imágenes
java --module-path $FX --add-modules javafx.controls,javafx.fxml \
     -cp $OUT javafxmlapplication.JavaFXMLApplication
```

## Estructura

```
src/
├── javafxmlapplication/       interfaz
│   ├── JavaFXMLApplication    clase principal: una ventana que cambia entre Login y la vista principal
│   ├── XxxView.fxml           cada pantalla, con su XxxController
│   ├── Xxx.fxml               ventanas modales (registrar venta, pedido, usuario, cambiar contraseña…)
│   ├── Utils                  validación, diálogos, celdas de tabla, tarjetas de cifras, fechas
│   ├── estilo.css             estilos (paleta verde azulado, variables en .root)
│   ├── iconos/                iconos PNG de la interfaz
│   └── logos/                 logotipos de la UPV, la ETSINF y la Facultad de ADE
└── modelo/                    datos y reglas
    ├── Empresa                dueña de todas las listas y de las reglas de negocio
    ├── Usuario, Externo, Producto, Operacion, MovimientoStock
    └── DatosIO                guardar y abrir los datos en CSV
docs/
└── Proyecto IPC.pdf           documento del proyecto: 1ª entrega (requisitos, escenarios y casos de uso)
                               y 2ª entrega (objetos de tarea, diagrama de contenidos, prototipo, tareas y evaluación)
```

Cada vista se carga con `fx:include` en `MainView.fxml` y la vista activa se pone en el centro de un
`BorderPane`. Los controladores nunca tocan las listas directamente: llaman a los métodos de `Empresa`.

### Formato del CSV

Una línea por objeto, con el tipo en el primer campo y `;` como separador. Las fechas van como `AAAA-MM-DD`.

```
USUARIO;dni;nombre;apellidos;telefono;email;contraseña;rol
EXTERNO;id;rol;nif;nombre;telefono;email
PRODUCTO;id;nombre;stock;umbral
OPERACION;tipo;fecha;idExterno;idProducto;cantidad;importe;vencimiento;estado;fechaCobroPago
```

Si una línea es incorrecta (o sus fechas no son coherentes), no se carga nada y se indica qué línea falla.

## Autores

Javier Ribal del Río, Pau Minguet Micó, Xumiao Cheng y Sonia Chimeno.

## Origen de las imágenes

- **Iconos** (`src/javafxmlapplication/iconos/`): generados con inteligencia artificial (Claude, de Anthropic),
  que los dibujó mediante código Python con la biblioteca Pillow.
- **Logotipos** (`src/javafxmlapplication/logos/`): los oficiales de la Universitat Politècnica de València,
  la ETSINF y la Facultad de ADE, recortados y con fondo transparente. Son propiedad de la UPV y se usan solo
  con fines académicos.
