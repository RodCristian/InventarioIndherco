package com.cliente.inventario.service;

import com.cliente.inventario.config.Database;
import com.cliente.inventario.model.Producto;
import com.cliente.inventario.repository.MovimientoRepository;
import com.cliente.inventario.repository.ProductoRepository;

import java.sql.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Genera el CIERRE DIARIO.
 * Si productoId es null => cierra TODOS los productos.
 *
 * Crea/usa la tabla cierre_diario con índice único (fecha, producto_id).
 * Guarda: prod, ing, cons, desp, aj del día + saldo_final (acumulado) al cierre.
 */
public class CierreService {

    private final ProductoRepository prodRepo = new ProductoRepository();
    private final MovimientoRepository movRepo = new MovimientoRepository();

    public void generarCierreDiario(LocalDate fecha, Integer productoIdOrNull) {
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            ensureSchema(c);

            if (productoIdOrNull == null) {
                List<Producto> productos = prodRepo.findAll();
                for (Producto p : productos) {
                    generarCierreDeProducto(c, fecha, p.getId());
                }
            } else {
                generarCierreDeProducto(c, fecha, productoIdOrNull);
            }

            c.commit();
        } catch (SQLException e) {
            throw new RuntimeException("Error generando cierre diario", e);
        }
    }

    /** Crea la tabla si no existe. */
    private void ensureSchema(Connection c) throws SQLException {
        try (Statement st = c.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS cierre_diario (
                  id           INTEGER PRIMARY KEY AUTOINCREMENT,
                  fecha        TEXT NOT NULL,            -- 'YYYY-MM-DD'
                  producto_id  INTEGER NOT NULL,
                  prod         REAL NOT NULL DEFAULT 0,
                  ing          REAL NOT NULL DEFAULT 0,
                  cons         REAL NOT NULL DEFAULT 0,
                  desp         REAL NOT NULL DEFAULT 0,
                  aj           REAL NOT NULL DEFAULT 0,
                  saldo_final  REAL NOT NULL DEFAULT 0,
                  UNIQUE (fecha, producto_id)
                )
            """);
        }
    }

    /** Calcula totales del día y saldo final, y hace UPSERT en cierre_diario. */
    private void generarCierreDeProducto(Connection c, LocalDate fecha, int productoId) throws SQLException {
        // Totales del DÍA por tipo
        Map<String, Double> r = movRepo.resumenDelDia(productoId, fecha);
        double prod = r.getOrDefault("PRODUCCION", 0.0);
        double ing  = r.getOrDefault("INGRESO",    0.0);
        double cons = r.getOrDefault("CONSUMO",    0.0);
        double desp = r.getOrDefault("DESPACHO",   0.0);
        double aj   = r.getOrDefault("AJUSTE",     0.0);

        // Saldo final ACUMULADO a la fecha (snapshot del stock real)
        double saldoFinal = movRepo.saldoActual(productoId);

        // UPSERT (SQLite)
        try (PreparedStatement ps = c.prepareStatement("""
            INSERT INTO cierre_diario (fecha, producto_id, prod, ing, cons, desp, aj, saldo_final)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(fecha, producto_id) DO UPDATE SET
              prod=excluded.prod,
              ing=excluded.ing,
              cons=excluded.cons,
              desp=excluded.desp,
              aj=excluded.aj,
              saldo_final=excluded.saldo_final
        """)) {
            ps.setString(1, fecha.toString());
            ps.setInt(2, productoId);
            ps.setDouble(3, prod);
            ps.setDouble(4, ing);
            ps.setDouble(5, cons);
            ps.setDouble(6, desp);
            ps.setDouble(7, aj);
            ps.setDouble(8, saldoFinal);
            ps.executeUpdate();
        }
    }
}
