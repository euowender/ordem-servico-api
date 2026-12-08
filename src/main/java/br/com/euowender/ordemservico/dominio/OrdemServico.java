package br.com.euowender.ordemservico.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDateTime;

@Entity
@Table(name = "ordens_servico")
public class OrdemServico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipamento_id", nullable = false)
    private Equipamento equipamento;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tecnico_id")
    private Usuario tecnico;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Prioridade prioridade;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private StatusOrdem status = StatusOrdem.ABERTA;

    @Column(name = "descricao_problema", nullable = false, length = 1000)
    private String descricaoProblema;

    @Column(length = 2000)
    private String diagnostico;

    @Column(name = "orcamento_aprovado", nullable = false)
    private boolean orcamentoAprovado;

    @Column(name = "aprovado_em")
    private LocalDateTime aprovadoEm;

    @Column(name = "aprovado_por", length = 160)
    private String aprovadoPor;

    @Column(name = "aberta_em", nullable = false)
    private LocalDateTime abertaEm;

    @Column(name = "prazo_sla", nullable = false)
    private LocalDateTime prazoSla;

    @Column(name = "concluida_em")
    private LocalDateTime concluidaEm;

    @Column(name = "entregue_em")
    private LocalDateTime entregueEm;

    @Column(name = "cancelada_em")
    private LocalDateTime canceladaEm;

    @Version
    @Column(nullable = false)
    private Long versao;

    protected OrdemServico() {
    }

    public OrdemServico(Cliente cliente, Equipamento equipamento, Prioridade prioridade,
                        String descricaoProblema, LocalDateTime abertaEm) {
        this.cliente = cliente;
        this.equipamento = equipamento;
        this.prioridade = prioridade;
        this.descricaoProblema = descricaoProblema;
        this.abertaEm = abertaEm;
        this.prazoSla = abertaEm.plusHours(prioridade.horasSla());
    }

    /** Número legível derivado do id, ex.: OS-000042. */
    public String getNumero() {
        return id == null ? null : "OS-%06d".formatted(id);
    }

    public boolean slaVencido(LocalDateTime agora) {
        return !status.terminal() && status != StatusOrdem.PRONTA && prazoSla.isBefore(agora);
    }

    public Long getId() { return id; }
    public Cliente getCliente() { return cliente; }
    public Equipamento getEquipamento() { return equipamento; }
    public Usuario getTecnico() { return tecnico; }
    public Prioridade getPrioridade() { return prioridade; }
    public StatusOrdem getStatus() { return status; }
    public String getDescricaoProblema() { return descricaoProblema; }
    public String getDiagnostico() { return diagnostico; }
    public boolean isOrcamentoAprovado() { return orcamentoAprovado; }
    public LocalDateTime getAprovadoEm() { return aprovadoEm; }
    public String getAprovadoPor() { return aprovadoPor; }
    public LocalDateTime getAbertaEm() { return abertaEm; }
    public LocalDateTime getPrazoSla() { return prazoSla; }
    public LocalDateTime getConcluidaEm() { return concluidaEm; }
    public LocalDateTime getEntregueEm() { return entregueEm; }
    public LocalDateTime getCanceladaEm() { return canceladaEm; }

    public void setTecnico(Usuario tecnico) { this.tecnico = tecnico; }
    public void setDiagnostico(String diagnostico) { this.diagnostico = diagnostico; }
    public void setStatus(StatusOrdem status) { this.status = status; }
    public void setConcluidaEm(LocalDateTime concluidaEm) { this.concluidaEm = concluidaEm; }
    public void setEntregueEm(LocalDateTime entregueEm) { this.entregueEm = entregueEm; }
    public void setCanceladaEm(LocalDateTime canceladaEm) { this.canceladaEm = canceladaEm; }

    public void registrarAprovacao(String aprovadoPor, LocalDateTime quando) {
        this.orcamentoAprovado = true;
        this.aprovadoPor = aprovadoPor;
        this.aprovadoEm = quando;
    }

    /** Ao voltar para diagnóstico, a aprovação anterior deixa de valer. */
    public void limparAprovacao() {
        this.orcamentoAprovado = false;
        this.aprovadoPor = null;
        this.aprovadoEm = null;
    }
}
