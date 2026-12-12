package com.salgaderia.app.controller;

import com.salgaderia.app.util.MySqlConfig;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Controller do Assistente de Configuração MySQL.
 * Gerencia o fluxo de duas telas: configurar conexão existente ou instalar/iniciar MySQL.
 */
public class MySqlAssistantController {

    // ==================== TELA BOAS-VINDAS ====================
    @FXML private VBox telaBoasVindas;
    @FXML private Button btnJaTenho;
    @FXML private Button btnNaoTenho;

    // ==================== TELA CONFIGURAÇÃO ====================
    @FXML private VBox telaConfiguracao;
    @FXML private Button btnVoltarConfig;
    @FXML private TextField txtHost;
    @FXML private TextField txtPorta;
    @FXML private TextField txtUsuario;
    @FXML private PasswordField txtSenha;
    @FXML private TextField txtBanco;
    @FXML private Label lblStatusConexao;
    @FXML private Button btnTestarConexao;
    @FXML private Button btnTestarESalvar;

    // ==================== TELA INSTALAÇÃO ====================
    @FXML private VBox telaInstalacao;
    @FXML private Button btnVoltarInstalacao;
    @FXML private Label lblSistemaDetectado;
    @FXML private Label lblVersaoMySQL;
    @FXML private Button btnTentarIniciar;
    @FXML private Button btnInstalarMySQL;
    @FXML private TextArea txtLog;
    @FXML private Button btnTestarNovamente;

    // ==================== ESTADO ====================
    private Stage stage;
    private Runnable onSucesso;
    private final AtomicReference<Properties> ultimaConfigTestada = new AtomicReference<>();

    // ==================== INICIALIZAÇÃO ====================
    @FXML
    public void initialize() {
        // Valores padrão
        txtHost.setText("localhost");
        txtPorta.setText("3306");
        txtUsuario.setText("root");
        txtBanco.setText("salgaderia_db");

        // Detectar SO na tela de instalação
        detectarSistemaOperacional();

        // Listeners para validação
        txtHost.textProperty().addListener((obs, old, val) -> validarCamposConfiguracao());
        txtPorta.textProperty().addListener((obs, old, val) -> validarCamposConfiguracao());
        txtUsuario.textProperty().addListener((obs, old, val) -> validarCamposConfiguracao());
        txtBanco.textProperty().addListener((obs, old, val) -> validarCamposConfiguracao());

        validarCamposConfiguracao();
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    public void setOnSucesso(Runnable onSucesso) {
        this.onSucesso = onSucesso;
    }

    // ==================== NAVEGAÇÃO ENTRE TELAS ====================
    @FXML
    private void mostrarBoasVindas() {
        trocarTela(telaBoasVindas);
        limparStatusConfiguracao();
    }

    @FXML
    private void mostrarConfiguracaoConexao() {
        trocarTela(telaConfiguracao);
        // Tentar preencher com configuração existente
        Properties configExistente = MySqlConfig.carregar();
        if (configExistente != null) {
            preencherCampos(configExistente);
        }
    }

    @FXML
    private void mostrarAvancado() {
        mostrarConfiguracaoConexao();
    }

    @FXML
    private void mostrarInstalacao() {
        trocarTela(telaInstalacao);
        btnTestarNovamente.setDisable(true);
        txtLog.clear();
        adicionarLog("Sistema detectado: " + System.getProperty("os.name") + " " + System.getProperty("os.version"));
        adicionarLog("Aguardando ação do usuário...");
    }

    private void trocarTela(VBox telaAlvo) {
        telaBoasVindas.setVisible(false);
        telaBoasVindas.setManaged(false);
        telaConfiguracao.setVisible(false);
        telaConfiguracao.setManaged(false);
        telaInstalacao.setVisible(false);
        telaInstalacao.setManaged(false);

        telaAlvo.setVisible(true);
        telaAlvo.setManaged(true);
    }

    // ==================== TELA CONFIGURAÇÃO ====================
    private void validarCamposConfiguracao() {
        boolean valido = !txtHost.getText().isBlank()
                && !txtPorta.getText().isBlank()
                && !txtUsuario.getText().isBlank()
                && !txtBanco.getText().isBlank();

        btnTestarConexao.setDisable(!valido);
        btnTestarESalvar.setDisable(!valido);
    }

    private void preencherCampos(Properties props) {
        String url = props.getProperty("url", "");
        // Extrair host, porta, banco da URL jdbc:mysql://host:port/db
        try {
            if (url.startsWith("jdbc:mysql://")) {
                String autoridade = url.substring("jdbc:mysql://".length());
                int idxBanco = autoridade.indexOf('/');
                String hostPorta = idxBanco > 0 ? autoridade.substring(0, idxBanco) : autoridade;
                String banco = idxBanco > 0 ? autoridade.substring(idxBanco + 1).split("\\?", 2)[0] : "salgaderia_db";

                int idxPorta = hostPorta.lastIndexOf(':');
                if (idxPorta > 0) {
                    txtHost.setText(hostPorta.substring(0, idxPorta));
                    txtPorta.setText(hostPorta.substring(idxPorta + 1));
                } else {
                    txtHost.setText(hostPorta);
                    txtPorta.setText("3306");
                }
                txtBanco.setText(banco);
            }
        } catch (Exception ignored) { }

        txtUsuario.setText(props.getProperty("user", "root"));
        // Não preencher senha por segurança
    }

    @FXML
    private void testarConexao() {
        executarTesteConexao(false);
    }

    @FXML
    private void testarESalvar() {
        executarTesteConexao(true);
    }

    private void executarTesteConexao(boolean salvarSeOk) {
        String host = txtHost.getText().trim();
        String portaStr = txtPorta.getText().trim();
        String usuario = txtUsuario.getText().trim();
        String senha = txtSenha.getText();
        String banco = txtBanco.getText().trim();

        int porta;
        try {
            porta = Integer.parseInt(portaStr);
        } catch (NumberFormatException e) {
            mostrarStatus("Porta inválida", true);
            return;
        }

        Properties props = new Properties();
        props.setProperty("url", "jdbc:mysql://" + host + ":" + porta + "/" + banco);
        props.setProperty("user", usuario);
        if (senha != null && !senha.isBlank()) {
            props.setProperty("password", senha);
        }

        btnTestarConexao.setDisable(true);
        btnTestarESalvar.setDisable(true);
        mostrarStatus("Testando conexão...", false);

        Task<Boolean> tarefa = new Task<>() {
            @Override
            protected Boolean call() throws Exception {
                MySqlConfig.verificarConexao(props);
                return true;
            }
        };

        tarefa.setOnSucceeded(e -> {
            boolean ok = tarefa.getValue();
            if (ok) {
                ultimaConfigTestada.set(props);
                mostrarStatus("✅ Conexão bem-sucedida!", false);
                if (salvarSeOk) {
                    try {
                        MySqlConfig.salvar(host, porta, usuario, senha, banco);
                        mostrarStatus("✅ Conexão bem-sucedida! Configuração salva em ~/.ui-kfomi/db.properties", false);
                        finalizarComSucesso();
                    } catch (IOException ex) {
                        mostrarStatus("⚠️ Conexão OK, mas falha ao salvar: " + ex.getMessage(), true);
                    }
                }
            } else {
                mostrarStatus("❌ Falha na conexão. Verifique host, porta, usuário e senha.", true);
            }
            btnTestarConexao.setDisable(false);
            btnTestarESalvar.setDisable(false);
        });

        tarefa.setOnFailed(e -> {
            Throwable ex = tarefa.getException();
            mostrarStatus("❌ Erro ao testar: " + (ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName()), true);
            btnTestarConexao.setDisable(false);
            btnTestarESalvar.setDisable(false);
        });

        new Thread(tarefa, "teste-conexao-mysql").start();
    }

    private void mostrarStatus(String mensagem, boolean erro) {
        lblStatusConexao.setText(mensagem);
        lblStatusConexao.getStyleClass().removeAll("sucesso", "erro", "aviso");
        lblStatusConexao.getStyleClass().add(erro ? "erro" : "sucesso");
        lblStatusConexao.setVisible(true);
        lblStatusConexao.setManaged(true);
    }

    private void limparStatusConfiguracao() {
        lblStatusConexao.setVisible(false);
        lblStatusConexao.setManaged(false);
        lblStatusConexao.setText("");
    }

    // ==================== TELA INSTALAÇÃO ====================
    private void detectarSistemaOperacional() {
        String osName = System.getProperty("os.name").toLowerCase();
        String osVersion = System.getProperty("os.version");
        String arquitetura = System.getProperty("os.arch");

        StringBuilder info = new StringBuilder();
        if (osName.contains("linux")) {
            info.append("Linux (");
            // Tentar detectar distribuição
            try {
                Process p = new ProcessBuilder("cat", "/etc/os-release").start();
                p.waitFor();
                String output = new String(p.getInputStream().readAllBytes());
                if (output.contains("UBUNTU") || output.contains("ubuntu")) info.append("Ubuntu");
                else if (output.contains("DEBIAN") || output.contains("debian")) info.append("Debian");
                else if (output.contains("FEDORA") || output.contains("fedora")) info.append("Fedora");
                else if (output.contains("ARCH") || output.contains("arch")) info.append("Arch");
                else info.append("Linux genérico");
            } catch (Exception ex) {
                info.append("Linux");
            }
            info.append(") ").append(arquitetura);
        } else if (osName.contains("windows")) {
            info.append("Windows ").append(osVersion).append(" (").append(arquitetura).append(")");
        } else if (osName.contains("mac")) {
            info.append("macOS ").append(osVersion).append(" (").append(arquitetura).append(")");
        } else {
            info.append(osName).append(" ").append(osVersion).append(" (").append(arquitetura).append(")");
        }

        lblSistemaDetectado.setText("Sistema detectado: " + info);
    }

    @FXML
    private void tentarIniciarServico() {
        String osName = System.getProperty("os.name").toLowerCase();
        adicionarLog("Tentando iniciar serviço MySQL...");

        btnTentarIniciar.setDisable(true);
        btnInstalarMySQL.setDisable(true);

        Task<String> tarefa = new Task<>() {
            @Override
            protected String call() throws Exception {
                if (osName.contains("linux")) {
                    return iniciarLinux();
                } else if (osName.contains("windows")) {
                    return iniciarWindows();
                } else if (osName.contains("mac")) {
                    return iniciarMac();
                } else {
                    return "Sistema operacional não suportado para inicialização automática.";
                }
            }
        };

        tarefa.setOnSucceeded(e -> {
            String resultado = tarefa.getValue();
            adicionarLog(resultado);
            btnTentarIniciar.setDisable(false);
            btnInstalarMySQL.setDisable(false);
            btnTestarNovamente.setDisable(false);
        });

        tarefa.setOnFailed(e -> {
            Throwable ex = tarefa.getException();
            adicionarLog("❌ Erro: " + (ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName()));
            btnTentarIniciar.setDisable(false);
            btnInstalarMySQL.setDisable(false);
            btnTestarNovamente.setDisable(false);
        });

        new Thread(tarefa, "iniciar-mysql-servico").start();
    }

    private String iniciarLinux() throws IOException, InterruptedException {
        // Tentar systemctl primeiro
        ProcessBuilder pb = new ProcessBuilder("systemctl", "start", "mysql");
        Process p = pb.start();
        int exit = p.waitFor();
        String output = new String(p.getInputStream().readAllBytes());
        String error = new String(p.getErrorStream().readAllBytes());

        if (exit == 0) {
            return "✅ Serviço MySQL iniciado via systemctl";
        }

        // Tentar service
        pb = new ProcessBuilder("service", "mysql", "start");
        p = pb.start();
        exit = p.waitFor();
        output = new String(p.getInputStream().readAllBytes());
        error = new String(p.getErrorStream().readAllBytes());

        if (exit == 0) {
            return "✅ Serviço MySQL iniciado via service";
        }

        // Tentar mysqld direto
        pb = new ProcessBuilder("which", "mysqld");
        p = pb.start();
        p.waitFor();
        if (p.exitValue() == 0) {
            return "⚠️ MySQL instalado mas serviço não iniciou. Tente: sudo systemctl enable --now mysql";
        }

        return "❌ MySQL não parece estar instalado. Use o botão 'Instalar MySQL' para ver instruções.";
    }

    private String iniciarWindows() throws IOException, InterruptedException {
        // Tentar net start
        ProcessBuilder pb = new ProcessBuilder("net", "start", "mysql");
        Process p = pb.start();
        int exit = p.waitFor();
        String output = new String(p.getInputStream().readAllBytes());
        String error = new String(p.getErrorStream().readAllBytes());

        if (exit == 0) {
            return "✅ Serviço MySQL iniciado via 'net start mysql'";
        }

        // Tentar sc start
        pb = new ProcessBuilder("sc", "start", "mysql");
        p = pb.start();
        exit = p.waitFor();

        if (exit == 0) {
            return "✅ Serviço MySQL iniciado via 'sc start mysql'";
        }

        // Verificar se está instalado
        pb = new ProcessBuilder("where", "mysqld");
        p = pb.start();
        p.waitFor();
        if (p.exitValue() == 0) {
            return "⚠️ MySQL instalado mas serviço não iniciou. Tente executar como Administrador: net start mysql";
        }

        return "❌ MySQL não parece estar instalado. Use o botão 'Instalar MySQL' para instalar via winget.";
    }

    private String iniciarMac() throws IOException, InterruptedException {
        // Tentar brew services
        ProcessBuilder pb = new ProcessBuilder("brew", "services", "start", "mysql");
        Process p = pb.start();
        int exit = p.waitFor();
        String output = new String(p.getInputStream().readAllBytes());

        if (exit == 0) {
            return "✅ Serviço MySQL iniciado via 'brew services start mysql'";
        }

        // Tentar mysql.server
        pb = new ProcessBuilder("mysql.server", "start");
        p = pb.start();
        exit = p.waitFor();

        if (exit == 0) {
            return "✅ Serviço MySQL iniciado via 'mysql.server start'";
        }

        // Verificar se está instalado
        pb = new ProcessBuilder("which", "mysqld");
        p = pb.start();
        p.waitFor();
        if (p.exitValue() == 0) {
            return "⚠️ MySQL instalado mas serviço não iniciou. Tente: brew services start mysql";
        }

        return "❌ MySQL não parece estar instalado. Use o botão 'Instalar MySQL' para instalar via Homebrew.";
    }

    @FXML
    private void abrirGuiaInstalacao() {
        String osName = System.getProperty("os.name").toLowerCase();
        String url;

        if (osName.contains("linux")) {
            url = "https://dev.mysql.com/downloads/mysql/";
            adicionarLog("📋 Linux: Use o gerenciador de pacotes da sua distribuição:");
            adicionarLog("   Ubuntu/Debian: sudo apt update && sudo apt install mysql-server");
            adicionarLog("   Fedora: sudo dnf install mysql-server");
            adicionarLog("   Arch: sudo pacman -S mysql");
            adicionarLog("   Ou baixe em: " + url);
        } else if (osName.contains("windows")) {
            url = "https://dev.mysql.com/downloads/installer/";
            adicionarLog("📋 Windows: Opções de instalação:");
            adicionarLog("   1. Winget (recomendado): winget install Oracle.MySQL");
            adicionarLog("   2. Chocolatey: choco install mysql");
            adicionarLog("   3. Instalador oficial: " + url);
            adicionarLog("   Após instalar, execute 'net start mysql' como Administrador");
        } else if (osName.contains("mac")) {
            url = "https://dev.mysql.com/downloads/mysql/";
            adicionarLog("📋 macOS: Opções de instalação:");
            adicionarLog("   1. Homebrew (recomendado): brew install mysql");
            adicionarLog("   2. Instalador DMG oficial: " + url);
            adicionarLog("   Após instalar: brew services start mysql");
        } else {
            url = "https://dev.mysql.com/downloads/mysql/";
            adicionarLog("📋 Baixe o MySQL para seu sistema em: " + url);
        }

        // Tentar abrir no navegador
        try {
            java.awt.Desktop.getDesktop().browse(java.net.URI.create(url));
            adicionarLog("🌐 Abrindo página de download no navegador...");
        } catch (Exception e) {
            adicionarLog("⚠️ Não foi possível abrir o navegador. Acesse manualmente: " + url);
        }
    }

    @FXML
    private void testarConexaoNovamente() {
        // Tentar carregar configuração salva ou usar padrões
        Properties config = MySqlConfig.carregar();
        if (config != null && MySqlConfig.temConfiguracaoValida(config)) {
            adicionarLog("🔄 Testando com configuração salva...");
            testarConexaoInstalacao(config);
        } else {
            adicionarLog("⚠️ Nenhuma configuração salva. Vá em 'Já tenho MySQL' para configurar.");
            btnTestarNovamente.setDisable(true);
        }
    }

    private void testarConexaoInstalacao(Properties props) {
        btnTestarNovamente.setDisable(true);
        adicionarLog("🔄 Testando conexão...");

        Task<Boolean> tarefa = new Task<>() {
            @Override
            protected Boolean call() throws Exception {
                MySqlConfig.verificarConexao(props);
                return true;
            }
        };

        tarefa.setOnSucceeded(e -> {
            boolean ok = tarefa.getValue();
            if (ok) {
                adicionarLog("✅ Conexão bem-sucedida! O MySQL está pronto.");
                try {
                    MySqlConfig.testarEInicializar(props);
                    adicionarLog("✅ Banco de dados inicializado com sucesso!");
                    finalizarComSucesso();
                } catch (Exception ex) {
                    adicionarLog("⚠️ Conexão OK, mas erro na inicialização: " + ex.getMessage());
                }
            } else {
                adicionarLog("❌ Falha na conexão. Verifique se o serviço MySQL está rodando.");
                btnTestarNovamente.setDisable(false);
            }
        });

        tarefa.setOnFailed(e -> {
            Throwable ex = tarefa.getException();
            adicionarLog("❌ Erro ao testar: " + (ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName()));
            btnTestarNovamente.setDisable(false);
        });

        new Thread(tarefa, "teste-conexao-pos-instalacao").start();
    }

    private void adicionarLog(String mensagem) {
        Platform.runLater(() -> {
            txtLog.appendText(mensagem + "\n");
            // Scroll para o final
            txtLog.setScrollTop(Double.MAX_VALUE);
        });
    }

    private void finalizarComSucesso() {
        Platform.runLater(() -> {
            if (onSucesso != null) {
                onSucesso.run();
            }

        });
    }
}
