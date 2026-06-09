package com.qualiged.conversion.config;

import com.qualiged.conversion.infrastructure.libreoffice.LibreOfficeConversionEngine;
import com.qualiged.conversion.infrastructure.libreoffice.LibreOfficeRuntime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LibreOfficeStartupListener {

    private final LibreOfficeRuntime libreOfficeRuntime;
    private final LibreOfficeConversionEngine libreOfficeConversionEngine;

    @EventListener(ApplicationReadyEvent.class)
    public void warmLibreOffice() {
        libreOfficeRuntime.warmUpOnStartup();
        Thread warmup = new Thread(this::runWarmupWhenListenerReady, "libreoffice-warmup-convert");
        warmup.setDaemon(true);
        warmup.start();
    }

    private void runWarmupWhenListenerReady() {
        for (int i = 0; i < 90; i++) {
            if (libreOfficeRuntime.isListenerReady()) {
                libreOfficeConversionEngine.runWarmupConversion();
                return;
            }
            try {
                Thread.sleep(1000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        log.warn("LibreOffice warmup skipped: listener not ready after 90s");
    }
}
