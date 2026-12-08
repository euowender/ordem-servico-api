package br.com.euowender.ordemservico.config;

import br.com.euowender.ordemservico.dominio.Cliente;
import br.com.euowender.ordemservico.dominio.Equipamento;
import br.com.euowender.ordemservico.dominio.Papel;
import br.com.euowender.ordemservico.dominio.Peca;
import br.com.euowender.ordemservico.dominio.Prioridade;
import br.com.euowender.ordemservico.dominio.StatusOrdem;
import br.com.euowender.ordemservico.dominio.TipoCliente;
import br.com.euowender.ordemservico.dominio.TipoItem;
import br.com.euowender.ordemservico.dominio.Usuario;
import br.com.euowender.ordemservico.dto.AprovarOrcamentoRequest;
import br.com.euowender.ordemservico.dto.ItemRequest;
import br.com.euowender.ordemservico.dto.OrdemRequest;
import br.com.euowender.ordemservico.dto.TransicaoRequest;
import br.com.euowender.ordemservico.repositorio.ClienteRepository;
import br.com.euowender.ordemservico.repositorio.EquipamentoRepository;
import br.com.euowender.ordemservico.repositorio.OrdemServicoRepository;
import br.com.euowender.ordemservico.repositorio.PecaRepository;
import br.com.euowender.ordemservico.repositorio.UsuarioRepository;
import br.com.euowender.ordemservico.seguranca.UsuarioAutenticado;
import br.com.euowender.ordemservico.servico.OrdemServicoService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Popula dados fictícios de demonstração na primeira subida (perfil dev).
 * Usuários demo (senha de todos: ordem123):
 * admin@assistencia.local (ADMIN), tecnico@assistencia.local (TECNICO),
 * atendente@assistencia.local (ATENDENTE). Idempotente: não roda se já houver usuários.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class SeedRunner implements CommandLineRunner {

    private final UsuarioRepository usuarios;
    private final ClienteRepository clientes;
    private final EquipamentoRepository equipamentos;
    private final PecaRepository pecas;
    private final OrdemServicoRepository ordensRepo;
    private final OrdemServicoService ordemService;
    private final PasswordEncoder passwordEncoder;
    private final Clock relogio;

    public SeedRunner(UsuarioRepository usuarios, ClienteRepository clientes,
                      EquipamentoRepository equipamentos, PecaRepository pecas,
                      OrdemServicoRepository ordensRepo, OrdemServicoService ordemService,
                      PasswordEncoder passwordEncoder, Clock relogio) {
        this.usuarios = usuarios;
        this.clientes = clientes;
        this.equipamentos = equipamentos;
        this.pecas = pecas;
        this.ordensRepo = ordensRepo;
        this.ordemService = ordemService;
        this.passwordEncoder = passwordEncoder;
        this.relogio = relogio;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarios.count() > 0) {
            return;
        }
        LocalDateTime agora = LocalDateTime.now(relogio);
        String senha = passwordEncoder.encode("ordem123");

        var admin = usuarios.save(new Usuario("Admin Demo", "admin@assistencia.local", senha, Papel.ADMIN, agora));
        var tecnico = usuarios.save(new Usuario("Técnico Demo", "tecnico@assistencia.local", senha, Papel.TECNICO, agora));
        var atendente = usuarios.save(new Usuario("Atendente Demo", "atendente@assistencia.local", senha, Papel.ATENDENTE, agora));
        var autorAdmin = new UsuarioAutenticado(admin.getId(), admin.getEmail(), admin.getNome(), Papel.ADMIN);
        var autorAtendente = new UsuarioAutenticado(atendente.getId(), atendente.getEmail(), atendente.getNome(), Papel.ATENDENTE);
        var autorTecnico = new UsuarioAutenticado(tecnico.getId(), tecnico.getEmail(), tecnico.getNome(), Papel.TECNICO);

        var maria = clientes.save(new Cliente("Maria Exemplo", TipoCliente.PF, "52998224725",
                "maria@exemplo.com", "11999990001", "Rua Exemplo, 100 — São Paulo/SP", agora));
        var empresa = clientes.save(new Cliente("Empresa Exemplo LTDA", TipoCliente.PJ, "11222333000181",
                "contato@empresaexemplo.com.br", "1133334444", "Av. Exemplo, 2000 — São Paulo/SP", agora));

        var notebook = equipamentos.save(new Equipamento(maria, "Notebook", "Dell", "Inspiron 15",
                "NB-DEMO-001", "Notebook pessoal", agora));
        var desktop = equipamentos.save(new Equipamento(empresa, "Desktop", "HP", "ProDesk 400",
                "DT-DEMO-002", "Estação do financeiro", agora));

        var ssd = pecas.save(new Peca("SSD-512", "SSD NVMe 512GB", new BigDecimal("289.90"), 12, agora));
        var memoria = pecas.save(new Peca("RAM-16", "Memória DDR4 16GB", new BigDecimal("219.00"), 20, agora));
        pecas.save(new Peca("FONTE-500", "Fonte ATX 500W", new BigDecimal("199.90"), 8, agora));

        // Ordem 1: fluxo completo até ENTREGUE (alimenta o relatório de faturamento)
        var entregue = ordemService.criar(new OrdemRequest(maria.getId(), notebook.getId(), tecnico.getId(),
                Prioridade.MEDIA, "Notebook muito lento para ligar"), autorAtendente);
        ordemService.transicionar(entregue.id(),
                new TransicaoRequest(StatusOrdem.EM_DIAGNOSTICO, "Diagnóstico iniciado", "HD mecânico com setores defeituosos; recomendado SSD"), autorTecnico);
        ordemService.adicionarItem(entregue.id(), new ItemRequest(TipoItem.PECA, null, ssd.getId(), 1, null));
        ordemService.adicionarItem(entregue.id(), new ItemRequest(TipoItem.SERVICO, "Troca do disco e clonagem do sistema", null, 1, new BigDecimal("150.00")));
        ordemService.transicionar(entregue.id(),
                new TransicaoRequest(StatusOrdem.AGUARDANDO_APROVACAO, "Orçamento enviado ao cliente", null), autorTecnico);
        ordemService.aprovarOrcamento(entregue.id(), new AprovarOrcamentoRequest("Maria — WhatsApp"), autorAtendente);
        ordemService.transicionar(entregue.id(),
                new TransicaoRequest(StatusOrdem.EM_REPARO, "Reparo iniciado", null), autorTecnico);
        ordemService.transicionar(entregue.id(),
                new TransicaoRequest(StatusOrdem.PRONTA, "Reparo concluído e testado", null), autorTecnico);
        ordemService.transicionar(entregue.id(),
                new TransicaoRequest(StatusOrdem.ENTREGUE, "Entregue à cliente", null), autorTecnico);

        // Ordem 2: em diagnóstico com orçamento em montagem
        var emDiagnostico = ordemService.criar(new OrdemRequest(empresa.getId(), desktop.getId(), tecnico.getId(),
                Prioridade.ALTA, "Desktop do financeiro não liga"), autorAtendente);
        ordemService.transicionar(emDiagnostico.id(),
                new TransicaoRequest(StatusOrdem.EM_DIAGNOSTICO, null, "Fonte sem saída de 12V; testando com fonte reserva"), autorTecnico);
        ordemService.adicionarItem(emDiagnostico.id(), new ItemRequest(TipoItem.PECA, null, memoria.getId(), 2, null));

        // Ordem 3: recém-aberta, sem técnico
        ordemService.criar(new OrdemRequest(maria.getId(), notebook.getId(), null,
                Prioridade.BAIXA, "Instalar pacote Office e antivírus"), autorAtendente);

        // Ordem 4: SLA vencido (aberta há 10 dias, prioridade ALTA) para o relatório de vencidas
        var vencida = ordemService.criar(new OrdemRequest(empresa.getId(), desktop.getId(), tecnico.getId(),
                Prioridade.ALTA, "Rede do escritório caindo várias vezes ao dia"), autorAtendente);
        ordemService.transicionar(vencida.id(),
                new TransicaoRequest(StatusOrdem.EM_DIAGNOSTICO, null, "Aguardando janela para trocar o switch"), autorTecnico);
        var entidade = ordensRepo.findById(vencida.id()).orElseThrow();
        // simula abertura antiga ajustando os marcos temporais (dado fictício de demonstração)
        entidade.setConcluidaEm(null);
        ordensRepo.save(entidade);
        var ordemAntiga = new br.com.euowender.ordemservico.dominio.OrdemServico(
                empresa, desktop, Prioridade.CRITICA, "Servidor de arquivos fora do ar (demo de SLA vencido)",
                agora.minusDays(3));
        ordemAntiga.setTecnico(tecnico);
        ordemAntiga.setStatus(StatusOrdem.EM_REPARO);
        ordemAntiga.setDiagnostico("Controladora RAID degradada");
        ordensRepo.save(ordemAntiga);
    }
}
