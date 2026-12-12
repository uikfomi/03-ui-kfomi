package com.salgaderia.app.util;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.math.BigDecimal;
import java.util.Properties;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/** Cria o schema consolidado e dados de desenvolvimento quando necessário. */
public final class DatabaseInitializer {
    static final String PARAMETROS =
            "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Fortaleza&characterEncoding=UTF-8";

    private DatabaseInitializer() { }

    public static void inicializar() throws IOException, SQLException {
        Properties config = carregarConfiguracao(DatabaseInitializer.class.getClassLoader());
        URI url = URI.create(config.getProperty("url").substring("jdbc:".length()));
        if (!"/salgaderia_db".equals(url.getPath())) {
            throw new IllegalArgumentException("A URL configurada deve apontar para salgaderia_db");
        }
        inicializarBanco(config, "salgaderia_db");
    }

    public static void inicializarBanco(Properties config, String banco) throws SQLException, IOException {
        if (!banco.matches("[a-zA-Z0-9_]{1,64}")) throw new IllegalArgumentException("Nome de banco inválido");
        String url = urlServidor(config.getProperty("url"));
        try (Connection conexao = DriverManager.getConnection(url, config.getProperty("user", ""),
                config.getProperty("password", ""))) {
            String nomeLock = "uikfomi_" + banco;
            try (var lock = conexao.prepareStatement("SELECT GET_LOCK(?, 30)")) {
                lock.setString(1, nomeLock);
                try (var resultado = lock.executeQuery()) {
                    if (!resultado.next() || resultado.getInt(1) != 1)
                        throw new SQLException("Não foi possível obter o bloqueio do inicializador");
                }
            }
            try {
                try (var comando = conexao.createStatement()) {
                    comando.execute("CREATE DATABASE IF NOT EXISTS `" + banco + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
                }
                conexao.setCatalog(banco);
                criarTabelasEColunas(conexao);
                conexao.setAutoCommit(false);
                try {
                    popularConfiguracoes(conexao);
                    popularDadosIniciais(conexao);
                    conexao.commit();
                } catch (SQLException | RuntimeException erro) {
                    conexao.rollback();
                    throw erro;
                }
            } finally {
                try (var liberar = conexao.prepareStatement("SELECT RELEASE_LOCK(?)")) {
                    liberar.setString(1, nomeLock);
                    liberar.execute();
                }
            }
        }
    }

    private static void popularConfiguracoes(Connection conexao) throws SQLException {
        try (var sql = conexao.createStatement()) {
            if (tabelaVazia(conexao, "configuracao_loja"))
                sql.executeUpdate("INSERT INTO configuracao_loja(id) VALUES (1)");
            if (tabelaVazia(conexao, "planos_assinatura"))
                sql.executeUpdate("INSERT INTO planos_assinatura(nome,descricao,mensalidade,desconto_percentual,ativo) VALUES ('Clube VIP Ui K''Fomi','Plano pré-pago mensal com frete grátis e 15% OFF nos itens elegíveis.',99.90,15.00,TRUE)");
            if (tabelaVazia(conexao, "conquistas"))
                sql.executeUpdate("INSERT INTO conquistas(codigo,nome,descricao) VALUES ('PRIMEIRO_PEDIDO','Primeiro Pedido','Concluiu o primeiro pedido.'),('REI_DO_CENTO','Rei do Cento','Recebeu um pedido com pelo menos 100 salgados elegíveis.'),('CLIENTE_FIEL','Cliente Fiel','Recebeu pelo menos três pedidos.')");
            if (tabelaVazia(conexao, "cupons"))
                sql.executeUpdate("INSERT INTO cupons(codigo,percentual,valor_minimo,ativo) VALUES ('UIKFOMI10',10.00,0.00,TRUE),('FESTA15',15.00,80.00,TRUE),('BEMVINDO10',10.00,0.00,TRUE),('IFCE15',15.00,25.00,TRUE)");
            if (tabelaVazia(conexao, "comandas_mesa"))
                sql.executeUpdate("INSERT INTO comandas_mesa(numero,nome) VALUES (1,'Mesa 01'),(2,'Mesa 02'),(3,'Mesa 03'),(4,'Mesa 04'),(5,'Mesa 05'),(6,'Mesa 06'),(7,'Mesa 07'),(8,'Mesa 08'),(9,'Mesa 09'),(10,'Mesa 10')");
        }
    }
    static Properties carregarConfiguracao(ClassLoader loader) throws IOException {
        InputStream local = loader.getResourceAsStream("database.local.properties");
        try (InputStream arquivo = local != null ? local : loader.getResourceAsStream("database.properties")) {
            if (arquivo == null) throw new IOException("Configuração do banco não encontrada");
            Properties propriedades = new Properties();
            propriedades.load(arquivo);
            return propriedades;
        }
    }

    static String urlServidor(String url) {
        if (url == null || !url.startsWith("jdbc:mysql://"))
            throw new IllegalArgumentException("Informe uma URL JDBC MySQL válida");
        URI uri;
        try {
            uri = URI.create(url.substring("jdbc:".length()));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Informe uma URL JDBC MySQL válida", e);
        }
        if (uri.getHost() == null || uri.getRawUserInfo() != null)
            throw new IllegalArgumentException("Informe um único servidor MySQL válido");
        return "jdbc:mysql://" + uri.getRawAuthority() + "/" + PARAMETROS;
    }

    /** Aplica o schema consolidado extraído de SHOW CREATE TABLE ao banco selecionado. */
    static void criarTabelasEColunas(Connection conexao) throws SQLException, IOException {
        String schema;
        try (var arquivo = DatabaseInitializer.class.getResourceAsStream("/database/schema-v2.sql")) {
            if (arquivo == null) throw new IOException("Schema consolidado não encontrado");
            schema = new String(arquivo.readAllBytes(), StandardCharsets.UTF_8);
        }
        var cabecalho = Pattern.compile("^([a-z_]+)\\R(CREATE TABLE IF NOT EXISTS `\\1` \\([\\s\\S]+);\\s*$");
        var coluna = Pattern.compile("^\\s*`([a-zA-Z0-9_]+)`\\s+(.+?),?\\s*$");
        int verificacao;
        try (var consulta = conexao.createStatement(); var rs = consulta.executeQuery("SELECT @@FOREIGN_KEY_CHECKS")) {
            if (!rs.next()) throw new SQLException("Não foi possível consultar FOREIGN_KEY_CHECKS");
            verificacao = rs.getInt(1);
        }
        try (var comando = conexao.createStatement()) {
            comando.execute("SET FOREIGN_KEY_CHECKS=0");
            for (String bloco : schema.split("(?m)^-- @table ")) {
                if (bloco.isBlank()) continue;
                var match = cabecalho.matcher(bloco.strip());
                if (!match.matches()) throw new IOException("Definição de tabela inválida no schema consolidado");
                String tabela = match.group(1);
                String ddl = match.group(2);
                comando.execute(ddl);
                for (String linha : ddl.split("\\R")) {
                    var campo = coluna.matcher(linha);
                    if (campo.matches()) {
                        String definicao = campo.group(2);
                        if (definicao.endsWith(",")) definicao = definicao.substring(0, definicao.length() - 1);
                        adicionarColunaAusente(conexao, tabela, campo.group(1), definicao);
                    }
                }
            }
        } finally {
            try (var restaurar = conexao.createStatement()) {
                restaurar.execute("SET FOREIGN_KEY_CHECKS=" + verificacao);
            }
        }
    }

    /**
     * Adiciona uma coluna declarada pela aplicação quando ela ainda não existe.
     * Os parâmetros são descrições internas do schema, nunca entrada do usuário.
     */
    static void adicionarColunaAusente(Connection conexao, String tabela, String coluna, String definicao)
            throws SQLException {
        if (!tabela.matches("[A-Za-z0-9_]+") || !coluna.matches("[A-Za-z0-9_]+")
                || definicao == null || definicao.isBlank()) {
            throw new IllegalArgumentException("Definição de coluna inválida");
        }
        String schema = conexao.getCatalog();
        if (schema == null || schema.isBlank()) throw new SQLException("Banco de dados não selecionado");
        try (var consulta = conexao.prepareStatement("""
                SELECT 1 FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ? AND COLUMN_NAME = ?
                """)) {
            consulta.setString(1, schema);
            consulta.setString(2, tabela);
            consulta.setString(3, coluna);
            try (var resultado = consulta.executeQuery()) {
                if (resultado.next()) return;
            }
        }
        try (var comando = conexao.createStatement()) {
            comando.execute("ALTER TABLE `" + tabela + "` ADD COLUMN `" + coluna + "` " + definicao);
        }
    }

    /**
     * Dados de demonstração, para uso somente após a conclusão do schema.
     * O chamador é responsável pela transação e pelo isolamento concorrente.
     */
    static void popularDadosIniciais(Connection conexao) throws SQLException {
        if (tabelaVazia(conexao, "usuarios")) {
            long clienteId;
            try (var ps = conexao.prepareStatement(
                    "INSERT INTO contatos(tipo,nome,email) VALUES ('CLIENTE',?,?)", Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, "cliente");
                ps.setString(2, "cliente@uikfomi.com");
                ps.executeUpdate();
                try (var ids = ps.getGeneratedKeys()) {
                    if (!ids.next()) throw new SQLException("Contato inicial não retornou ID");
                    clienteId = ids.getLong(1);
                }
            }
            try (var ps = conexao.prepareStatement(
                    "INSERT INTO usuarios(nome,login,senha,perfil,ativo,cliente_id,email) VALUES (?,?,?,?,TRUE,?,?)")) {
                ps.setString(1, "Administrador");
                ps.setString(2, "admin");
                ps.setString(3, Senhas.gerarBCrypt("admin123"));
                ps.setString(4, "ADMIN");
                ps.setNull(5, java.sql.Types.BIGINT);
                ps.setNull(6, java.sql.Types.VARCHAR);
                ps.executeUpdate();
                ps.setString(1, "cliente");
                ps.setString(2, "cliente@uikfomi.com");
                ps.setString(3, Senhas.gerarBCrypt("cliente123"));
                ps.setString(4, "CLIENTE");
                ps.setLong(5, clienteId);
                ps.setString(6, "cliente@uikfomi.com");
                ps.executeUpdate();
            }
        }
        if (tabelaVazia(conexao, "bairros_entrega")) {
            try (var ps = conexao.prepareStatement(
                    "INSERT INTO bairros_entrega(nome,taxa_entrega,tempo_estimado_min,ativo) VALUES (?,?,?,TRUE)")) {
                String[] nomes = {"Novo Parque Iracema", "Centro", "Outrabanda", "Urucará"};
                String[] taxas = {"0.00", "3.00", "5.00", "7.00"};
                int[] prazos = {30, 25, 35, 45};
                for (int i = 0; i < nomes.length; i++) {
                    ps.setString(1, nomes[i]); ps.setBigDecimal(2, new BigDecimal(taxas[i]));
                    ps.setInt(3, prazos[i]); ps.addBatch();
                }
                ps.executeBatch();
            }
        }
        try (var corrigir = conexao.prepareStatement(
                "UPDATE produtos SET url_imagem=NULL WHERE nome=? AND LOWER(url_imagem) LIKE ?")) {
            corrigir.setString(1, "Pizza");
            corrigir.setString(2, "%leiah%");
            corrigir.executeUpdate();
        }
        // A carga inicial roda uma única vez. Sem a marca, produtos apagados pelo
        // administrador seriam recriados a cada reinicialização.
        if (!cardapioInicialAplicado(conexao)) {
            popularCardapio(conexao);
            marcarCardapioInicial(conexao);
        }
    }

    private static boolean cardapioInicialAplicado(Connection conexao) throws SQLException {
        try (var ps = conexao.prepareStatement(
                "SELECT cardapio_inicial_aplicado FROM configuracao_loja WHERE id=1");
             var resultado = ps.executeQuery()) {
            return resultado.next() && resultado.getBoolean(1);
        }
    }

    private static void marcarCardapioInicial(Connection conexao) throws SQLException {
        try (var ps = conexao.prepareStatement(
                "UPDATE configuracao_loja SET cardapio_inicial_aplicado=TRUE WHERE id=1")) {
            if (ps.executeUpdate() != 1) throw new SQLException("Configuração inicial não encontrada");
        }
    }

    private static boolean tabelaVazia(Connection conexao, String tabela) throws SQLException {
        // Nomes constantes, definidos exclusivamente neste código.
        try (var ps = conexao.prepareStatement("SELECT 1 FROM " + tabela + " LIMIT 1");
             var resultado = ps.executeQuery()) {
            return !resultado.next();
        }
    }

    private static void popularCardapio(Connection conexao) throws SQLException {
        String[][] produtos = {
                {"Salgados Fritos", "Coxinha Dourada", "coxinha.jpeg", "8.00", "Mais Pedido"},
                {"Salgados Fritos", "Pastel Crocante", "pastel.jpeg", "8.00", "Novidade"},
                {"Pizzas & Assados", "Fatia de Pizza Artesanal", "fatia-pizza.jpeg", "12.00", "Mais Pedido"},
                {"Pizzas & Assados", "Kalzone Recheado", "kalzone.jpeg", "18.00", "Novidade"},
                {"Combos & Encomendas", "Combo Estudante", "combo-estudante.jpg", "25.00", "Serve 2 pessoas"},
                {"Combos & Encomendas", "Cento de Salgados para Festa", "cento-festa.jpg", "100.00", "Serve 2 pessoas"}
        };
        try (var categoria = conexao.prepareStatement("INSERT IGNORE INTO categorias(nome) VALUES (?)");
             var inserir = conexao.prepareStatement("""
                     INSERT INTO produtos(categoria_id,nome,descricao,preco_venda,custo_producao,estoque_atual,estoque_minimo,url_imagem,etiqueta_destaque)
                     SELECT id,?,?,?,0,0,0,?,? FROM categorias WHERE nome=?
                     AND NOT EXISTS (SELECT 1 FROM produtos WHERE nome=?)
                     """, Statement.RETURN_GENERATED_KEYS);
             var opcional = conexao.prepareStatement("""
                     INSERT INTO produto_opcionais(produto_id,grupo_nome,nome,preco_adicional,gratis_ate_limite,maximo_escolhas)
                     VALUES (?,?,?,0,0,3)
                     """)) {
            for (String[] produto : produtos) {
                categoria.setString(1, produto[0]); categoria.executeUpdate();
                inserir.setString(1, produto[1]); inserir.setString(2, produto[1]);
                inserir.setBigDecimal(3, new BigDecimal(produto[3]));
                inserir.setString(4, "/images/produtos/" + produto[2]); inserir.setString(5, produto[4]);
                inserir.setString(6, produto[0]); inserir.setString(7, produto[1]);
                if (inserir.executeUpdate() == 0) continue;
                if ("Pizzas & Assados".equals(produto[0])) {
                    try (var ids = inserir.getGeneratedKeys()) {
                        if (!ids.next()) throw new SQLException("Produto inicial não retornou ID");
                        long id = ids.getLong(1);
                        for (String nome : new String[]{"Borda de Catupiry", "Borda de Cheddar", "Orégano/Molho Extra"}) {
                            opcional.setLong(1, id); opcional.setString(2, "Bordas e adicionais");
                            opcional.setString(3, nome); opcional.addBatch();
                        }
                        opcional.executeBatch();
                    }
                }
            }
        }
    }
}
