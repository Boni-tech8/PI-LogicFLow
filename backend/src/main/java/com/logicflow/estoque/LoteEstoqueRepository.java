
package com.logicflow.estoque;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface LoteEstoqueRepository
        extends JpaRepository<LoteEstoque, Long> {

    List<LoteEstoque> findByProdutoProprietarioId(
            Long proprietarioId);

    Optional<LoteEstoque> findByIdAndProdutoProprietarioId(
            Long id, Long proprietarioId);

    boolean existsByCodigo(String codigo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT l FROM LoteEstoque l
        WHERE l.id = :id
        AND l.produto.proprietario.id = :proprietarioId
        """)
    Optional<LoteEstoque> buscarParaMovimentacao(
            @Param("id") Long id,
            @Param("proprietarioId") Long proprietarioId);
}
