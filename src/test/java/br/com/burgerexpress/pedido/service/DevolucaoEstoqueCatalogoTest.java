package br.com.burgerexpress.pedido.service;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import br.com.burgerexpress.catalogo.service.ProdutoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DevolucaoEstoqueCatalogoTest {

    @Mock
    private ProdutoService produtoService;

    @Test
    void delegaAoProdutoServiceADevolucaoDoEstoque() {
        DevolucaoEstoquePedido devolucao = new DevolucaoEstoqueCatalogo(produtoService);

        devolucao.devolverEstoque(10L, 3);

        verify(produtoService).devolverEstoque(10L, 3);
        verifyNoMoreInteractions(produtoService);
    }
}
