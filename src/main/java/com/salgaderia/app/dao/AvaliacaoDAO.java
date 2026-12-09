package com.salgaderia.app.dao;
import com.salgaderia.app.model.Avaliacao;
import com.salgaderia.app.model.AvaliacaoFoto;
import java.sql.*;
public interface AvaliacaoDAO {
    java.util.Map<Long,java.math.BigDecimal> mediasPorProduto(Connection c) throws SQLException;
    java.util.List<com.salgaderia.app.model.AvaliacaoResumo> listar(Connection c) throws SQLException;
    java.util.List<AvaliacaoFoto> fotosRecentes(Connection c) throws SQLException;
    default java.util.List<com.salgaderia.app.model.ComentarioProduto> comentariosDoProduto(Connection c,long produtoId) throws SQLException { return java.util.List.of(); }
    String bloquearFoto(Connection c,long id) throws SQLException;
    long inserir(Connection c,Avaliacao avaliacao) throws SQLException;
    boolean responder(Connection c,long id,String resposta) throws SQLException;
    boolean excluir(Connection c,long id) throws SQLException;
}
