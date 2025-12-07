package com.cliente.inventario.model;

public class Producto {
    private Integer id;
    private String nombre;
    private Integer stockMinimo;
    private boolean activo;

    public Producto() {}

    public Producto(Integer id, String nombre, Integer stockMinimo, boolean activo) {
        this.id = id;
        this.nombre = nombre;
        this.stockMinimo = stockMinimo;
        this.activo = activo;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public Integer getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(Integer stockMinimo) { this.stockMinimo = stockMinimo; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    @Override
    public String toString() { return nombre; }
}
