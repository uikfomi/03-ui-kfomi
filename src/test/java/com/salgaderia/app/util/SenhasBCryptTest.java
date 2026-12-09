package com.salgaderia.app.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SenhasBCryptTest {
    @Test void bcryptNaoEhTratadoComoSenhaLegada() {
        String hash = Senhas.gerarBCrypt("admin123");
        assertTrue(hash.startsWith("$2a$"));
        assertFalse(Senhas.legado(hash));
        assertTrue(Senhas.verificar("admin123", hash));
        assertFalse(Senhas.verificar("outra", hash));
    }

    @Test void formatosAnterioresContinuamValidos() {
        String hash = Senhas.gerar("senha");
        assertTrue(Senhas.verificar("senha", hash));
        assertTrue(Senhas.verificar("senha", "senha"));
        assertTrue(Senhas.legado("senha"));
    }
}
