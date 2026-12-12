package com.salgaderia.app;

import com.salgaderia.app.util.ConnectionFactory;
import com.salgaderia.app.util.Navegacao;
import com.salgaderia.app.util.DatabaseInitializer;
import com.salgaderia.app.util.MySqlConfig;
import com.salgaderia.app.controller.MySqlAssistantController;
import java.io.IOException;
import java.util.Properties;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Modality;

public class Main extends Application {
    @Override
    public void start(Stage stage) {
        stage.setTitle("Ui K'Fomi — Salgaderia & Delivery");

        // Primeiro, tentar carregar configuração e testar conexão
        Properties config = MySqlConfig.carregar();

        if (config != null && MySqlConfig.testarConexao(config)) {
            // Conexão OK, prosseguir direto para inicialização do banco
            inicializarBancoEAbrirLogin(stage, config);
        } else {
            // Conexão falhou ou não há config, mostrar assistente
            mostrarAssistenteMySQL(stage);
        }
    }

    private void inicializarBancoEAbrirLogin(Stage stage, Properties config) {
        mostrarCarregamento(stage);

        Task<Void> inicializacao = new Task<>() {
            @Override protected Void call() throws Exception {
                DatabaseInitializer.inicializarBanco(config, MySqlConfig.nomeBanco(config));
                return null;
            }
        };
        inicializacao.setOnSucceeded(e -> abrirLogin(stage));
        inicializacao.setOnFailed(e -> falhar(stage, inicializacao.getException()));
        Thread thread = new Thread(inicializacao, "inicializacao-banco");
        thread.setDaemon(true);
        thread.start();
    }

    private void mostrarAssistenteMySQL(Stage stage) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/mysql-assistant.fxml"));
            VBox raiz = loader.load();

            MySqlAssistantController controller = loader.getController();
            controller.setStage(stage);
            controller.setOnSucesso(() -> {
                // Recarregar configuração após sucesso do assistente
                Properties novaConfig = MySqlConfig.carregar();
                if (novaConfig != null) {
                    inicializarBancoEAbrirLogin(stage, novaConfig);
                } else {
                    // Fallback: tentar sem config (vai falhar com mensagem clara)
                    falhar(stage, new IOException("Configuração não encontrada após assistente"));
                }
            });

            Scene scene = new Scene(raiz, 640, 520);
            stage.setScene(scene);
            stage.setResizable(false);
            stage.centerOnScreen();
            stage.show();

        } catch (IOException e) {
            falhar(stage, e);
        }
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
        alerta.setContentText("Verifique se o MySQL está em execução e se as credenciais estão corretas."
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
