package br.com.ruralmanager.producao;

import java.util.UUID;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GastoRepository extends JpaRepository<Gasto, Long> {

    Page<Gasto> findBySafra_PropriedadeIdOrderByDataGastoDesc(Long propriedadeId, Pageable pageable);

    Page<Gasto> findBySafraIdAndSafra_PropriedadeIdOrderByDataGastoDesc(Long safraId, Long propriedadeId, Pageable pageable);

    Optional<Gasto> findByIdAndSafra_PropriedadeId(Long id, Long propriedadeId);

    boolean existsBySafraId(Long safraId);

    boolean existsByCulturaId(Long culturaId);

    boolean existsByColheitaId(Long colheitaId);

    Optional<Gasto> findByChaveEnvioAndSafra_PropriedadeId(UUID chaveEnvio, Long propriedadeId);
}
