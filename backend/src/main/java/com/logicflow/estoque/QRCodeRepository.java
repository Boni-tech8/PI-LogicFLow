
package com.logicflow.estoque;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface QRCodeRepository
        extends JpaRepository<QRCode, Long> {

    Optional<QRCode> findByLoteIdAndLoteProdutoProprietarioId(
            Long loteId, Long proprietarioId);

    Optional<QRCode> findByCodigoAndLoteProdutoProprietarioId(
            String codigo, Long proprietarioId);
}
