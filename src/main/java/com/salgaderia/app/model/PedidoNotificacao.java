package com.salgaderia.app.model;

/** Dados mínimos para o painel detectar novos pedidos sem carregar itens e endereços. */
public record PedidoNotificacao(long id, String cliente, boolean pixDemonstracao, boolean pixReal) { }
