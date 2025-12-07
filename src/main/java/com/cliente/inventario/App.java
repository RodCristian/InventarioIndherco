package com.cliente.inventario;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

public class App extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        // 1) Splash 3 segundos
        Stage splashStage = buildSplashStage();
        splashStage.show();

        // 2) Cargar vista principal
        final Parent root = FXMLLoader.load(getClass().getResource("/fxml/inventario.fxml"));
        final Scene mainScene = new Scene(root);

        try {
            mainScene.getStylesheets().add(
                    getClass().getResource("/css/app.css").toExternalForm()
            );
        } catch (Exception ignored) {}

        // 3) Después de la espera, mostrar app PRINCIPAL
        PauseTransition wait = new PauseTransition(Duration.seconds(3));
        wait.setOnFinished(e -> {
            splashStage.close();

            // Icono
            try {
                Image appIcon = new Image(getClass().getResourceAsStream("/img/icono.png"));
                primaryStage.getIcons().add(appIcon);
            } catch (Exception ignored) {}

            primaryStage.setScene(mainScene);
            primaryStage.setTitle("Inventario");

            // 👉 Abrir en pantalla grande (maximizada)
            primaryStage.setMaximized(true);

            // Si algún día quieres forzar un mínimo, podrías usar:
            // primaryStage.setMinWidth(1150);
            // primaryStage.setMinHeight(720);

            primaryStage.show();
        });
        wait.playFromStart();
    }

    private Stage buildSplashStage() {
        ImageView logo = new ImageView();
        try {
            logo.setImage(new Image(getClass().getResourceAsStream("/img/splash.png")));
        } catch (Exception e) {
            try {
                logo.setImage(new Image(getClass().getResourceAsStream("/img/logo.png")));
            } catch (Exception ignored) {}
        }
        logo.setPreserveRatio(true);
        logo.setFitWidth(500);
        logo.setSmooth(true);

        StackPane root = new StackPane(logo);
        root.setAlignment(Pos.CENTER);
        root.setStyle("""
            -fx-background-color: rgba(255,255,255,0);
        """);

        Scene splashScene = new Scene(root, 720, 420, Color.TRANSPARENT);

        Stage splash = new Stage(StageStyle.TRANSPARENT);
        splash.setScene(splashScene);
        splash.setAlwaysOnTop(true);

        try {
            Image appIcon = new Image(getClass().getResourceAsStream("/img/logo.png"));
            splash.getIcons().add(appIcon);
        } catch (Exception ignored) {}

        splash.centerOnScreen();
        return splash;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
