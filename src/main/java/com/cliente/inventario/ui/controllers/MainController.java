package com.cliente.inventario.ui.controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import java.io.IOException;
import java.time.LocalDate;
import com.cliente.inventario.service.CierreService;
import com.cliente.inventario.service.ReporteService;

public class MainController {

    @FXML private StackPane content;

    private Node load(String fxml) {
        try {
            return FXMLLoader.load(getClass().getResource(fxml));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @FXML public void showOficina() { setContent(load("/fxml/oficina.fxml")); }
    @FXML public void showPlanta() { setContent(load("/fxml/planta.fxml")); }

    @FXML public void generarCierre() {
        // En un caso real: iterar por productos y generar
        new CierreService().generarCierreDiario(LocalDate.now(), 1);
    }

    @FXML public void reporteMensual() {
        new ReporteService().generarReporteMensual(LocalDate.now().withDayOfMonth(1));
    }

    private void setContent(Node n) {
        content.getChildren().setAll(n);
    }
}
