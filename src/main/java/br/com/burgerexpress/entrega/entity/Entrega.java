package br.com.burgerexpress.entrega.entity;

import br.com.burgerexpress.entrega.exception.TransicaoEntregaInvalidaException;
import br.com.burgerexpress.shared.exception.DadosInvalidosException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "entregas",
        uniqueConstraints = @UniqueConstraint(name = "uk_entregas_pedido_id", columnNames = "pedido_id")
)
public class Entrega {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pedido_id", nullable = false, unique = true)
    private Long pedidoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusEntrega status;

    @Column(name = "nome_entregador", length = 120)
    private String nomeEntregador;

    @Column(length = 255)
    private String observacoes;

    @Column(name = "data_criacao", nullable = false, updatable = false)
    private LocalDateTime dataCriacao;

    @Column(name = "data_saida")
    private LocalDateTime dataSaida;

    @Column(name = "data_entrega")
    private LocalDateTime dataEntrega;

    protected Entrega() {
    }

    public Entrega(Long pedidoId, String nomeEntregador, String observacoes) {
        if (pedidoId == null || pedidoId <= 0) {
            throw new DadosInvalidosException("pedidoId deve ser um número inteiro positivo.");
        }
        this.pedidoId = pedidoId;
        this.status = StatusEntrega.AGUARDANDO_COLETA;
        this.nomeEntregador = nomeEntregador;
        this.observacoes = observacoes;
        this.dataCriacao = LocalDateTime.now();
    }


    public void atualizarStatus(StatusEntrega novoStatus, LocalDateTime momento) {
        if (novoStatus == null) {
            throw new DadosInvalidosException("status é obrigatório.");
        }
        if (!this.status.podeTransicionarPara(novoStatus)) {
            throw new TransicaoEntregaInvalidaException(
                    "Não é possível alterar o status da entrega de " + this.status + " para " + novoStatus + ".");
        }
        this.status = novoStatus;
        if (novoStatus == StatusEntrega.EM_ROTA) {
            this.dataSaida = momento;
        } else if (novoStatus == StatusEntrega.ENTREGUE) {
            this.dataEntrega = momento;
        }
    }

    public Long getId() {
        return id;
    }

    public Long getPedidoId() {
        return pedidoId;
    }

    public StatusEntrega getStatus() {
        return status;
    }

    public String getNomeEntregador() {
        return nomeEntregador;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public LocalDateTime getDataCriacao() {
        return dataCriacao;
    }

    public LocalDateTime getDataSaida() {
        return dataSaida;
    }

    public LocalDateTime getDataEntrega() {
        return dataEntrega;
    }
}