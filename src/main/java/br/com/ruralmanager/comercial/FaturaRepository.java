package br.com.ruralmanager.comercial;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FaturaRepository extends JpaRepository<Fatura, Long> {

    Page<Fatura> findByClientePropriedadeIdOrderByDataCompraDescIdDesc(Long propriedadeId, Pageable pageable);

    Optional<Fatura> findByIdAndClientePropriedadeId(Long id, Long propriedadeId);

    boolean existsByClienteId(Long clienteId);
}
