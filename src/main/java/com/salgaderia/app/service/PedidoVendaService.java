package com.salgaderia.app.service;
import com.salgaderia.app.model.Pedido;
public interface PedidoVendaService {
    java.util.List<Pedido> listarDoCliente(com.salgaderia.app.model.UsuarioCliente usuario);
    java.util.List<com.salgaderia.app.model.PedidoFila> listarFila();
    /** Consulta leve usada pelo polling de notificações; não carrega itens nem endereços. */
    default java.util.List<com.salgaderia.app.model.PedidoNotificacao> listarPendentesParaNotificacao() {
        return listarFila().stream()
                .filter(p -> p.status()==com.salgaderia.app.model.enums.StatusPedido.PENDENTE)
                .filter(p -> p.statusPagamento()!=com.salgaderia.app.model.enums.StatusPagamento.AGUARDANDO_CARTAO)
                .map(p -> new com.salgaderia.app.model.PedidoNotificacao(p.id(),p.cliente(),p.pixDemonstracao(),p.pixReal()))
                .toList();
    }
    long finalizarPdv(Pedido pedido,com.salgaderia.app.model.enums.FormaPagamento forma,java.math.BigDecimal recebido);
    /** Compartilhado pelas vendas de PDV e vitrine; grava e baixa estoque atomicamente. */
    long finalizar(Pedido pedido);
    com.salgaderia.app.service.desconto.ResultadoDesconto simular(Pedido pedido, String codigo);
    long finalizar(Pedido pedido, String codigo, com.salgaderia.app.service.desconto.ResultadoDesconto esperado);
    long finalizarPdv(Pedido pedido, com.salgaderia.app.model.enums.FormaPagamento forma, java.math.BigDecimal recebido,
                      String codigo, com.salgaderia.app.service.desconto.ResultadoDesconto esperado);
    void transicionar(long pedidoId, com.salgaderia.app.model.enums.StatusPedido destino);
    String despachar(long pedidoId, long entregadorId);
    void confirmarCartaoApp(long pedidoId, com.salgaderia.app.model.UsuarioAdmin admin);
    void cancelarDoCliente(com.salgaderia.app.model.UsuarioCliente cliente, long pedidoId);
    long contarFilaCozinha();
    java.util.List<com.salgaderia.app.model.PedidoItem> repetirUltimoPedido(com.salgaderia.app.model.UsuarioCliente usuario);
}
