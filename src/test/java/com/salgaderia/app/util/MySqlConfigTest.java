package com.salgaderia.app.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class MySqlConfigTest {

    @TempDir
    Path tempDir;

    @Test
    void salvarECarregarConfiguracaoArquivoUsuario() throws IOException {
        Path configFile = tempDir.resolve("db.properties");

        // Salvar configuração usando método de teste
        MySqlConfig.salvar(configFile, "localhost", 3306, "root", "senha123", "salgaderia_db");

        // Verificar se arquivo foi criado
        assertTrue(Files.exists(configFile));

        // Carregar e verificar
        Properties props = MySqlConfig.carregarArquivoUsuarioParaTeste(configFile);
        assertNotNull(props);
        assertEquals("jdbc:mysql://localhost:3306/salgaderia_db", props.getProperty("url"));
        assertEquals("root", props.getProperty("user"));
        assertEquals("senha123", props.getProperty("password"));
    }

    @Test
    void salvarSemSenha() throws IOException {
        Path configFile = tempDir.resolve("db.properties");

        MySqlConfig.salvar(configFile, "192.168.1.100", 3307, "admin", "", "meu_banco");

        Properties props = MySqlConfig.carregarArquivoUsuarioParaTeste(configFile);
        assertNotNull(props);
        assertEquals("jdbc:mysql://192.168.1.100:3307/meu_banco", props.getProperty("url"));
        assertEquals("admin", props.getProperty("user"));
        assertNull(props.getProperty("password")); // senha vazia não deve ser salva
    }

    @Test
    void testarConexaoComPropriedadesInvalidas() {
        Properties props = new Properties();
        assertFalse(MySqlConfig.testarConexao(props));

        props.setProperty("url", "jdbc:mysql://localhost:3306/test");
        assertFalse(MySqlConfig.testarConexao(props)); // sem usuário

        props.setProperty("user", "root");
        assertFalse(MySqlConfig.testarConexao(props)); // servidor inexistente
    }

    @Test
    void temConfiguracaoValida() {
        Properties props = new Properties();
        assertFalse(MySqlConfig.temConfiguracaoValida(props));

        props.setProperty("url", "");
        assertFalse(MySqlConfig.temConfiguracaoValida(props));

        props.setProperty("url", "jdbc:mysql://localhost:3306/db");
        assertFalse(MySqlConfig.temConfiguracaoValida(props)); // sem user

        props.setProperty("user", "root");
        assertTrue(MySqlConfig.temConfiguracaoValida(props));
    }

    @Test
    void urlParametrosENomeBanco() {
        String url = "jdbc:mysql://localhost:3306/meu_banco?useSSL=true";
        assertEquals("jdbc:mysql://localhost:3306/meu_banco?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Fortaleza&characterEncoding=UTF-8", MySqlConfig.urlComParametros(url));
        Properties props = new Properties();
        props.setProperty("url", url);
        assertEquals("meu_banco", MySqlConfig.nomeBanco(props));
        props.setProperty("url", "jdbc:mysql://localhost:3306/banco-invalido");
        assertThrows(IllegalArgumentException.class, () -> MySqlConfig.nomeBanco(props));
    }

    @Test
    void driverMysqlDisponivel() throws Exception {
        assertNotNull(Class.forName("com.mysql.cj.jdbc.Driver"));
    }

    @Test
    void caminhoConfigUsuario() {
        Path path = MySqlConfig.caminhoConfigUsuario();
        assertTrue(path.toString().endsWith(".ui-kfomi/db.properties"));
        assertTrue(path.isAbsolute());
    }
}