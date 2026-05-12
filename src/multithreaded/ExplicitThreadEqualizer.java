package multithreaded;

import core.HistogramEqualizer;
import java.util.concurrent.atomic.AtomicIntegerArray;

public class ExplicitThreadEqualizer implements HistogramEqualizer {
    private final int cores;

    // Construtor normal para correr com os nucleos todos
    public ExplicitThreadEqualizer() {
        this.cores = Runtime.getRuntime().availableProcessors();
    }

    // Construtor para forcar o numero de threads nos testes
    public ExplicitThreadEqualizer(int cores) {
        this.cores = cores;
    }

    @Override
    public int[][] equalize(int[][] imagem) {
        int alt = imagem.length;
        int larg = imagem.length;
        int totalPixeis = alt * larg;
        int linhasPorThread = alt / cores;

        // Array atomico para nao dar asneira com as escritas concorrentes
        AtomicIntegerArray hist = new AtomicIntegerArray(256);
        Thread[] t = new Thread[cores];

        // Lança as threads para contar os pixeis por fatias
        for (int i = 0; i < cores; i++) {
            final int id = i;
            final int inicio = id * linhasPorThread;
            final int fim = (id == cores - 1) ? alt : inicio + linhasPorThread;

            t[id] = new Thread(() -> {
                for (int y = inicio; y < fim; y++) {
                    for (int x = 0; x < larg; x++) {
                        int pixel = imagem[y][x];
                        hist.incrementAndGet(pixel);
                    }
                }
            });
            t[id].start();
        }

        // Bloqueio obrigatorio para esperar pelo histograma
        try {
            for (Thread thread : t) thread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Calcula a cdf acumulada em sequencial puro
        int[] cdf = new int[256];
        cdf[0] = hist.get(0);
        for (int i = 1; i < 256; i++) {
            cdf[i] = cdf[i - 1] + hist.get(i);
        }

        int cdfMinimo = 0;
        for (int i = 0; i < 256; i++) {
            if (cdf[i] > 0) {
                cdfMinimo = cdf[i];
                break;
            }
        }

        // Mapeia os novos valores para a matriz final
        int[][] res = new int[alt][larg];
        final int minCdf = cdfMinimo;

        for (int i = 0; i < cores; i++) {
            final int inicio = i * linhasPorThread;
            final int fim = (i == cores - 1) ? alt : inicio + linhasPorThread;

            t[i] = new Thread(() -> {
                for (int y = inicio; y < fim; y++) {
                    for (int x = 0; x < larg; x++) {
                        int val = imagem[y][x];
                        res[y][x] = Math.round((float)(cdf[val] - minCdf) / (totalPixeis - minCdf) * 255);
                    }
                }
            });
            t[i].start();
        }

        // Espera pelo fim do mapeamento antes de devolver a imagem
        try {
            for (Thread thread : t) thread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        return res;
    }
}