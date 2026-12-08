package br.com.euowender.ordemservico.repositorio;

import br.com.euowender.ordemservico.dominio.Cliente;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    Optional<Cliente> findByDocumento(String documento);

    boolean existsByDocumento(String documento);

    @Query("""
            SELECT c FROM Cliente c
            WHERE (:nome IS NULL OR LOWER(c.nome) LIKE LOWER(CONCAT('%', :nome, '%')))
              AND (:documento IS NULL OR c.documento = :documento)
            """)
    Page<Cliente> buscar(@Param("nome") String nome, @Param("documento") String documento, Pageable pageable);
}
