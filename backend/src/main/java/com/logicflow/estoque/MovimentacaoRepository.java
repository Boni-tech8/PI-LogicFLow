
package com.logicflow.estoque;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MovimentacaoRepository
        extends JpaRepository<Movimentacao, Long> {

    List<Movimentacao>
        findByLoteIdAndLoteProdutoProprietarioIdOrderByCriadoEmDesc(
            Long loteId, Long proprietarioId);

    List<Movimentacao>
        findByLoteProdutoProprietarioIdOrderByCriadoEmDesc(
            Long proprietarioId);
}
