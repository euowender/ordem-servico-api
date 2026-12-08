package br.com.euowender.ordemservico.validacao;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentoUtilTest {

    @ParameterizedTest(name = "CPF válido: {0}")
    @ValueSource(strings = {"52998224725", "529.982.247-25", "11144477735", "39053344705"})
    void cpfValido(String cpf) {
        assertThat(DocumentoUtil.cpfValido(cpf)).isTrue();
        assertThat(DocumentoUtil.documentoValido(cpf)).isTrue();
    }

    @ParameterizedTest(name = "CPF inválido: {0}")
    @ValueSource(strings = {"52998224724", "11111111111", "00000000000", "12345678901",
            "5299822472", "529982247255", "", "abcdefghijk"})
    void cpfInvalido(String cpf) {
        assertThat(DocumentoUtil.cpfValido(cpf)).isFalse();
    }

    @ParameterizedTest(name = "CNPJ válido: {0}")
    @ValueSource(strings = {"11222333000181", "11.222.333/0001-81", "04252011000110", "34028316000103"})
    void cnpjValido(String cnpj) {
        assertThat(DocumentoUtil.cnpjValido(cnpj)).isTrue();
        assertThat(DocumentoUtil.documentoValido(cnpj)).isTrue();
    }

    @ParameterizedTest(name = "CNPJ inválido: {0}")
    @ValueSource(strings = {"11222333000182", "11111111111111", "1122233300018", "112223330001811", ""})
    void cnpjInvalido(String cnpj) {
        assertThat(DocumentoUtil.cnpjValido(cnpj)).isFalse();
    }

    @ParameterizedTest(name = "documento com tamanho errado: {0}")
    @ValueSource(strings = {"123", "123456789012", "123456789012345"})
    void documentoTamanhoErrado(String documento) {
        assertThat(DocumentoUtil.documentoValido(documento)).isFalse();
    }

    @org.junit.jupiter.api.Test
    void somenteDigitosRemoveFormatacao() {
        assertThat(DocumentoUtil.somenteDigitos("529.982.247-25")).isEqualTo("52998224725");
        assertThat(DocumentoUtil.somenteDigitos(null)).isEmpty();
        assertThat(DocumentoUtil.somenteDigitos("11.222.333/0001-81")).isEqualTo("11222333000181");
    }
}
