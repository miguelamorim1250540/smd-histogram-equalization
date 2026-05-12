package ThreadPool;

import core.HistogramEqualizer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicIntegerArray;

public class ThreadPoolEqualizer implements HistogramEqualizer {
    private final int cores;

    // Inicia com o numero total de cores do pc
    public ThreadPoolEqualizer() {
        this.cores = Runtime.getRuntime().availableProcessors();
    }

    // Para conseguir variar nos testes
    public ThreadPoolEqualizer(int cores) {
        this.cores = cores;
    }

    @Override
    public int[][] equalize(int[][] imagem) {
        int alt = imagem.length;
        int larg = imagem[0].length;
        int totalPixeis = alt * larg;
        int tamBloco = Math.max(1, alt / (cores * 4)); 

        AtomicIntegerArray hist = new AtomicIntegerArray(256);
        ExecutorService pool = Executors.newFixedThreadPool(cores);

        // Manda os blocos de linhas para o pool contar
        for (int y = 0; y < alt; y += tamBloco) {
            final int inicio = y;
            final int fim = Math.min(alt, y + tamBloco);
            pool.execute(() -> {
                for (int row = inicio; row < fim; row++) {
                    for (int col = 0; col < larg; col++) {
                        hist.incrementAndGet(imagem[row][col]);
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

        // CDF sequencial
        int[] cdf = new int[256];
        cdf[0] = hist.get(0);
        for (int i = 1; i < 256; i++) {
            cdf[i] = cdf[i - 1] + hist.get(i);
        }

        int minCdf = 0;
        for (int i = 0; i < 256; i++) {
            if (cdf[i] > 0) {
                minCdf = cdf[i];
                break;
            }
        }

        // Segundo pool para remapear os pixeis
        int[][] res = new int[alt][larg];
        ExecutorService pool2 = Executors.newFixedThreadPool(cores);
        final int cdfMinimo = minCdf;

        for (int y = 0; y < alt; y += tamBloco) {
            final int inicio = y;
            final int fim = Math.min(alt, y + tamBloco);
            pool2.execute(() -> {
                for (int row = inicio; row < fim; row++) {
                    for (int col = 0; col < larg; col++) {
                        int val = imagem[row][col];
                        res[row][col] = Math.round((float)(cdf[val] - cdfMinimo) / (totalPixeis - cdfMinimo) * 255);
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

        return res;
    }
}