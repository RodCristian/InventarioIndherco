package com.cliente.inventario.ui.controllers;

import com.cliente.inventario.model.Producto;
import com.cliente.inventario.repository.ProductoRepository;
import com.cliente.inventario.service.InventarioService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

public class PlantaController {
    @FXML private ComboBox<Producto> cmbProducto;
    @FXML private TextField txtCantidad, txtObs;
    @FXML private ComboBox<String> cmbTipo;
    @FXML private Label lblSaldo;

    private final ProductoRepository prodRepo = new ProductoRepository();
    private final InventarioService invService = new InventarioService();

    @FXML public void initialize() {
        cmbProducto.setItems(FXCollections.observableArrayList(prodRepo.findAll()));
        cmbTipo.setItems(FXCollections.observableArrayList("PRODUCCION","CONSUMO","DESPACHO","INGRESO"));
        cmbTipo.getSelectionModel().selectFirst();
        cmbProducto.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> refrescarSaldo());
    }

    private void refrescarSaldo() {
        Producto p = cmbProducto.getValue();
        if (p != null) {
            double s = invService.saldo(p.getId());
            lblSaldo.setText("Saldo: " + s);
        }
    }

    @FXML public void registrar() {
        Producto p = cmbProducto.getValue();
        if (p == null) { new Alert(Alert.AlertType.WARNING, "Seleccione producto").showAndWait(); return; }
        double cantidad;
        try { cantidad = Double.parseDouble(txtCantidad.getText().trim()); }
        catch (Exception e) { new Alert(Alert.AlertType.WARNING, "Cantidad inválida").showAndWait(); return; }
        String tipo = cmbTipo.getValue();
        String obs = txtObs.getText();

        switch (tipo) {
            case "PRODUCCION" -> invService.producir(p.getId(), cantidad, obs);
            case "CONSUMO" -> invService.consumir(p.getId(), cantidad, obs);
            case "DESPACHO" -> invService.despachar(p.getId(), cantidad, obs);
            case "INGRESO" -> invService.ingreso(p.getId(), cantidad, obs);
        }
        txtCantidad.clear(); txtObs.clear();
        refrescarSaldo();
    }
}
