package com.salgaderia.app;

import com.salgaderia.app.util.ConnectionFactory;
import com.salgaderia.app.util.Navegacao;
import com.salgaderia.app.util.DatabaseInitializer;
import java.io.IOException;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class Main extends Application {
    @Override
    public void start(Stage stage) {
        stage.setTitle("Ui K'Fomi — Salgaderia & Delivery");
        mostrarCarregamento(stage);

        Task<Void> inicializacao = new Task<>() {
            @Override protected Void call() throws Exception {
                DatabaseInitializer.inicializar();
                return null;
            }
        };
        inicializacao.setOnSucceeded(e -> abrirLogin(stage));
        inicializacao.setOnFailed(e -> falhar(stage, inicializacao.getException()));
        Thread thread = new Thread(inicializacao, "inicializacao-banco");
        thread.setDaemon(true);
        thread.start();
    }

    private static void mostrarCarregamento(Stage stage) {
        Label titulo = new Label("Ui K'Fomi");
        titulo.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #3E2723;");
        Label mensagem = new Label("Preparando o banco de dados...");
        VBox raiz = new VBox(14, titulo, new ProgressIndicator(), mensagem);
        raiz.setAlignment(Pos.CENTER);
        raiz.setStyle("-fx-background-color: #FDFBF7; -fx-padding: 32;");
        stage.setScene(new Scene(raiz, 420, 240));
        stage.show();
    }

    private static void abrirLogin(Stage stage) {
        try {
            Navegacao.abrirLogin(stage);
            stage.setMinWidth(800);
            stage.setMinHeight(600);
            stage.sizeToScene();
            stage.centerOnScreen();
        } catch (IOException erro) {
            falhar(stage, erro);
        }
    }

    private static void falhar(Stage stage, Throwable erro) {
        System.getLogger(Main.class.getName()).log(System.Logger.Level.ERROR, "Falha ao inicializar o banco de dados", erro);
        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.initOwner(stage);
        alerta.setTitle("Não foi possível iniciar");
        alerta.setHeaderText("Falha ao preparar o banco de dados");
        alerta.setContentText("Verifique se o MySQL está em execução e se as credenciais de database.local.properties estão corretas."
                + (erro.getMessage() == null ? "" : "\n\nDetalhe: " + erro.getMessage()));
        alerta.showAndWait();
        Platform.exit();
    }

    @Override
    public void stop() {
        ConnectionFactory.fechar();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
