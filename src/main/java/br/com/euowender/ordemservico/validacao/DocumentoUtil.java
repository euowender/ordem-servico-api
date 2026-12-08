package br.com.euowender.ordemservico.validacao;

/**
 * Validação de CPF e CNPJ pelos dígitos verificadores oficiais.
 * Aceita entrada formatada (pontos, traço, barra) e trabalha só com dígitos.
 */
public final class DocumentoUtil {

    private DocumentoUtil() {
    }

    public static String somenteDigitos(String valor) {
        return valor == null ? "" : valor.replaceAll("\\D", "");
    }

    public static boolean cpfValido(String valor) {
        String cpf = somenteDigitos(valor);
        if (cpf.length() != 11 || todosIguais(cpf)) {
            return false;
        }
        return digitoVerificador(cpf, 9, 10) == digito(cpf, 9)
                && digitoVerificador(cpf, 10, 11) == digito(cpf, 10);
    }

    public static boolean cnpjValido(String valor) {
        String cnpj = somenteDigitos(valor);
        if (cnpj.length() != 14 || todosIguais(cnpj)) {
            return false;
        }
        return digitoVerificador(cnpj, 12, 5) == digito(cnpj, 12)
                && digitoVerificador(cnpj, 13, 6) == digito(cnpj, 13);
    }

    /** Válido se for CPF (11) ou CNPJ (14) com dígitos verificadores corretos. */
    public static boolean documentoValido(String valor) {
        String digitos = somenteDigitos(valor);
        return switch (digitos.length()) {
            case 11 -> cpfValido(digitos);
            case 14 -> cnpjValido(digitos);
            default -> false;
        };
    }

    private static boolean todosIguais(String digitos) {
        return digitos.chars().distinct().count() == 1;
    }

    private static int digito(String digitos, int indice) {
        return digitos.charAt(indice) - '0';
    }

    /**
     * Calcula o dígito verificador sobre os primeiros {@code base} dígitos,
     * com pesos decrescentes a partir de {@code pesoInicial} (reiniciando em 2 após 9 no CNPJ).
     */
    private static int digitoVerificador(String digitos, int base, int pesoInicial) {
        int soma = 0;
        int peso = pesoInicial;
        for (int i = 0; i < base; i++) {
            soma += digito(digitos, i) * peso;
            peso--;
            if (peso < 2) {
                peso = 9;
            }
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
