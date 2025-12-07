package com.cliente.inventario.model;

import java.time.LocalDateTime;

public class Movimiento {
    private Integer id;
    private Integer productoId;
    private LocalDateTime fechaHora;
    private String tipo; // INGRESO, PRODUCCION, CONSUMO, DESPACHO, AJUSTE
    private double cantidad;
    private String observacion;

    public Movimiento() {}

    public Movimiento(Integer id, Integer productoId, LocalDateTime fechaHora, String tipo, double cantidad, String observacion) {
        this.id = id;
        this.productoId = productoId;
        this.fechaHora = fechaHora;
        this.tipo = tipo;
        this.cantidad = cantidad;
        this.observacion = observacion;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getProductoId() { return productoId; }
    public void setProductoId(Integer productoId) { this.productoId = productoId; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public void setFechaHora(LocalDateTime fechaHora) { this.fechaHora = fechaHora; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public double getCantidad() { return cantidad; }
    public void setCantidad(double cantidad) { this.cantidad = cantidad; }
    public String getObservacion() { return observacion; }
    public void setObservacion(String observacion) { this.observacion = observacion; }
}
