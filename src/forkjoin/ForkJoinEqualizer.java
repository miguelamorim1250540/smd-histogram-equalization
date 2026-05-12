package forkjoin;

import core.HistogramEqualizer;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveAction;
import java.util.concurrent.atomic.AtomicIntegerArray;

public class ForkJoinEqualizer implements HistogramEqualizer {
    private final ForkJoinPool pool;
    private static final int THRESHOLD = 64; // Número mínimo de linhas para dividir a tarefa

    public ForkJoinEqualizer() {
        this.pool = new ForkJoinPool();
    }

    @Override
    public int[][] equalize(int[][] image) {
        int height = image.length;
        int width = image[0].length;
        int totalPixels = height * width;

        // --- FASE 1: Histograma ---
        AtomicIntegerArray atomicHist = new AtomicIntegerArray(256);
        pool.invoke(new HistogramTask(image, 0, height, width, atomicHist));

        // --- FASE 2: Sequencial ---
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

        // --- FASE 3: Mapeamento ---
        int[][] equalizedImage = new int[height][width];
        pool.invoke(new MapTask(image, equalizedImage, 0, height, width, cdf, cdfMin, totalPixels));

        return equalizedImage;
    }

    private static class HistogramTask extends RecursiveAction {
        private final int[][] image;
        private final int start, end, width;
        private final AtomicIntegerArray atomicHist;

        HistogramTask(int[][] image, int start, int end, int width, AtomicIntegerArray atomicHist) {
            this.image = image; this.start = start; this.end = end; this.width = width; this.atomicHist = atomicHist;
        }

        @Override
        protected void compute() {
            if ((end - start) <= THRESHOLD) {
                for (int y = start; y < end; y++) {
                    for (int x = 0; x < width; x++) {
                        atomicHist.incrementAndGet(image[y][x]);
                    }
                }
            } else {
                int mid = (start + end) / 2;
                invokeAll(new HistogramTask(image, start, mid, width, atomicHist),
                          new HistogramTask(image, mid, end, width, atomicHist));
            }
        }
    }

    private static class MapTask extends RecursiveAction {
        private final int[][] image;
        private final int[][] output;
        private final int start, end, width, cdfMin, totalPixels;
        private final int[] cdf;

        MapTask(int[][] image, int[][] output, int start, int end, int width, int[] cdf, int cdfMin, int totalPixels) {
            this.image = image; this.output = output; this.start = start; this.end = end;
            this.width = width; this.cdf = cdf; this.cdfMin = cdfMin; this.totalPixels = totalPixels;
        }

        @Override
        protected void compute() {
            if ((end - start) <= THRESHOLD) {
                for (int y = start; y < end; y++) {
                    for (int x = 0; x < width; x++) {
                        int val = image[y][x];
                        output[y][x] = Math.round((float)(cdf[val] - cdfMin) / (totalPixels - cdfMin) * 255);
                    }
                }
            } else {
                int mid = (start + end) / 2;
                invokeAll(new MapTask(image, output, start, mid, width, cdf, cdfMin, totalPixels),
                          new MapTask(image, output, mid, end, width, cdf, cdfMin, totalPixels));
            }
        }
    }
}
