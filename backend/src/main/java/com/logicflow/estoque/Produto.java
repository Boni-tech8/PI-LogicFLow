
package com.logicflow.estoque;

import com.logicflow.user.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "produtos")
public class Produto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proprietario_id", nullable = false)
    private User proprietario;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, length = 60)
    private String sku;

    @Column(length = 500)
    private String descricao;

    @Column(name = "estoque_minimo", nullable = false)
    private int estoqueMinimo;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm = Instant.now();

    protected Produto() {}

    public Produto(User proprietario, String nome, String sku,
                   String descricao, int estoqueMinimo) {
        this.proprietario = proprietario;
        this.nome = nome;
        this.sku = sku;
        this.descricao = descricao;
        this.estoqueMinimo = estoqueMinimo;
    }

    public Long getId() { return id; }
    public User getProprietario() { return proprietario; }
    public String getNome() { return nome; }
    public String getSku() { return sku; }
    public String getDescricao() { return descricao; }
    public int getEstoqueMinimo() { return estoqueMinimo; }
    public Instant getCriadoEm() { return criadoEm; }
}
