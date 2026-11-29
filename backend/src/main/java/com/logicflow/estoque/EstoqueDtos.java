
package com.logicflow.estoque;

import jakarta.validation.constraints.*;
import java.time.Instant;

public final class EstoqueDtos {

    private EstoqueDtos() {}

    public record ProdutoRequest(
            @NotBlank
            @Size(max = 120)
            String nome,

            @NotBlank
            @Size(max = 60)
            String sku,

            @Size(max = 500)
            String descricao,

            @NotNull
            @PositiveOrZero
            Integer estoqueMinimo
    ) {}

    public record ProdutoResponse(
            Long id,
            String nome,
            String sku,
            String descricao,
            int estoqueMinimo,
            Instant criadoEm
    ) {}

    public record LoteRequest(
            @NotNull
            @Positive
            Long produtoId,

            @NotBlank
            @Size(max = 60)
            String codigo,

            @NotNull
            @PositiveOrZero
            Integer quantidadeInicial
    ) {}

    public record LoteResponse(
            Long id,
            Long produtoId,
            String produtoNome,
            String codigo,
            int quantidade,
            String qrCode,
            Instant criadoEm
    ) {}

    public record MovimentacaoRequest(
            @NotNull
            Movimentacao.Tipo tipo,

            @NotNull
            @Positive
            Integer quantidade,

            @Size(max = 500)
            String observacao
    ) {}

    public record MovimentacaoResponse(
            Long id,
            Long loteId,
            Movimentacao.Tipo tipo,
            int quantidade,
            String observacao,
            Instant criadoEm
    ) {}

    public record QRCodeResponse(
            Long loteId,
            String codigo,
            Instant criadoEm
    ) {}

    public record DashboardResponse(
            long totalProdutos,
            long totalLotes,
            long totalUnidades,
            long produtosEstoqueBaixo
    ) {}
}
