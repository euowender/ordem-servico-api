package br.com.euowender.ordemservico.repositorio;

import br.com.euowender.ordemservico.dominio.ItemOrcamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ItemOrcamentoRepository extends JpaRepository<ItemOrcamento, Long> {

    List<ItemOrcamento> findByOrdemIdOrderByIdAsc(Long ordemId);

    long countByOrdemId(Long ordemId);
}
