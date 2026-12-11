package com.salgaderia.app.util;

import java.sql.DriverManager;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "SALGADERIA_TESTE_MYSQL", matches = "true")
class DatabaseInicialSeedIntegracaoTest {
    @Test void seedEmBancoTemporarioEhIdempotente() throws Exception {
        var config = DatabaseInitializer.carregarConfiguracao(getClass().getClassLoader());
        String servidor = DatabaseInitializer.urlServidor(config.getProperty("url"));
        String nome = "uikfomi_test_" + UUID.randomUUID().toString().replace("-", "");
        try (var conexao = DriverManager.getConnection(servidor, config.getProperty("user", ""),
                config.getProperty("password", ""))) {
            try {
                DatabaseInitializer.inicializarBanco(config, nome);
                DatabaseInitializer.inicializarBanco(config, nome);
                conexao.setCatalog(nome);
                try (var sql = conexao.createStatement()) {
                DatabaseInitializer.criarTabelasEColunas(conexao);
                DatabaseInitializer.criarTabelasEColunas(conexao);
                try (var rs = sql.executeQuery("SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE() AND TABLE_TYPE='BASE TABLE'")) {
                    assertTrue(rs.next()); assertEquals(26, rs.getInt(1));
                }
                DatabaseInitializer.adicionarColunaAusente(conexao, "produtos", "teste_migracao", "INT NULL");
                DatabaseInitializer.adicionarColunaAusente(conexao, "produtos", "teste_migracao", "INT NULL");
                try (var rs = sql.executeQuery("SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='produtos' AND COLUMN_NAME='teste_migracao'")) {
                    assertTrue(rs.next()); assertEquals(1, rs.getInt(1));
                }
                try (var rs = sql.executeQuery("SELECT senha FROM usuarios WHERE login='admin'")) {
                    assertTrue(rs.next()); assertTrue(Senhas.verificar("admin123", rs.getString(1)));
                }
                try (var rs = sql.executeQuery("SELECT (SELECT COUNT(*) FROM usuarios),(SELECT COUNT(*) FROM bairros_entrega),(SELECT COUNT(*) FROM produtos),(SELECT COUNT(*) FROM produto_opcionais)")) {
                    assertTrue(rs.next());
                    assertEquals(2, rs.getInt(1)); assertEquals(4, rs.getInt(2));
                    assertEquals(6, rs.getInt(3)); assertEquals(6, rs.getInt(4));
                }
                sql.executeUpdate("DELETE FROM produtos WHERE nome='Coxinha Dourada'");
                DatabaseInitializer.inicializarBanco(config, nome);
                try (var rs = sql.executeQuery("SELECT COUNT(*) FROM produtos")) {
                    assertTrue(rs.next());
                    assertEquals(5, rs.getInt(1), "A carga inicial não deve recriar produto apagado");
                }
                }
            } finally {
                conexao.setAutoCommit(true);
                conexao.setCatalog("information_schema");
                try (var limpeza = conexao.createStatement()) {
                    limpeza.execute("DROP DATABASE `" + nome + "`");
                }
            }
        }
    }
}
