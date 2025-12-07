package com.cliente.inventario.model;

public class CierreDiario {
    private Integer id;
    private String fecha; // 'YYYY-MM-DD'
    private Integer productoId;
    private double saldoInicial;
    private double produccion;
    private double ingresos;
    private double consumos;
    private double despachos;
    private double ajustes;
    private double saldoFinal;

    // Getters/Setters
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }
    public Integer getProductoId() { return productoId; }
    public void setProductoId(Integer productoId) { this.productoId = productoId; }
    public double getSaldoInicial() { return saldoInicial; }
    public void setSaldoInicial(double saldoInicial) { this.saldoInicial = saldoInicial; }
    public double getProduccion() { return produccion; }
    public void setProduccion(double produccion) { this.produccion = produccion; }
    public double getIngresos() { return ingresos; }
    public void setIngresos(double ingresos) { this.ingresos = ingresos; }
    public double getConsumos() { return consumos; }
    public void setConsumos(double consumos) { this.consumos = consumos; }
    public double getDespachos() { return despachos; }
    public void setDespachos(double despachos) { this.despachos = despachos; }
    public double getAjustes() { return ajustes; }
    public void setAjustes(double ajustes) { this.ajustes = ajustes; }
    public double getSaldoFinal() { return saldoFinal; }
    public void setSaldoFinal(double saldoFinal) { this.saldoFinal = saldoFinal; }
}
