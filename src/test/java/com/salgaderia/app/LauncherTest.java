package com.salgaderia.app;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LauncherTest {
    @Test
    void selecionaArquiteturaDaPlataforma() {
        assertEquals("mac", Launcher.plataforma("Mac OS X", "x86_64"));
        assertEquals("mac-aarch64", Launcher.plataforma("Mac OS X", "aarch64"));
        assertEquals("mac-aarch64", Launcher.plataforma("Darwin", "arm64"));
        assertEquals("win", Launcher.plataforma("Windows 11", "amd64"));
        assertEquals("linux", Launcher.plataforma("Linux", "amd64"));
        assertThrows(IllegalStateException.class, () -> Launcher.plataforma("Linux", "aarch64"));
    }
}
