package br.com.euowender.ordemservico.repositorio;

import br.com.euowender.ordemservico.dominio.Peca;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PecaRepository extends JpaRepository<Peca, Long> {

    Optional<Peca> findByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCase(String codigo);

    @Query("""
            SELECT p FROM Peca p
            WHERE (:termo IS NULL OR LOWER(p.nome) LIKE LOWER(CONCAT('%', :termo, '%'))
                   OR LOWER(p.codigo) LIKE LOWER(CONCAT('%', :termo, '%')))
              AND (:somenteComEstoque = FALSE OR p.estoque > 0)
            """)
    Page<Peca> buscar(@Param("termo") String termo,
                      @Param("somenteComEstoque") boolean somenteComEstoque,
                      Pageable pageable);
}
