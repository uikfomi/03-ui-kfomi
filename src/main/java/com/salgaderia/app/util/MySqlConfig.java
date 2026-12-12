package com.salgaderia.app.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Utilitário para leitura e escrita da configuração MySQL em ~/.ui-kfomi/db.properties.
 * Ordem de prioridade para leitura:
 * 1. ~/.ui-kfomi/db.properties (configuração do usuário)
 * 2. Variáveis de ambiente (MYSQL_HOST, MYSQL_PORT, MYSQL_USER, MYSQL_PASSWORD, MYSQL_DATABASE)
 * 3. application.properties (recursos da aplicação)
 */
public final class MySqlConfig {
    private static final String CONFIG_DIR = ".ui-kfomi";
    private static final String CONFIG_FILE = "db.properties";
    private static final String ENV_HOST = "MYSQL_HOST";
    private static final String ENV_PORT = "MYSQL_PORT";
    private static final String ENV_USER = "MYSQL_USER";
    private static final String ENV_PASSWORD = "MYSQL_PASSWORD";
    private static final String ENV_DATABASE = "MYSQL_DATABASE";

    private MySqlConfig() { }

    /** Retorna o caminho do arquivo de configuração do usuário. */
    public static Path caminhoConfigUsuario() {
        String home = System.getProperty("user.home");
        return Paths.get(home, CONFIG_DIR, CONFIG_FILE);
    }

    /**
     * Carrega a configuração do MySQL seguindo a ordem de prioridade.
     * @return Properties com url, user, password ou null se não houver configuração
     */
    public static Properties carregar() {
        // 1. Tentar ~/.ui-kfomi/db.properties
        Properties props = carregarArquivoUsuario();
        if (props != null && temConfiguracaoValida(props)) {
            return props;
        }

        // 2. Tentar variáveis de ambiente
        props = carregarVariaveisAmbiente();
        if (props != null && temConfiguracaoValida(props)) {
            return props;
        }

        // 3. Tentar application.properties (recursos)
        props = carregarRecursosAplicacao();
        if (props != null && temConfiguracaoValida(props)) {
            return props;
        }

        return null;
    }

    private static Properties carregarArquivoUsuario() {
        Path path = caminhoConfigUsuario();
        if (!Files.exists(path)) {
            return null;
        }
        try (InputStream in = Files.newInputStream(path)) {
            Properties props = new Properties();
            props.load(in);
            return props;
        } catch (IOException e) {
            return null;
        }
    }

    private static Properties carregarVariaveisAmbiente() {
        String host = System.getenv(ENV_HOST);
        String port = System.getenv(ENV_PORT);
        String user = System.getenv(ENV_USER);
        String password = System.getenv(ENV_PASSWORD);
        String database = System.getenv(ENV_DATABASE);

        if (host == null || user == null) {
            return null;
        }

        Properties props = new Properties();
        int porta = port != null ? Integer.parseInt(port) : 3306;
        String db = database != null ? database : "salgaderia_db";
        props.setProperty("url", "jdbc:mysql://" + host + ":" + porta + "/" + db);
        props.setProperty("user", user);
        if (password != null) {
            props.setProperty("password", password);
        }
        return props;
    }

    private static Properties carregarRecursosAplicacao() {
        try (InputStream in = MySqlConfig.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (in == null) {
                return null;
            }
            Properties props = new Properties();
            props.load(in);
            // Converter para formato esperado se necessário
            String url = props.getProperty("spring.datasource.url") != null
                    ? props.getProperty("spring.datasource.url")
                    : props.getProperty("url");
            String user = props.getProperty("spring.datasource.username") != null
                    ? props.getProperty("spring.datasource.username")
                    : props.getProperty("user");
            String password = props.getProperty("spring.datasource.password") != null
                    ? props.getProperty("spring.datasource.password")
                    : props.getProperty("password");

            if (url != null && user != null) {
                Properties resultado = new Properties();
                resultado.setProperty("url", url);
                resultado.setProperty("user", user);
                if (password != null) {
                    resultado.setProperty("password", password);
                }
                return resultado;
            }
            return null;
        } catch (IOException e) {
            return null;
        }
    }

    public static boolean temConfiguracaoValida(Properties props) {
        return props != null
                && props.getProperty("url") != null && !props.getProperty("url").isBlank()
                && props.getProperty("user") != null && !props.getProperty("user").isBlank();
    }

    /**
     * Salva a configuração no arquivo do usuário ~/.ui-kfomi/db.properties.
     * Cria o diretório se não existir.
     */
    public static void salvar(String host, int port, String user, String password, String database) throws IOException {
        salvar(caminhoConfigUsuario(), host, port, user, password, database);
    }

    /**
     * Salva a configuração em um caminho específico (para testes).
     */
    static void salvar(Path arquivo, String host, int port, String user, String password, String database) throws IOException {
        Path dir = arquivo.getParent();
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
        }

        Properties props = new Properties();
        props.setProperty("url", "jdbc:mysql://" + host + ":" + port + "/" + database);
        props.setProperty("user", user);
        if (password != null && !password.isBlank()) {
            props.setProperty("password", password);
        }

        try (OutputStream out = Files.newOutputStream(arquivo)) {
            props.store(out, "Configuração MySQL - Ui K'Fomi");
        }
    }

    /**
     * Testa a conexão com o MySQL usando as propriedades fornecidas.
     * @return true se a conexão foi bem-sucedida
     */
    public static boolean testarConexao(Properties props) {
        if (props == null || !temConfiguracaoValida(props)) {
            return false;
        }
        try (var conexao = java.sql.DriverManager.getConnection(
                props.getProperty("url") + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Fortaleza",
                props.getProperty("user"),
                props.getProperty("password", ""))) {
            return conexao.isValid(5);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Testa a conexão e inicializa o banco se bem-sucedida.
     * @return true se conexão e inicialização funcionaram
     */
    public static boolean testarEInicializar(Properties props) throws Exception {
        if (!testarConexao(props)) {
            return false;
        }
        // Usar a lógica existente do DatabaseInitializer
        DatabaseInitializer.inicializarBanco(props, "salgaderia_db");
        return true;
    }

    /**
     * Carrega configuração de um arquivo específico (para testes).
     */
    static Properties carregarArquivoUsuarioParaTeste(Path arquivo) throws IOException {
        try (InputStream in = Files.newInputStream(arquivo)) {
            Properties props = new Properties();
            props.load(in);
            return props;
        }
    }
}