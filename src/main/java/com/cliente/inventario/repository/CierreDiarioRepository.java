package com.cliente.inventario.repository;

import com.cliente.inventario.config.Database;
import java.sql.*;
import java.time.LocalDate;

public class CierreDiarioRepository {

    public void upsertCierre(LocalDate fecha, int productoId,
                             double saldoInicial, double produccion, double ingresos,
                             double consumos, double despachos, double ajustes, double saldoFinal) {
        String sql = "INSERT INTO cierre_diario(fecha, producto_id, saldo_inicial, produccion, ingresos, consumos, despachos, ajustes, saldo_final) " +
                     "VALUES(?,?,?,?,?,?,?,?,?) " +
                     "ON CONFLICT(fecha, producto_id) DO UPDATE SET " +
                     "saldo_inicial=excluded.saldo_inicial, produccion=excluded.produccion, ingresos=excluded.ingresos, " +
                     "consumos=excluded.consumos, despachos=excluded.despachos, ajustes=excluded.ajustes, saldo_final=excluded.saldo_final";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, fecha.toString());
            ps.setInt(2, productoId);
            ps.setDouble(3, saldoInicial);
            ps.setDouble(4, produccion);
            ps.setDouble(5, ingresos);
            ps.setDouble(6, consumos);
            ps.setDouble(7, despachos);
            ps.setDouble(8, ajustes);
            ps.setDouble(9, saldoFinal);
            ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException(e); }
    }
}
