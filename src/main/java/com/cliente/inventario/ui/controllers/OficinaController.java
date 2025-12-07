package com.cliente.inventario.ui.controllers;

import com.cliente.inventario.model.Producto;
import com.cliente.inventario.repository.ProductoRepository;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

public class OficinaController {
    @FXML private TextField txtNombre, txtUnidad, txtStockMin, txtFiltro;
    @FXML private TableView<Producto> tabla;
    @FXML private TableColumn<Producto, Integer> colId;
    @FXML private TableColumn<Producto, String> colNombre, colUnidad;
    @FXML private TableColumn<Producto, Integer> colStockMin;
    @FXML private TableColumn<Producto, Boolean> colActivo;

    private final ProductoRepository repo = new ProductoRepository();

    // ✅ Lista base + filtrada
    private final ObservableList<Producto> productos = FXCollections.observableArrayList();
    private FilteredList<Producto> filtered;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().getId()).asObject());
        colNombre.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getNombre()));
        colStockMin.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(
                c.getValue().getStockMinimo() == null ? 0 : c.getValue().getStockMinimo()).asObject());
        colActivo.setCellValueFactory(c -> new javafx.beans.property.SimpleBooleanProperty(c.getValue().isActivo()));

        // Carga inicial en la lista base
        productos.setAll(repo.findAll());

        // Filtro sobre la base
        filtered = new FilteredList<>(productos, p -> true);
        tabla.setItems(filtered);

        txtFiltro.textProperty().addListener((obs, o, n) -> {
            final String term = (n == null ? "" : n.toLowerCase());
            filtered.setPredicate(p -> p.getNombre().toLowerCase().contains(term));
        });
    }

    @FXML public void agregarProducto() {
        String nombre = txtNombre.getText().trim();
        String unidad = txtUnidad.getText().trim().isEmpty() ? "unid" : txtUnidad.getText().trim();
        int stockMin = 0;
        try { stockMin = Integer.parseInt(txtStockMin.getText().trim()); } catch (Exception ignored) {}

        if (nombre.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Nombre requerido").showAndWait();
            return;
        }
        Producto p = new Producto(null, nombre, stockMin, true);
        int id = repo.insert(p);
        p.setId(id);

        // ✅ Actualiza la base (la FilteredList y la TableView se actualizan solas)
        productos.add(p);

        txtNombre.clear(); txtUnidad.clear(); txtStockMin.clear();
    }
}
