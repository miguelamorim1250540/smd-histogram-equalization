package async;

import core.HistogramEqualizer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicIntegerArray;

public class CompletableFutureEqualizer implements HistogramEqualizer {
    private final int numThreads;

    public CompletableFutureEqualizer() {
        this.numThreads = Runtime.getRuntime().availableProcessors();
    }

    @Override
    public int[][] equalize(int[][] image) {
        int height = image.length;
        int width = image[0].length;
        int totalPixels = height * width;
        int rowsPerTask = Math.max(1, height / numThreads);

        AtomicIntegerArray atomicHist = new AtomicIntegerArray(256);
        List<CompletableFuture<Void>> histFutures = new ArrayList<>();

        // 1. Disparar tarefas assíncronas para o histograma
        for (int i = 0; i < numThreads; i++) {
            final int startRow = i * rowsPerTask;
            final int endRow = (i == numThreads - 1) ? height : startRow + rowsPerTask;

            histFutures.add(CompletableFuture.runAsync(() -> {
                for (int y = startRow; y < endRow; y++) {
                    for (int x = 0; x < width; x++) {
                        atomicHist.incrementAndGet(image[y][x]);
                    }
                }
            }));
        }

        // 2. Encadeamento assíncrono: Esperar histogramas -> Processar CDF -> Mapear Imagem
        int[][] equalizedImage = new int[height][width];

        CompletableFuture.allOf(histFutures.toArray(new CompletableFuture[0]))
            .thenApply(v -> {
                int[] cdf = new int[256];
                cdf[0] = atomicHist.get(0);
                for (int j = 1; j < 256; j++) {
                    cdf[j] = cdf[j - 1] + atomicHist.get(j);
                }
                return cdf;
            })
            .thenAccept(cdf -> {
                int cdfMin = 0;
                for (int i = 0; i < 256; i++) {
                    if (cdf[i] > 0) {
                        cdfMin = cdf[i];
                        break;
                    }
                }

                List<CompletableFuture<Void>> mapFutures = new ArrayList<>();
                final int finalCdfMin = cdfMin;

                for (int i = 0; i < numThreads; i++) {
                    final int startRow = i * rowsPerTask;
                    final int endRow = (i == numThreads - 1) ? height : startRow + rowsPerTask;

                    mapFutures.add(CompletableFuture.runAsync(() -> {
                        for (int y = startRow; y < endRow; y++) {
                            for (int x = 0; x < width; x++) {
                                int val = image[y][x];
                                equalizedImage[y][x] = Math.round((float)(cdf[val] - finalCdfMin) / (totalPixels - finalCdfMin) * 255);
                            }
                        }
                    }));
                }
                CompletableFuture.allOf(mapFutures.toArray(new CompletableFuture[0])).join();
            }).join(); // Bloqueio final estritamente necessário para garantir o retorno dos dados da imagem

        return equalizedImage;
    }
}
