package br.com.burgerexpress.pedido.service.estado;

import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.entity.StatusPedido;

/**
 * Abstração do padrão State para o ciclo de vida do pedido.
 *
 * <p>Cada implementação representa um {@link StatusPedido} e decide, para cada ação, se a transição
 * é permitida a partir dele. As implementações não guardam dados do pedido: ele é sempre recebido
 * por parâmetro, o que permite usá-las como beans singleton.
 *
 * <p>Contrato (vale para todas as implementações, o que garante a substituição - LSP): cada método
 * ou aplica a transição e altera o status do pedido, ou lança {@link TransicaoInvalidaException}
 * sem alterar o pedido.
 */
public interface PedidoState {

    /** Status que este estado representa. */
    StatusPedido status();

    /** Pagamento confirmado (chamada pelo módulo de pagamento). */
    void confirmarPagamento(Pedido pedido);

    /** Avanço manual do pedido para o próximo passo da cozinha (rota PATCH /pedidos/{id}/status). */
    void avancarManualmente(Pedido pedido, StatusPedido destino);

    /** Entrega saiu para a rota (chamada pelo módulo de entrega). */
    void marcarEmEntrega(Pedido pedido);

    /** Entrega concluída (chamada pelo módulo de entrega). */
    void marcarEntregue(Pedido pedido);

    /** Cancelamento do pedido. */
    void cancelar(Pedido pedido);
}
