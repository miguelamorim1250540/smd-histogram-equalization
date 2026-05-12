package ThreadPool;

import core.HistogramEqualizer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicIntegerArray;

public class ThreadPoolEqualizer implements HistogramEqualizer {
    private final int numThreads;

    public ThreadPoolEqualizer() {
        this.numThreads = Runtime.getRuntime().availableProcessors();
    }

    @Override
    public int[][] equalize(int[][] image) {
        int height = image.length;
        int width = image[0].length;
        int totalPixels = height * width;
        int rowsPerTask = Math.max(1, height / (numThreads * 4)); // Divide em mais blocos para melhor balanceamento

        AtomicIntegerArray atomicHist = new AtomicIntegerArray(256);
        ExecutorService pool = Executors.newFixedThreadPool(numThreads);

        // --- FASE 1: Histograma Paralelo ---
        for (int y = 0; y < height; y += rowsPerTask) {
            final int startRow = y;
            final int endRow = Math.min(height, y + rowsPerTask);
            pool.execute(() -> {
                for (int row = startRow; row < endRow; row++) {
                    for (int col = 0; col < width; col++) {
                        atomicHist.incrementAndGet(image[row][col]);
                    }
                }
            });
        }

        pool.shutdown();
        try {
            pool.awaitTermination(1, TimeUnit.HOURS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // --- FASE 2: Histograma Acumulado (Sequencial) ---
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
        ExecutorService pool2 = Executors.newFixedThreadPool(numThreads);
        final int finalCdfMin = cdfMin;

        for (int y = 0; y < height; y += rowsPerTask) {
            final int startRow = y;
            final int endRow = Math.min(height, y + rowsPerTask);
            pool2.execute(() -> {
                for (int row = startRow; row < endRow; row++) {
                    for (int col = 0; col < width; col++) {
                        int val = image[row][col];
                        equalizedImage[row][col] = Math.round((float)(cdf[val] - finalCdfMin) / (totalPixels - finalCdfMin) * 255);
                    }
                }
            });
        }

        pool2.shutdown();
        try {
            pool2.awaitTermination(1, TimeUnit.HOURS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        return equalizedImage;
    }
}
