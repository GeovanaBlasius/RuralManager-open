package br.com.ruralmanager.producao;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CulturaRepository extends JpaRepository<Cultura, Long> {

    List<Cultura> findBySafraIdAndSafra_PropriedadeIdOrderByDataPlantioDesc(Long safraId, Long propriedadeId);

    List<Cultura> findBySafra_PropriedadeIdOrderByDataPlantioDesc(Long propriedadeId);

    Optional<Cultura> findByIdAndSafra_PropriedadeId(Long id, Long propriedadeId);

    boolean existsBySafraId(Long safraId);

    boolean existsBySafraIdAndProdutoIdAndVariedadeIgnoreCase(Long safraId, Long produtoId, String variedade);

    boolean existsBySafraIdAndProdutoIdAndVariedadeIgnoreCaseAndIdNot(Long safraId, Long produtoId,
                                                                      String variedade, Long id);
}
