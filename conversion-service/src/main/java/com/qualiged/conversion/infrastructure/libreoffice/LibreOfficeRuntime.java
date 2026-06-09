package com.qualiged.conversion.infrastructure.libreoffice;

import com.qualiged.conversion.config.ConversionProperties;
import com.qualiged.conversion.exception.ConversionEngineException;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Garde un LibreOffice headless actif pour éviter un cold start à chaque {@code --convert-to}
 * (souvent 30–90 s en conteneur Docker). Les conversions passent par un verrou : LO n'est pas thread-safe.
 */
@Slf4j
@Component
public class LibreOfficeRuntime {

    private final ConversionProperties properties;
    private final ReentrantLock conversionLock = new ReentrantLock(true);
    private final Path profileDirectory;

    private Process listenerProcess;
    private volatile boolean listenerReady;

    public LibreOfficeRuntime(ConversionProperties properties) {
        this.properties = properties;
        this.profileDirectory = Path.of(properties.getLibreofficeProfileDirectory()).toAbsolutePath().normalize();
    }

    public void warmUpOnStartup() {
        if (!properties.isLibreofficeListenerEnabled()) {
            log.info("LibreOffice listener disabled (conversion.libreoffice-listener-enabled=false)");
            return;
        }
        Thread starter = new Thread(this::startListenerAndWait, "libreoffice-listener-start");
        starter.setDaemon(true);
        starter.start();
    }

    public void runExclusive(Runnable conversion) {
        conversionLock.lock();
        try {
            ensureListenerIfEnabled();
            conversion.run();
        } finally {
            conversionLock.unlock();
        }
    }

    public List<String> baseSofficePrefix() {
        List<String> cmd = new ArrayList<>();
        cmd.add(properties.getLibreofficePath());
        cmd.add("-env:UserInstallation=" + profileDirectoryToEnvUrl(profileDirectory));
        cmd.add("--headless");
        cmd.add("--nologo");
        cmd.add("--nofirststartwizard");
        cmd.add("--norestore");
        cmd.add("--nodefault");
        cmd.add("--nolockcheck");
        return cmd;
    }

    public Path profileDirectory() {
        return profileDirectory;
    }

    public boolean isListenerReady() {
        return listenerReady;
    }

    private void ensureListenerIfEnabled() {
        if (!properties.isLibreofficeListenerEnabled()) {
            return;
        }
        if (listenerProcess != null && listenerProcess.isAlive() && listenerReady) {
            return;
        }
        startListenerAndWait();
    }

    private synchronized void startListenerAndWait() {
        if (listenerProcess != null && listenerProcess.isAlive() && listenerReady) {
            return;
        }
        stopListenerQuietly();
        try {
            Files.createDirectories(profileDirectory);
        } catch (IOException e) {
            throw new ConversionEngineException("Impossible de créer le profil LibreOffice: " + profileDirectory, e);
        }

        List<String> cmd = new ArrayList<>(baseSofficePrefix());
        cmd.add("--invisible");
        cmd.add("--accept=socket,host=127.0.0.1,port="
                + properties.getLibreofficeListenerPort() + ";urp;StarOffice.ServiceManager");

        log.info("Démarrage du listener LibreOffice (port {}, profil {})",
                properties.getLibreofficeListenerPort(), profileDirectory);
        try {
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            listenerProcess = pb.start();
            drainListenerOutputAsync(listenerProcess);

            int warmup = Math.max(0, properties.getLibreofficeListenerWarmupSeconds());
            if (warmup > 0) {
                Thread.sleep(warmup * 1000L);
            }
            if (!listenerProcess.isAlive()) {
                throw new ConversionEngineException("Le listener LibreOffice s'est arrêté pendant l'initialisation");
            }
            listenerReady = true;
            log.info("Listener LibreOffice prêt (les conversions réutilisent cette instance)");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ConversionEngineException("Interruption pendant le démarrage LibreOffice", e);
        } catch (IOException e) {
            throw new ConversionEngineException("Impossible de démarrer LibreOffice: " + e.getMessage(), e);
        }
    }

    private void drainListenerOutputAsync(Process process) {
        Thread t = new Thread(() -> {
            try {
                byte[] out = process.getInputStream().readAllBytes();
                if (out.length > 0) {
                    log.debug("LibreOffice listener: {}", truncate(new String(out, StandardCharsets.UTF_8)));
                }
            } catch (IOException ignored) {
                // best-effort
            }
        }, "libreoffice-listener-log");
        t.setDaemon(true);
        t.start();
    }

    @PreDestroy
    public void shutdown() {
        stopListenerQuietly();
    }

    private void stopListenerQuietly() {
        listenerReady = false;
        if (listenerProcess == null) {
            return;
        }
        Process p = listenerProcess;
        listenerProcess = null;
        if (!p.isAlive()) {
            return;
        }
        log.info("Arrêt du listener LibreOffice");
        p.destroy();
        try {
            if (!p.waitFor(10, TimeUnit.SECONDS)) {
                p.destroyForcibly();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            p.destroyForcibly();
        }
    }

    private static String profileDirectoryToEnvUrl(Path profileDir) {
        String path = profileDir.toAbsolutePath().normalize().toString().replace('\\', '/');
        if (path.startsWith("//")) {
            return "file:" + path;
        }
        if (!path.startsWith("/")) {
            path = "/" + path;
        }
        return "file://" + path;
    }

    private static String truncate(String s) {
        if (s == null) {
            return "";
        }
        return s.length() > 500 ? s.substring(0, 500) + "…" : s;
    }
}
