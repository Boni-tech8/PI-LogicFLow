
package com.logicflow.estoque;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "lotes_estoque")
public class LoteEstoque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id", nullable = false)
    private Produto produto;

    @Column(nullable = false, unique = true, length = 60)
    private String codigo;

    @Column(nullable = false)
    private int quantidade;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm = Instant.now();

    protected LoteEstoque() {}

    public LoteEstoque(Produto produto, String codigo) {
        this.produto = produto;
        this.codigo = codigo;
        this.quantidade = 0;
    }

    public Long getId() { return id; }
    public Produto getProduto() { return produto; }
    public String getCodigo() { return codigo; }
    public int getQuantidade() { return quantidade; }
    public Instant getCriadoEm() { return criadoEm; }

    public void adicionarQuantidade(int valor) {
        if (valor <= 0) {
            throw new IllegalArgumentException("Quantidade inválida.");
        }
        this.quantidade = Math.addExact(this.quantidade, valor);
    }

    public void removerQuantidade(int valor) {
        if (valor <= 0 || valor > this.quantidade) {
            throw new IllegalArgumentException("Quantidade inválida ou estoque insuficiente.");
        }
        this.quantidade -= valor;
    }
}
