package com.cliente.inventario.ui.controllers;

import com.cliente.inventario.model.Producto;
import com.cliente.inventario.repository.MovimientoRepository;
import com.cliente.inventario.repository.ProductoRepository;
import com.cliente.inventario.service.CierreService;
import com.cliente.inventario.service.InventarioService;
import com.cliente.inventario.service.ReporteService;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.util.Duration;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Map;

public class InventarioController {

    // Filtro y acciones top
    @FXML private TextField txtFiltro;
    @FXML private Button btnLimpiarFiltro, btnCierreHoy, btnPdfMensual;

    // Tabla productos
    @FXML private TableView<Producto> tablaProductos;
    @FXML private TableColumn<Producto, Integer> colId;
    @FXML private TableColumn<Producto, String>  colNombre;
    @FXML private TableColumn<Producto, String>  colStockReal;

    // Movimientos
    @FXML private ComboBox<Producto> cmbProducto;
    @FXML private ComboBox<String>  cmbTipo;
    @FXML private TextField txtCantidad, txtObs;
    @FXML private Label lblStock;

    // Resumen diario
    @FXML private Label lblResumenDia;

    // Movimientos recientes
    @FXML private TableView<MovimientoRow> tablaRecientes;
    @FXML private TableColumn<MovimientoRow, String> colFecha, colTipo, colCantidad;
    private final ObservableList<MovimientoRow> recientes = FXCollections.observableArrayList();

    // Status bar
    @FXML private Label statusBar;
    @FXML private ProgressIndicator piTrabajo;

    private final ProductoRepository prodRepo = new ProductoRepository();
    private final MovimientoRepository movRepo = new MovimientoRepository();
    private final InventarioService invService = new InventarioService();
    private final CierreService cierreService = new CierreService();
    private final ReporteService reporteService = new ReporteService();

    private final ObservableList<Producto> productos = FXCollections.observableArrayList();
    private FilteredList<Producto> filtered;

    // Debounce para el filtro
    private final PauseTransition filtroDebounce = new PauseTransition(Duration.millis(250));

    @FXML
    public void initialize() {
        // === Columnas productos ===
        colId.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().getId()).asObject());
        colNombre.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getNombre()));
        colStockReal.setCellValueFactory(c -> {
            double saldo = movRepo.saldoActual(c.getValue().getId());
            int entero = (int) Math.round(saldo); // sin decimales
            return new javafx.beans.property.SimpleStringProperty(String.valueOf(entero));
        });

        // === Datos ===
        productos.setAll(prodRepo.findAll());
        filtered = new FilteredList<>(productos, p -> true);
        tablaProductos.setItems(filtered);

        // === Filtro con debounce ===
        txtFiltro.textProperty().addListener((obs, o, n) -> {
            filtroDebounce.setOnFinished(ev -> {
                String term = (n == null ? "" : n.toLowerCase());
                filtered.setPredicate(p -> p.getNombre().toLowerCase().contains(term));
                setStatus("Filtro aplicado: \"" + term + "\"");
            });
            filtroDebounce.playFromStart();
        });

        btnLimpiarFiltro.setOnAction(e -> {
            txtFiltro.clear();
            filtered.setPredicate(p -> true);
            setStatus("Filtro limpiado");
        });

        // === Combos movimientos ===
        cmbProducto.setItems(productos);
        cmbTipo.setItems(FXCollections.observableArrayList("PRODUCCION","INGRESO","CONSUMO","DESPACHO"));
        cmbTipo.getSelectionModel().selectFirst();

        // === Tabla movimientos recientes ===
        colFecha.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getFecha()));
        colTipo.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getTipo()));
        colCantidad.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getCantidad()));
        tablaRecientes.setItems(recientes);

        // === Sincronizaciones ===
        tablaProductos.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                cmbProducto.getSelectionModel().select(n);
                onProductoSeleccionado();
            }
        });
        cmbProducto.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> onProductoSeleccionado());

        // Estado inicial de botones (deshabilitados si no hay producto seleccionado)
        actualizarHabilitados();

        // Atajos de teclado cuando haya escena
        Platform.runLater(() -> {
            Scene scene = tablaProductos.getScene();
            if (scene != null) {
                scene.getAccelerators().put(
                        new javafx.scene.input.KeyCodeCombination(javafx.scene.input.KeyCode.F,
                                javafx.scene.input.KeyCombination.CONTROL_DOWN),
                        () -> txtFiltro.requestFocus()
                );
                scene.getAccelerators().put(
                        new javafx.scene.input.KeyCodeCombination(javafx.scene.input.KeyCode.P,
                                javafx.scene.input.KeyCombination.CONTROL_DOWN),
                        this::generarPdfMensual
                );
                scene.getAccelerators().put(
                        new javafx.scene.input.KeyCodeCombination(javafx.scene.input.KeyCode.D,
                                javafx.scene.input.KeyCombination.CONTROL_DOWN),
                        this::deshacerUltimo
                );
                scene.getAccelerators().put(
                        new javafx.scene.input.KeyCodeCombination(javafx.scene.input.KeyCode.C,
                                javafx.scene.input.KeyCombination.CONTROL_DOWN,
                                javafx.scene.input.KeyCombination.SHIFT_DOWN),
                        this::generarCierreHoy
                );
            }
        });

        setStatus("Listo.");
                // Al final de initialize(), después de setear items/columnas:
        tablaProductos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablaRecientes.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

    }

    private void onProductoSeleccionado() {
        actualizarHabilitados();
        refrescarStockReal();
        refrescarResumen();
        refrescarRecientes();
    }

    private void actualizarHabilitados() {
        boolean seleccionado = cmbProducto.getValue() != null;
        btnCierreHoy.setDisable(!seleccionado);
        btnPdfMensual.setDisable(false); // PDF para todos los productos del mes
    }

    @FXML
    public void registrarMovimiento() {
        Producto p = cmbProducto.getValue();
        if (p == null) { alerta("Selecciona un producto"); return; }

        double cantidad;
        try { cantidad = Double.parseDouble(txtCantidad.getText().trim()); }
        catch (Exception e) { alerta("Cantidad inválida"); return; }

        String tipo = cmbTipo.getValue();
        String obs  = txtObs.getText();

        switch (tipo) {
            case "PRODUCCION" -> invService.producir(p.getId(), cantidad, obs);
            case "INGRESO"    -> invService.ingreso(p.getId(), cantidad, obs);
            case "CONSUMO"    -> invService.consumir(p.getId(), cantidad, obs);
            case "DESPACHO"   -> invService.despachar(p.getId(), cantidad, obs);
        }

        txtCantidad.clear(); txtObs.clear();

        refrescarStockReal();
        tablaProductos.refresh();   // recalcula "Stock real"
        refrescarResumen();
        refrescarRecientes();
        setStatus("Movimiento \"" + tipo + "\" registrado.");
    }

    @FXML
    public void deshacerUltimo() {
        Producto p = cmbProducto.getValue();
        if (p == null) { info("Selecciona un producto."); return; }

        Integer id = movRepo.ultimoMovimientoDelDiaId(p.getId(), LocalDate.now());
        if (id == null) { info("No hay movimientos de hoy para deshacer."); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Eliminar el último movimiento de hoy?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText("Deshacer último movimiento");
        confirm.showAndWait();

        if (confirm.getResult() == ButtonType.YES) {
            movRepo.deleteById(id);
            tablaProductos.refresh();
            refrescarStockReal();
            refrescarResumen();
            refrescarRecientes();
            setStatus("Último movimiento deshecho.");
        }
    }

    @FXML
    public void generarCierreHoy() {
        Alert confirm = new Alert(
                Alert.AlertType.CONFIRMATION,
                "¿Generar el CIERRE de HOY para TODOS los productos?\n" +
                "Este cierre guarda un snapshot con los totales del día (producción, ingresos, consumos, despachos, ajustes) y el saldo final.",
                ButtonType.YES, ButtonType.NO
        );
        confirm.setHeaderText("Cerrar día (TODOS los productos)");
        confirm.showAndWait();
        if (confirm.getResult() != ButtonType.YES) return;

        if (btnCierreHoy != null) btnCierreHoy.setDisable(true);
        setBusy(true, "Generando cierre diario para todos los productos…");

        var task = new javafx.concurrent.Task<Void>() {
            @Override protected Void call() {
                cierreService.generarCierreDiario(LocalDate.now(), null); // null = TODOS
                return null;
            }
        };
        task.setOnSucceeded(e -> {
            setBusy(false, "Cierre diario generado (todos los productos).");
            if (btnCierreHoy != null) btnCierreHoy.setDisable(false);
            info("Cierre diario generado para TODOS los productos.");
            tablaProductos.refresh();
            refrescarStockReal();
            refrescarResumen();
            refrescarRecientes();
        });
        task.setOnFailed(e -> {
            setBusy(false, "Error al generar cierre.");
            if (btnCierreHoy != null) btnCierreHoy.setDisable(false);
            alerta("Ocurrió un error al generar el cierre: " + task.getException().getMessage());
        });
        new Thread(task, "Cierre-Global-Task").start();
    }

    @FXML
    public void generarPdfMensual() {
        btnPdfMensual.setDisable(true);
        setBusy(true, "Generando PDF mensual…");

        Task<Path> task = new Task<>() {
            @Override protected Path call() {
                return reporteService.generarReporteMensual(LocalDate.now().withDayOfMonth(1));
            }
        };
        task.setOnSucceeded(ev -> {
            Path pdf = task.getValue();
            setBusy(false, "PDF generado: " + pdf.toString());
            info("PDF generado en: " + pdf.toAbsolutePath());
            btnPdfMensual.setDisable(false);
        });
        task.setOnFailed(ev -> {
            setBusy(false, "Error al generar PDF.");
            alerta("Error al generar PDF: " + task.getException().getMessage());
            btnPdfMensual.setDisable(false);
        });
        new Thread(task, "PDF-Mensual-Task").start();
    }

    // === Métodos auxiliares UI ===
    private void refrescarStockReal() {
        Producto p = cmbProducto.getValue();
        if (p != null) {
            double s = invService.saldo(p.getId());
            int entero = (int) Math.round(s);
            lblStock.setText("Stock real: " + entero);
            pulseStockBadge(); // efecto visual (ya no rompe estilos)
        } else {
            lblStock.setText("Stock real: -");
        }
    }

    private void refrescarResumen() {
        Producto p = cmbProducto.getValue();
        if (p == null) {
            lblResumenDia.setText("Selecciona un producto.");
            return;
        }
        Map<String, Double> r = movRepo.resumenDelDia(p.getId(), LocalDate.now());
        double prod = r.getOrDefault("PRODUCCION", 0.0);
        double ing  = r.getOrDefault("INGRESO",    0.0);
        double cons = r.getOrDefault("CONSUMO",    0.0);
        double desp = r.getOrDefault("DESPACHO",   0.0);
        double aj   = r.getOrDefault("AJUSTE",     0.0);
        lblResumenDia.setText("Hoy - Producción: " + (int)prod +
                " | Ingresos: " + (int)ing +
                " | Consumos: " + (int)cons +
                " | Despachos: " + (int)desp +
                " | Ajustes: " + (int)aj);
    }

    private void refrescarRecientes() {
        Producto p = cmbProducto.getValue();
        recientes.clear();
        if (p == null) return;
        movRepo.ultimosMovimientos(p.getId(), 20).forEach(m -> {
            String fecha = String.valueOf(m.get("fecha_hora"));
            String tipo  = String.valueOf(m.get("tipo"));
            String cant  = String.valueOf(((Double)m.get("cantidad")).intValue());
            recientes.add(new MovimientoRow(fecha, tipo, cant));
        });
    }

    private void setStatus(String msg) { statusBar.setText(msg); }
    private void setBusy(boolean busy, String msg) { piTrabajo.setVisible(busy); setStatus(msg); }
    private void alerta(String m) { new Alert(Alert.AlertType.WARNING, m).showAndWait(); }
    private void info(String m) { new Alert(Alert.AlertType.INFORMATION, m).showAndWait(); }

    /** 🔸 Pulse cálido al actualizar stock (preserva estilos y restaura al final) */
    private void pulseStockBadge() {
        String original = lblStock.getStyle(); // guardamos TODO el estilo original
        String step1 = "-fx-background-color: #ffe7c2;";
        String step2 = "-fx-background-color: #fff1db;";
        String base  = "-fx-background-color: #fff4e5;";

        Timeline tl = new Timeline(
            new KeyFrame(Duration.ZERO,            e -> lblStock.setStyle(original + "; " + base)),
            new KeyFrame(Duration.millis(120),     e -> lblStock.setStyle(original + "; " + step1)),
            new KeyFrame(Duration.millis(240),     e -> lblStock.setStyle(original + "; " + step2)),
            new KeyFrame(Duration.millis(360),     e -> lblStock.setStyle(original + "; " + base)),
            new KeyFrame(Duration.millis(520),     e -> lblStock.setStyle(original)) // restaurar
        );
        tl.setCycleCount(1);
        tl.play();
    }

    // DTO para tabla "Movimientos recientes" (sin observación)
    public static class MovimientoRow {
        private final String fecha, tipo, cantidad;
        public MovimientoRow(String fecha, String tipo, String cantidad) {
            this.fecha = fecha; this.tipo = tipo; this.cantidad = cantidad;
        }
        public String getFecha() { return fecha; }
        public String getTipo() { return tipo; }
        public String getCantidad() { return cantidad; }
    }
}
