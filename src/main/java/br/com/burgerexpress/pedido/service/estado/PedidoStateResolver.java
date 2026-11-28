package br.com.burgerexpress.pedido.service.estado;

import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Registro que liga o StatusPedido persistido (enum) ao objeto de estado correspondente.
 *
 * <p>Recebe todos os beans PedidoState do Spring, então um novo estado é incluído apenas criando
 * a classe, sem alterar o serviço (OCP). Falha ao iniciar se algum status ficar sem estado ou se
 * dois estados representarem o mesmo status.
 */
@Component
public class PedidoStateResolver {

    private final Map<StatusPedido, PedidoState> estados = new EnumMap<>(StatusPedido.class);

    public PedidoStateResolver(List<PedidoState> estadosDisponiveis) {
        for (PedidoState estado : estadosDisponiveis) {
            PedidoState anterior = estados.put(estado.status(), estado);
            if (anterior != null) {
                throw new IllegalStateException("Mais de um PedidoState registrado para o status " + estado.status() + ".");
            }
        }
        for (StatusPedido status : StatusPedido.values()) {
            if (!estados.containsKey(status)) {
                throw new IllegalStateException("Nenhum PedidoState registrado para o status " + status + ".");
            }
        }
    }

    public PedidoState estadoDe(StatusPedido status) {
        return estados.get(status);
    }

    public PedidoState estadoDe(Pedido pedido) {
        return estadoDe(pedido.getStatus());
    }
}
