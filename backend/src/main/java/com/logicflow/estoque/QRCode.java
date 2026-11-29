
package com.logicflow.estoque;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "qr_codes")
public class QRCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lote_id", nullable = false, unique = true)
    private LoteEstoque lote;

    @Column(nullable = false, unique = true, length = 100)
    private String codigo;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm = Instant.now();

    protected QRCode() {}

    public QRCode(LoteEstoque lote) {
        this.lote = lote;
        this.codigo = UUID.randomUUID().toString();
    }

    public Long getId() { return id; }
    public LoteEstoque getLote() { return lote; }
    public String getCodigo() { return codigo; }
    public Instant getCriadoEm() { return criadoEm; }
}
