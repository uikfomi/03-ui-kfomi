package com.salgaderia.app.service.impl;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AutenticacaoCadastroValidacaoTest {
    @Test void rejeitaEmailsInvalidosComMensagemClara() {
        for (String email : new String[]{null, "", "sem-arroba", "ana@", "ana@dominio", "ana..silva@example.com"}) {
            IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                    () -> AutenticacaoServiceImpl.validarEmailCadastro(email));
            assertEquals("Informe um e-mail válido.", erro.getMessage());
        }
    }

    @Test void normalizaEmailValido() {
        assertEquals("ana.silva@example.com",
                AutenticacaoServiceImpl.validarEmailCadastro("  ANA.SILVA@EXAMPLE.COM  "));
    }

    @Test void rejeitaSenhasCurtasOuEmBrancoComMensagemClara() {
        for (String senha : new String[]{null, "", "       ", "1234567"}) {
            IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                    () -> AutenticacaoServiceImpl.validarSenhaCadastro(senha));
            assertEquals("A senha deve ter pelo menos 8 caracteres e não pode ficar em branco.", erro.getMessage());
        }
    }

    @Test void aceitaSenhaComOitoCaracteres() {
        AutenticacaoServiceImpl.validarSenhaCadastro("12345678");
    }
}
