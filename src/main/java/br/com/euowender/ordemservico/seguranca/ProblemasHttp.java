package br.com.euowender.ordemservico.seguranca;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Escreve um corpo ProblemDetail (RFC 7807) a partir da camada de segurança/filtros. */
final class ProblemasHttp {

    private ProblemasHttp() {
    }

    static void escrever(HttpServletResponse response, int status, String titulo, String detalhe,
                         String tipo, String instancia) throws IOException {
        response.setStatus(status);
        response.setContentType("application/problem+json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String corpo = """
                {"type":"https://ordem-servico-api/problemas/%s","title":"%s","status":%d,"detail":"%s","instance":"%s"}
                """.formatted(tipo, escapar(titulo), status, escapar(detalhe), escapar(instancia));
        response.getWriter().write(corpo);
    }

    private static String escapar(String texto) {
        return texto == null ? "" : texto.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
