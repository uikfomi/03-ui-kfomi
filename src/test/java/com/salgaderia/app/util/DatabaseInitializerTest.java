package com.salgaderia.app.util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DatabaseInitializerTest {
    @Test void removeBancoEParametrosDaUrlConfigurada() {
        assertEquals("jdbc:mysql://localhost:3306/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Fortaleza&characterEncoding=UTF-8",
                DatabaseInitializer.urlServidor("jdbc:mysql://localhost:3306/salgaderia_db?useSSL=true"));
    }

    @Test void rejeitaUrlNaoMysqlOuComCredenciaisEmbutidas() {
        assertThrows(IllegalArgumentException.class, () -> DatabaseInitializer.urlServidor("jdbc:h2:mem:test"));
        assertThrows(IllegalArgumentException.class, () -> DatabaseInitializer.urlServidor("jdbc:mysql://root:senha@localhost/db"));
    }
}
