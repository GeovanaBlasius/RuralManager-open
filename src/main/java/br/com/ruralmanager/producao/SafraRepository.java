package br.com.ruralmanager.producao;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Toda busca por id recebe o produtor dono. Nunca use findById com um id vindo
 * do cliente: ele devolveria o registro de qualquer produtor.
 */
public interface SafraRepository extends JpaRepository<Safra, Long> {

    List<Safra> findByPropriedadeIdOrderByAnoInicioDesc(Long propriedadeId);

    Optional<Safra> findByIdAndPropriedadeId(Long id, Long propriedadeId);

    boolean existsByPropriedadeIdAndAnoInicioAndAnoFim(Long propriedadeId, short anoInicio, short anoFim);

    boolean existsByPropriedadeIdAndAnoInicioAndAnoFimAndIdNot(Long propriedadeId, short anoInicio, short anoFim, Long id);
}
