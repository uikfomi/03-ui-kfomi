package com.salgaderia.app.model;

/** Avaliação pública sem dados pessoais do cliente. */
public record ComentarioProduto(int nota, String comentario, String resposta, String fotoUrl) { }
