
package com.logicflow.estoque;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    List<Produto> findByProprietarioId(Long proprietarioId);

    Optional<Produto> findByIdAndProprietarioId(
            Long id, Long proprietarioId);

    boolean existsByProprietarioIdAndSku(
            Long proprietarioId, String sku);
}
