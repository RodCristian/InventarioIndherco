package com.cliente.inventario.repository;

import com.cliente.inventario.config.Database;
import com.cliente.inventario.model.Producto;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProductoRepository {

    public List<Producto> findAll() {
        List<Producto> list = new ArrayList<>();
        final String sql = "SELECT id, nombre, stock_minimo, activo FROM producto ORDER BY id";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Producto p = new Producto(
                        rs.getInt("id"),
                        rs.getString("nombre"),
                        rs.getInt("stock_minimo"),
                        rs.getInt("activo") == 1
                );
                list.add(p);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return list;
    }

    public Optional<Producto> findById(int id) {
        final String sql = "SELECT id, nombre, stock_minimo, activo FROM producto WHERE id = ?";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();

                Producto p = new Producto(
                        rs.getInt("id"),
                        rs.getString("nombre"),
                        rs.getInt("stock_minimo"),
                        rs.getInt("activo") == 1
                );
                return Optional.of(p);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public int insert(Producto p) {
        // nombre, stock_minimo, activo  → 3 columnas = 3 placeholders
        final String sql = "INSERT INTO producto(nombre, stock_minimo, activo) VALUES(?,?,?)";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, p.getNombre());
            ps.setInt(2, p.getStockMinimo() == null ? 0 : p.getStockMinimo());
            ps.setInt(3, p.isActivo() ? 1 : 0);

            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return -1;
    }
}
