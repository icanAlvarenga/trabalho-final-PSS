package br.com.burgerexpress.pedido.service;

import br.com.burgerexpress.catalogo.service.ProdutoService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
class DevolucaoEstoqueCatalogo implements DevolucaoEstoquePedido {

    private final ProdutoService produtoService;

    DevolucaoEstoqueCatalogo(ProdutoService produtoService) {
        this.produtoService = produtoService;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void devolverEstoque(Long produtoId, int quantidade) {
        produtoService.devolverEstoque(produtoId, quantidade);
    }
}
