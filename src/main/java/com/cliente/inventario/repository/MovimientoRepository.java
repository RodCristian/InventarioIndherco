package com.cliente.inventario.repository;

import com.cliente.inventario.config.Database;
import com.cliente.inventario.model.Movimiento;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class MovimientoRepository {
    private static final DateTimeFormatter F = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public void insert(Movimiento m) {
        String sql = "INSERT INTO movimiento(producto_id, fecha_hora, tipo, cantidad, observacion) VALUES(?, datetime('now'), ?, ?, ?)";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, m.getProductoId());
            ps.setString(2, m.getTipo());
            ps.setDouble(3, m.getCantidad());
            ps.setString(4, m.getObservacion());
            ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    public double saldoActual(int productoId) {
        String sql = "SELECT " +
            "COALESCE(SUM(" +
            "CASE tipo " +
            " WHEN 'INGRESO' THEN cantidad " +
            " WHEN 'PRODUCCION' THEN cantidad " +
            " WHEN 'AJUSTE' THEN cantidad " +
            " WHEN 'CONSUMO' THEN -cantidad " +
            " WHEN 'DESPACHO' THEN -cantidad " +
            "END), 0) as saldo " +
            "FROM movimiento WHERE producto_id=?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, productoId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble("saldo") : 0.0;
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    public Map<String, Double> resumenDelDia(int productoId, LocalDate fecha) {
        String sql = "SELECT tipo, COALESCE(SUM(cantidad),0) total FROM movimiento " +
                     "WHERE producto_id=? AND date(fecha_hora)=? GROUP BY tipo";
        Map<String, Double> map = new HashMap<>();
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, productoId);
            ps.setString(2, fecha.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) map.put(rs.getString("tipo"), rs.getDouble("total"));
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return map;
    }
    public List<Map<String, Object>> ultimosMovimientos(int productoId, int limit) {
        String sql = "SELECT fecha_hora, tipo, cantidad, COALESCE(observacion,'') AS observacion " +
                     "FROM movimiento WHERE producto_id=? " +
                     "ORDER BY datetime(fecha_hora) DESC, id DESC LIMIT ?";
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, productoId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("fecha_hora", rs.getString("fecha_hora"));
                    row.put("tipo", rs.getString("tipo"));
                    row.put("cantidad", rs.getDouble("cantidad"));
                    row.put("observacion", rs.getString("observacion"));
                    list.add(row);
                }
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return list;
    }

    public Integer ultimoMovimientoDelDiaId(int productoId, LocalDate fecha) {
        String sql = "SELECT id FROM movimiento " +
                     "WHERE producto_id=? AND date(fecha_hora)=? " +
                     "ORDER BY datetime(fecha_hora) DESC, id DESC LIMIT 1";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, productoId);
            ps.setString(2, fecha.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("id");
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return null;
    }

    public void deleteById(int id) {
        String sql = "DELETE FROM movimiento WHERE id=?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException(e); }
    }
}
