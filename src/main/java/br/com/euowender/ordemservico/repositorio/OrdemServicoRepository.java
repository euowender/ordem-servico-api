package br.com.euowender.ordemservico.repositorio;

import br.com.euowender.ordemservico.dominio.OrdemServico;
import br.com.euowender.ordemservico.dominio.Prioridade;
import br.com.euowender.ordemservico.dominio.StatusOrdem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface OrdemServicoRepository extends JpaRepository<OrdemServico, Long> {

    @Query("""
            SELECT o FROM OrdemServico o
            JOIN FETCH o.cliente
            JOIN FETCH o.equipamento
            LEFT JOIN FETCH o.tecnico
            WHERE (:status IS NULL OR o.status = :status)
              AND (:prioridade IS NULL OR o.prioridade = :prioridade)
              AND (:clienteId IS NULL OR o.cliente.id = :clienteId)
              AND (:tecnicoId IS NULL OR o.tecnico.id = :tecnicoId)
              AND (:vencidas = FALSE OR (o.prazoSla < :agora AND o.status NOT IN :statusNaoVencem))
            """)
    Page<OrdemServico> buscar(@Param("status") StatusOrdem status,
                              @Param("prioridade") Prioridade prioridade,
                              @Param("clienteId") Long clienteId,
                              @Param("tecnicoId") Long tecnicoId,
                              @Param("vencidas") boolean vencidas,
                              @Param("agora") LocalDateTime agora,
                              @Param("statusNaoVencem") List<StatusOrdem> statusNaoVencem,
                              Pageable pageable);

    @Query("""
            SELECT o FROM OrdemServico o
            JOIN FETCH o.cliente
            JOIN FETCH o.equipamento
            LEFT JOIN FETCH o.tecnico
            WHERE o.id = :id
            """)
    java.util.Optional<OrdemServico> buscarDetalhada(@Param("id") Long id);

    long countByTecnicoIdAndStatusIn(Long tecnicoId, List<StatusOrdem> status);

    @Query("SELECT o.status, COUNT(o) FROM OrdemServico o GROUP BY o.status ORDER BY o.status")
    List<Object[]> contarPorStatus();

    @Query("""
            SELECT o FROM OrdemServico o
            JOIN FETCH o.cliente
            WHERE o.prazoSla < :agora AND o.status NOT IN :statusNaoVencem
            ORDER BY o.prazoSla ASC
            """)
    List<OrdemServico> listarVencidas(@Param("agora") LocalDateTime agora,
                                      @Param("statusNaoVencem") List<StatusOrdem> statusNaoVencem);

    @Query("""
            SELECT o FROM OrdemServico o
            WHERE o.concluidaEm IS NOT NULL
              AND o.concluidaEm >= :inicio AND o.concluidaEm < :fim
            """)
    List<OrdemServico> concluidasNoPeriodo(@Param("inicio") LocalDateTime inicio,
                                           @Param("fim") LocalDateTime fim);

    @Query("""
            SELECT COALESCE(SUM(i.precoUnitario * i.quantidade), 0), COUNT(DISTINCT o.id)
            FROM OrdemServico o JOIN ItemOrcamento i ON i.ordem = o
            WHERE o.status = :entregue
              AND o.entregueEm >= :inicio AND o.entregueEm < :fim
            """)
    List<Object[]> faturamentoNoPeriodo(@Param("inicio") LocalDateTime inicio,
                                        @Param("fim") LocalDateTime fim,
                                        @Param("entregue") StatusOrdem entregue);

    @Query("""
            SELECT i.peca.codigo, i.peca.nome, SUM(i.quantidade)
            FROM ItemOrcamento i
            WHERE i.tipo = :tipoPeca AND i.peca IS NOT NULL
            GROUP BY i.peca.codigo, i.peca.nome
            ORDER BY SUM(i.quantidade) DESC
            """)
    List<Object[]> pecasMaisUsadas(@Param("tipoPeca") br.com.euowender.ordemservico.dominio.TipoItem tipoPeca,
                                   Pageable pageable);
}
