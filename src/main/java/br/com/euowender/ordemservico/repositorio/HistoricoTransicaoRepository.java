package br.com.euowender.ordemservico.repositorio;

import br.com.euowender.ordemservico.dominio.HistoricoTransicao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistoricoTransicaoRepository extends JpaRepository<HistoricoTransicao, Long> {

    List<HistoricoTransicao> findByOrdemIdOrderByCriadoEmAscIdAsc(Long ordemId);
}
