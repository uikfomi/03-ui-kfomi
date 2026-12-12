package com.salgaderia.app.controller;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "SALGADERIA_TESTE_JAVAFX", matches = "true")
class MySqlAssistantJavaFXTest {
    @BeforeAll
    static void iniciarJavaFX() throws Exception {
        CountDownLatch iniciado = new CountDownLatch(1);
        try {
            Platform.startup(() -> { Platform.setImplicitExit(false); iniciado.countDown(); });
        } catch (IllegalStateException jaIniciado) {
            Platform.runLater(iniciado::countDown);
        }
        assertTrue(iniciado.await(15, TimeUnit.SECONDS));
    }

    @Test
    void carregaAssistenteEVinculaBotoes() throws Exception {
        FutureTask<Void> teste = new FutureTask<>(() -> {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/mysql-assistant.fxml"));
            Parent raiz = loader.load();
            assertNotNull(raiz);
            var ns = loader.getNamespace();
            for (String id : new String[]{"btnJaTenho", "btnNaoTenho", "btnVoltarConfig",
                    "btnTestarConexao", "btnTestarESalvar", "btnVoltarInstalacao",
                    "btnTentarIniciar", "btnInstalarMySQL", "btnTestarNovamente"}) {
                assertNotNull(((Button) ns.get(id)).getOnAction(), id);
            }
            Button avancado = (Button) ((javafx.scene.layout.HBox) ns.get("rodapeAvancado"))
                    .getChildren().get(0);
            assertNotNull(avancado.getOnAction());
            avancado.fire();
            assertTrue(((VBox) ns.get("telaConfiguracao")).isVisible());
            ((TextField) ns.get("txtPorta")).setText("inválida");
            ((Button) ns.get("btnTestarConexao")).fire();
            assertEquals("Porta inválida", ((Label) ns.get("lblStatusConexao")).getText());
            ((Button) ns.get("btnVoltarConfig")).fire();
            assertTrue(((VBox) ns.get("telaBoasVindas")).isVisible());
            ((Button) ns.get("btnNaoTenho")).fire();
            assertTrue(((VBox) ns.get("telaInstalacao")).isVisible());
            ((Button) ns.get("btnVoltarInstalacao")).fire();
            assertTrue(((VBox) ns.get("telaBoasVindas")).isVisible());
            ((Button) ns.get("btnJaTenho")).fire();
            assertTrue(((VBox) ns.get("telaConfiguracao")).isVisible());
            return null;
        });
        Platform.runLater(teste);
        teste.get(20, TimeUnit.SECONDS);
    }
}
