package br.com.ruralmanager.comercial;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    Page<Cliente> findByPropriedadeIdOrderByNome(Long propriedadeId, Pageable pageable);

    /** Busca por parte do nome (o Spring escapa % e _ no Containing). */
    Page<Cliente> findByPropriedadeIdAndNomeContainingIgnoreCaseOrderByNome(Long propriedadeId, String nome, Pageable pageable);

    Optional<Cliente> findByIdAndPropriedadeId(Long id, Long propriedadeId);

    boolean existsByPropriedadeIdAndCpfCnpj(Long propriedadeId, String cpfCnpj);

    boolean existsByPropriedadeIdAndCpfCnpjAndIdNot(Long propriedadeId, String cpfCnpj, Long id);
}
