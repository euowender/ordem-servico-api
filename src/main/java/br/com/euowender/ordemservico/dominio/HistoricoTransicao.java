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

import java.time.LocalDateTime;

/** Registro auditável de cada mudança de estado (e da abertura) de uma ordem. */
@Entity
@Table(name = "historico_transicoes")
public class HistoricoTransicao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ordem_id", nullable = false)
    private OrdemServico ordem;

    @Enumerated(EnumType.STRING)
    @Column(name = "de_status", length = 25)
    private StatusOrdem deStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "para_status", nullable = false, length = 25)
    private StatusOrdem paraStatus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(length = 500)
    private String observacao;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    protected HistoricoTransicao() {
    }

    public HistoricoTransicao(OrdemServico ordem, StatusOrdem deStatus, StatusOrdem paraStatus,
                              Usuario usuario, String observacao, LocalDateTime criadoEm) {
        this.ordem = ordem;
        this.deStatus = deStatus;
        this.paraStatus = paraStatus;
        this.usuario = usuario;
        this.observacao = observacao;
        this.criadoEm = criadoEm;
    }

    public Long getId() { return id; }
    public OrdemServico getOrdem() { return ordem; }
    public StatusOrdem getDeStatus() { return deStatus; }
    public StatusOrdem getParaStatus() { return paraStatus; }
    public Usuario getUsuario() { return usuario; }
    public String getObservacao() { return observacao; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
}
