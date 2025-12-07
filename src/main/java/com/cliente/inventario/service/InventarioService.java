package com.cliente.inventario.service;

import com.cliente.inventario.model.Movimiento;
import com.cliente.inventario.repository.MovimientoRepository;

public class InventarioService {
    private final MovimientoRepository movRepo = new MovimientoRepository();

    public void producir(int productoId, double cantidad, String obs) {
        registrar(productoId, "PRODUCCION", cantidad, obs);
    }
    public void ingreso(int productoId, double cantidad, String obs) {
        registrar(productoId, "INGRESO", cantidad, obs);
    }
    public void consumir(int productoId, double cantidad, String obs) {
        registrar(productoId, "CONSUMO", cantidad, obs);
    }
    public void despachar(int productoId, double cantidad, String obs) {
        registrar(productoId, "DESPACHO", cantidad, obs);
    }
    public double saldo(int productoId) {
        return movRepo.saldoActual(productoId);
    }

    private void registrar(int productoId, String tipo, double cantidad, String obs) {
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser > 0");
        Movimiento m = new Movimiento();
        m.setProductoId(productoId);
        m.setTipo(tipo);
        m.setCantidad(cantidad);
        m.setObservacion(obs);
        movRepo.insert(m);
    }
}
