package br.com.euowender.ordemservico.repositorio;

import br.com.euowender.ordemservico.dominio.Equipamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EquipamentoRepository extends JpaRepository<Equipamento, Long> {

    List<Equipamento> findByClienteIdOrderByIdDesc(Long clienteId);
}
