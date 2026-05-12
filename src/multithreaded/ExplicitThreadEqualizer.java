package multithreaded;

import core.HistogramEqualizer;
import java.util.concurrent.atomic.AtomicIntegerArray;

public class ExplicitThreadEqualizer implements HistogramEqualizer {
    private final int numThreads;

    public ExplicitThreadEqualizer() {
        // Usa por defeito o número de núcleos lógicos do teu processador
        this.numThreads = Runtime.getRuntime().availableProcessors();
    }

    @Override
    public int[][] equalize(int[][] image) {
        int height = image.length;
        int width = image[0].length;
        int totalPixels = height * width;
        int rowsPerThread = height / numThreads;

        // --- FASE 1: Histograma Paralelo com Atómicos ---
        AtomicIntegerArray atomicHist = new AtomicIntegerArray(256);
        Thread[] threads = new Thread[numThreads];

        for (int i = 0; i < numThreads; i++) {
            final int threadId = i;
            final int startRow = threadId * rowsPerThread;
            final int endRow = (threadId == numThreads - 1) ? height : startRow + rowsPerThread;

            threads[i] = new Thread(() -> {
                for (int y = startRow; y < endRow; y++) {
                    for (int x = 0; x < width; x++) {
                        int pixelVal = image[y][x];
                        atomicHist.incrementAndGet(pixelVal);
                    }
                }
            });
            threads[i].start();
        }

        // Barreira de Sincronização: Esperar pelo fim da contagem
        try {
            for (Thread t : threads) t.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // --- FASE 2: Histograma Acumulado (Sequencial por Natureza) ---
        int[] cdf = new int[256];
        cdf[0] = atomicHist.get(0);
        for (int i = 1; i < 256; i++) {
            cdf[i] = cdf[i - 1] + atomicHist.get(i);
        }

        int cdfMin = 0;
        for (int i = 0; i < 256; i++) {
            if (cdf[i] > 0) {
                cdfMin = cdf[i];
                break;
            }
        }

        // --- FASE 3: Mapeamento Paralelo ---
        int[][] equalizedImage = new int[height][width];
        final int finalCdfMin = cdfMin;

        for (int i = 0; i < numThreads; i++) {
            final int startRow = i * rowsPerThread;
            final int endRow = (i == numThreads - 1) ? height : startRow + rowsPerThread;

            threads[i] = new Thread(() -> {
                for (int y = startRow; y < endRow; y++) {
                    for (int x = 0; x < width; x++) {
                        int val = image[y][x];
                        equalizedImage[y][x] = Math.round((float)(cdf[val] - finalCdfMin) / (totalPixels - finalCdfMin) * 255);
                    }
                }
            });
            threads[i].start();
        }

        // Segunda Barreira de Sincronização: Esperar pelo fim do mapeamento
        try {
            for (Thread t : threads) t.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        return equalizedImage;
    }
}
