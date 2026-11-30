package br.com.burgerexpress.entrega.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import br.com.burgerexpress.entrega.entity.Entrega;
import br.com.burgerexpress.entrega.entity.StatusEntrega;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
class EntregaRepositoryTest {

    @Autowired
    private EntregaRepository entregaRepository;

    @Test
    void deveSalvarEConsultarEntregaPorPedidoId() {
        Entrega salva = entregaRepository.saveAndFlush(new Entrega(50L, "Marcos", "Casa 2"));

        assertNotNull(salva.getId());
        assertTrue(entregaRepository.existsByPedidoId(50L));

        Optional<Entrega> encontrada = entregaRepository.findByPedidoId(50L);
        assertTrue(encontrada.isPresent());
        assertEquals(StatusEntrega.AGUARDANDO_COLETA, encontrada.get().getStatus());
        assertEquals("Marcos", encontrada.get().getNomeEntregador());
    }

    @Test
    void deveImpedirDuasEntregasParaOMesmoPedidoNoBanco() {
        entregaRepository.saveAndFlush(new Entrega(60L, "Marcos", null));

        try {
            entregaRepository.saveAndFlush(new Entrega(60L, "Outro Entregador", null));
            fail("Deveria lançar DataIntegrityViolationException pela restrição única de pedido_id");
        } catch (DataIntegrityViolationException ex) {
            assertNotNull(ex.getMessage());
        }
    }
}