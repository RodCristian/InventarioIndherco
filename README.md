# InventarioApp (JavaFX + SQLite)

Aplicación de escritorio para inventario (Oficina y Planta):
- Lista todos los productos.
- Agrega producción/ingresos y descuenta despachos/consumos.
- Calcula saldo automáticamente.
- Genera cierres diarios.
- Exporta reporte mensual a PDF.

## Requisitos
- Java 17+
- Maven 3.9+

## Ejecutar
```bash
mvn clean javafx:run
```
La base de datos SQLite se crea en `./data/inventario.db` la primera vez.

## Estructura
- `Oficina`: registra ingresos / alta de nuevos productos, filtro y tabla.
- `Planta`: registra producción/consumo/dispatch, ve saldos.
- `Cierre diario`: consolidación por producto (auto-calculada).
- `Reporte PDF`: `Reportes > Generar PDF mensual`.

## Cambiar a otra BD en el futuro
- Centraliza en `config/Database.java` (driver y URL).
- Mantén repositorios con SQL estándar para portabilidad.
