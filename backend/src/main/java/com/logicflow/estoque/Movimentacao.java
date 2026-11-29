
package com.logicflow.estoque;

import com.logicflow.user.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "movimentacoes")
public class Movimentacao {

    public enum Tipo {
        ENTRADA, SAIDA
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lote_id", nullable = false)
    private LoteEstoque lote;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private User usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Tipo tipo;

    @Column(nullable = false)
    private int quantidade;

    @Column(length = 500)
    private String observacao;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm = Instant.now();

    protected Movimentacao() {}

    public Movimentacao(LoteEstoque lote, User usuario,
                        Tipo tipo, int quantidade, String observacao) {
        this.lote = lote;
        this.usuario = usuario;
        this.tipo = tipo;
        this.quantidade = quantidade;
        this.observacao = observacao;
    }

    public Long getId() { return id; }
    public LoteEstoque getLote() { return lote; }
    public User getUsuario() { return usuario; }
    public Tipo getTipo() { return tipo; }
    public int getQuantidade() { return quantidade; }
    public String getObservacao() { return observacao; }
    public Instant getCriadoEm() { return criadoEm; }
}
