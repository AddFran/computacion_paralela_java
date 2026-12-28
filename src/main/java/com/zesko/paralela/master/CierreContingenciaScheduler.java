package com.zesko.paralela.master;

import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Profile("master")
public class CierreContingenciaScheduler {

    private final TaskTracker taskTracker;
    private final ResultConsolidator resultConsolidator;

    private int ultimoConteo = -1;
    private int ciclosSinCambio = 0;

    public CierreContingenciaScheduler(
            TaskTracker taskTracker,
            ResultConsolidator resultConsolidator) {
        this.taskTracker = taskTracker;
        this.resultConsolidator = resultConsolidator;
    }

    @Scheduled(fixedDelay = 15000, initialDelay = 30000)
    public void verificarCierrePorInactividad() {
        if (!taskTracker.isLoteCerrado() || taskTracker.getPendientes() == 0) {
            return;
        }

        int actual = taskTracker.getTotalResultados();
        if (actual > 0 && actual == ultimoConteo) {
            ciclosSinCambio++;
            if (ciclosSinCambio >= 2) {
                resultConsolidator.consolidarParcialPorCierre("inactividad-post-drenado");
            }
        } else {
            ultimoConteo = actual;
            ciclosSinCambio = 0;
        }
    }
}