package async;

import core.HistogramEqualizer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicIntegerArray;

public class CompletableFutureEqualizer implements HistogramEqualizer {
    private final int cores;

    // Usa os cores todos por defeito
    public CompletableFutureEqualizer() {
        this.cores = Runtime.getRuntime().availableProcessors();
    }

    // Para o script conseguir mudar os cores nos testes
    public CompletableFutureEqualizer(int cores) {
        this.cores = cores;
    }

    @Override
    public int[][] equalize(int[][] imagem) {
        int alt = imagem.length;
        int larg = imagem[0].length;
        int totalPixeis = alt * larg;
        int saltoLinhas = Math.max(1, alt / cores);

        // Array atomico para nao dar asneira na contagem das threads
        AtomicIntegerArray hist = new AtomicIntegerArray(256);
        List<CompletableFuture<Void>> listaHist = new ArrayList<>();

        // Lança as tarefas assincronas para contar os pixeis
        for (int i = 0; i < cores; i++) {
            final int id = i;
            final int inicio = id * saltoLinhas;
            final int fim = (id == cores - 1) ? alt : inicio + saltoLinhas;

            listaHist.add(CompletableFuture.runAsync(() -> {
                for (int y = inicio; y < fim; y++) {
                    for (int x = 0; x < larg; x++) {
                        hist.incrementAndGet(imagem[y][x]);
                    }
                }
            }));
        }

        int[][] res = new int[alt][larg];

        // Quando a contagem acabar, faz a CDF e depois o mapeamento
        CompletableFuture.allOf(listaHist.toArray(new CompletableFuture[0]))
            .thenApply(v -> {
                int[] cdfLocal = new int[256];
                cdfLocal[0] = hist.get(0);
                for (int j = 1; j < 256; j++) {
                    cdfLocal[j] = cdfLocal[j - 1] + hist.get(j);
                }
                return cdfLocal;
            })
            .thenAccept(cdf -> {
                int minCdf = 0;
                for (int i = 0; i < 256; i++) {
                    if (cdf[i] > 0) {
                        minCdf = cdf[i];
                        break;
                    }
                }

                List<CompletableFuture<Void>> listaMap = new ArrayList<>();
                final int cdfMinimo = minCdf;

                // Divide o mapeamento final por fatias
                for (int i = 0; i < cores; i++) {
                    final int id = i;
                    final int inicio = id * saltoLinhas;
                    final int fim = (id == cores - 1) ? alt : inicio + saltoLinhas;

                    listaMap.add(CompletableFuture.runAsync(() -> {
                        for (int y = inicio; y < fim; y++) {
                            for (int x = 0; x < larg; x++) {
                                int val = imagem[y][x];
                                res[y][x] = Math.round((float)(cdf[val] - cdfMinimo) / (totalPixeis - cdfMinimo) * 255);
                            }
                        }
                    }));
                }
                // Espera que o mapeamento acabe
                CompletableFuture.allOf(listaMap.toArray(new CompletableFuture[0])).join();
            }).join(); // Bloqueio final obrigatorio para nao retornar a matriz vazia

        return res;
    }
}
