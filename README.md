# Factory.io - Backend

API REST de la tienda Factory.io, desarrollada con Java y Spring Boot. Gestiona productos, categorías, usuarios, pedidos, autenticación JWT y permisos por rol, con persistencia en MySQL.

## Requisitos

- Java 17 o superior.
- MySQL en ejecución.
- Windows PowerShell (los comandos de ejemplo son para Windows).

El proyecto incluye Maven Wrapper (`mvnw.cmd`), que descarga Maven si hace falta. No es necesario instalar Maven manualmente.

## Configuración

La aplicación se conecta por defecto a `localhost:3306` con el usuario `root` y a la base de datos `ecommerce_db`. MySQL crea la base de datos automáticamente si el servidor permite crearla. Puedes cambiar la contraseña de la base de datos mediante `SPRING_DATASOURCE_PASSWORD`.

Antes del primer inicio, configura las contraseñas de las cuentas iniciales y la clave JWT en la terminal de PowerShell. Usa contraseñas de al menos 12 caracteres y una clave JWT aleatoria de al menos 32 bytes. No publiques estos valores ni los guardes en el repositorio.

```powershell
$env:SPRING_DATASOURCE_PASSWORD = "tu_clave_mysql"
$env:FACTORY_JWT_SECRET = "reemplaza_esto_por_una_clave_aleatoria_de_32_bytes_o_mas"
$env:FACTORY_ADMIN_PASSWORD = "define_una_clave_segura_para_admin"
$env:FACTORY_VENDEDOR_PASSWORD = "define_una_clave_segura_para_vendedor"
$env:FACTORY_CLIENTE_PASSWORD = "define_una_clave_segura_para_cliente"
```

Los nombres de usuario iniciales son `admin`, `vendedor` y `cliente`. Se pueden personalizar mediante `FACTORY_ADMIN_USERNAME`, `FACTORY_VENDEDOR_USERNAME` y `FACTORY_CLIENTE_USERNAME`. Las cuentas que ya existen en la base de datos no se vuelven a crear.

Para desarrollo local, la cookie de renovación de sesión usa `Secure=false` y `SameSite=Strict` de forma predeterminada. En producción con HTTPS, configura `FACTORY_REFRESH_COOKIE_SECURE=true` y revisa `FACTORY_REFRESH_COOKIE_SAME_SITE` según el dominio del frontend. Si usas `SameSite=None`, también debes habilitar `Secure`.

## Ejecutar

Desde la carpeta del backend:

```powershell
.\mvnw.cmd spring-boot:run
```

La API estará disponible en `http://localhost:8080`. Las variables definidas con `$env:` se mantienen solo en esa terminal; vuelve a configurarlas si abres otra.

## API y seguridad

- Base de rutas: `/api/v1`.
- Documentación Swagger: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html).
- Especificación OpenAPI: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs).
- Autenticación: JWT de acceso y refresh token en cookie `HttpOnly`.
- Roles: `ADMIN`, `VENDEDOR` y `CLIENTE`.

| Recurso | Rutas principales |
| --- | --- |
| Autenticación | `/auth/register`, `/auth/login`, `/auth/refresh`, `/auth/logout` |
| Productos | `/productos` |
| Categorías | `/categorias` |
| Pedidos | `/pedidos`, `/pedidos/mis-pedidos`, `/pedidos/{id}/estado` |
| Usuarios | `/usuarios`, `/usuarios/me` |

El registro público crea cuentas de cliente. Los permisos de administración y gestión de pedidos se aplican en el backend además de las restricciones de la interfaz.

## Pruebas

```powershell
.\mvnw.cmd test
```

## Estructura principal

- `src/main/java`: controladores REST, servicios, entidades, repositorios y configuración de seguridad.
- `src/main/resources/application.properties`: conexión a MySQL y configuración de persistencia.
- `src/test`: pruebas automatizadas.
- `Dockerfile`: imagen del backend.

## Repositorio relacionado

El frontend React se mantiene en un repositorio separado. Configurado para desarrollo local, se comunica con esta API en `http://localhost:8080`.
