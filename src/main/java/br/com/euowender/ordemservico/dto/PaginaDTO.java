package br.com.euowender.ordemservico.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/** Envelope de paginação estável para a API (não expõe o Page do Spring Data). */
public record PaginaDTO<T>(List<T> conteudo, int pagina, int tamanho,
                           long totalElementos, int totalPaginas) {

    public static <T> PaginaDTO<T> de(Page<T> pagina) {
        return new PaginaDTO<>(pagina.getContent(), pagina.getNumber(), pagina.getSize(),
                pagina.getTotalElements(), pagina.getTotalPages());
    }
}
