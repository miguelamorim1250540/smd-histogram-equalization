package forkjoin;

import core.HistogramEqualizer;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveAction;
import java.util.concurrent.atomic.AtomicIntegerArray;

public class ForkJoinEqualizer implements HistogramEqualizer {
    private final ForkJoinPool pool;
    
    // Limite de linhas para parar de dividir a tarefa (threshold)
    private static final int LIMITE_LINHAS = 64; 

    public ForkJoinEqualizer() {
        this.pool = new ForkJoinPool();
    }

    @Override
    public int[][] equalize(int[][] imagem) {
        int alt = imagem.length;
        int larg = imagem.length;
        int totalPixeis = alt * larg;

        // Fase 1: Disparar contagem do histograma recursivo
        AtomicIntegerArray histAtomico = new AtomicIntegerArray(256);
        pool.invoke(new TarefaHistograma(imagem, 0, alt, larg, histAtomico));

        // Fase 2: Calcular a CDF em sequencial (obrigatorio devido a dependencia)
        int[] cdf = new int[256];
        cdf[0] = histAtomico.get(0);
        for (int i = 1; i < 256; i++) {
            cdf[i] = cdf[i - 1] + histAtomico.get(i);
        }


        int cdfMinimo = 0;
        for (int i = 0; i < 256; i++) {
            if (cdf[i] > 0) {
                cdfMinimo = cdf[i];
                break;
            }
        }

        // Fase 3: Disparar mapeamento da nova imagem em paralelo
        int[][] res = new int[alt][larg];
        pool.invoke(new TarefaMapeamento(imagem, res, 0, alt, larg, cdf, cdfMinimo, totalPixeis));

        return res;
    }

    // Classe para dividir o histograma a meio recursivamente
    private static class TarefaHistograma extends RecursiveAction {
        private final int[][] img;
        private final int inicio, fim, larg;
        private final AtomicIntegerArray h;

        TarefaHistograma(int[][] img, int inicio, int fim, int larg, AtomicIntegerArray h) {
            this.img = img; this.inicio = inicio; this.fim = fim; this.larg = larg; this.h = h;
        }

        @Override
        protected void compute() {
            // Se o bloco for pequeno, processa direto
            if ((fim - inicio) <= LIMITE_LINHAS) {
                for (int y = inicio; y < fim; y++) {
                    for (int x = 0; x < larg; x++) {
                        h.incrementAndGet(img[y][x]);
                    }
                }
            } else {
                // Senão parte a tarefa ao meio (Dividir para Conquistar)
                int meio = (inicio + fim) / 2;
                invokeAll(new TarefaHistograma(img, inicio, meio, larg, h),
                          new TarefaHistograma(img, meio, fim, larg, h));
            }
        }
    }

    // Classe para dividir o mapeamento final a meio recursivamente
    private static class TarefaMapeamento extends RecursiveAction {
        private final int[][] img;
        private final int[][] out;
        private final int inicio, fim, larg, cdfMin, totalPixeis;
        private final int[] cdfMatriz;

        TarefaMapeamento(int[][] img, int[][] out, int inicio, int fim, int larg, int[] cdfMatriz, int cdfMin, int totalPixeis) {
            this.img = img; this.out = out; this.inicio = inicio; this.fim = fim;
            this.larg = larg; this.cdfMatriz = cdfMatriz; this.cdfMin = cdfMin; this.totalPixeis = totalPixeis;
        }

        @Override
        protected void compute() {
            // Se o bloco for pequeno, faz as contas direto
            if ((fim - inicio) <= LIMITE_LINHAS) {
                for (int y = inicio; y < fim; y++) {
                    for (int x = 0; x < larg; x++) {
                        int val = img[y][x];
                        out[y][x] = Math.round((float)(cdfMatriz[val] - cdfMin) / (totalPixeis - cdfMin) * 255);
                    }
                }
            } else {
                // Partição recursiva das faixas de linhas
                int meio = (inicio + fim) / 2;
                invokeAll(new TarefaMapeamento(img, out, inicio, meio, larg, cdfMatriz, cdfMin, totalPixeis),
                          new TarefaMapeamento(img, out, meio, fim, larg, cdfMatriz, cdfMin, totalPixeis));
            }
        }
    }
}