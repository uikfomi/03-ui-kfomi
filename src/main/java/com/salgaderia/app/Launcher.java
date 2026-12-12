package com.salgaderia.app;

import java.net.URL;
import java.net.URLClassLoader;
import java.util.Locale;

/** Seleciona os recursos nativos JavaFX antes de carregar a aplicação. */
public class Launcher {
    static String plataforma(String sistema, String arquitetura) {
        String os = sistema.toLowerCase(Locale.ROOT);
        String arch = arquitetura.toLowerCase(Locale.ROOT);
        boolean x64 = arch.equals("amd64") || arch.equals("x86_64");
        boolean arm64 = arch.equals("aarch64") || arch.equals("arm64");
        if (os.contains("mac") || os.contains("darwin")) {
            if (arm64) return "mac-aarch64";
            if (x64) return "mac";
        } else if (os.startsWith("windows") && x64) return "win";
        else if (os.startsWith("linux") && x64) return "linux";
        throw new IllegalStateException("Plataforma JavaFX não suportada: " + sistema + " / " + arquitetura);
    }

    public static void main(String[] args) throws Exception {
        URL origem = Launcher.class.getProtectionDomain().getCodeSource().getLocation();
        // O IDE/Maven já utiliza os recursos da plataforma no classpath.
        if (!origem.getPath().endsWith(".jar")) {
            Main.main(args);
            return;
        }
        String plataforma = plataforma(System.getProperty("os.name"), System.getProperty("os.arch"));
        ClassLoader loader = new URLClassLoader(new URL[]{origem}, ClassLoader.getPlatformClassLoader()) {
            @Override public URL findResource(String nome) {
                if (!nome.contains("/") && (nome.endsWith(".so") || nome.endsWith(".dll")
                        || nome.endsWith(".dylib") || nome.endsWith(".jnilib"))) {
                    return super.findResource("natives/" + plataforma + "/" + nome);
                }
                return super.findResource(nome);
            }
        };
        Thread.currentThread().setContextClassLoader(loader);
        loader.loadClass("com.salgaderia.app.Main").getMethod("main", String[].class)
                .invoke(null, (Object) args);
    }
}
