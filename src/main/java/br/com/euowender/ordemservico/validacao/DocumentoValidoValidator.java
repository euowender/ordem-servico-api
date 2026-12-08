package br.com.euowender.ordemservico.validacao;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class DocumentoValidoValidator implements ConstraintValidator<DocumentoValido, String> {

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext contexto) {
        if (valor == null || valor.isBlank()) {
            return true; // presença é responsabilidade de @NotBlank
        }
        return DocumentoUtil.documentoValido(valor);
    }
}
