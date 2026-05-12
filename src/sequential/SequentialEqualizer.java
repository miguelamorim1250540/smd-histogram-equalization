package sequential;

import core.HistogramEqualizer;

public class SequentialEqualizer implements HistogramEqualizer {
    @Override
    public int[][] equalize(int[][] image) {
        int height = image.length;
        int width = image[0].length; // Correção de segurança para matrizes
        int totalPixels = height * width;

        // Fase 1: Calcular Histograma
        int[] histogram = new int[256];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                histogram[image[y][x]]++;
            }
        }

        // Fase 2: Calcular Histograma Acumulado (CDF)
        int[] cdf = new int[256];
        cdf[0] = histogram[0];
        for (int i = 1; i < 256; i++) {
            cdf[i] = cdf[i - 1] + histogram[i];
        }

        // Encontrar o menor valor diferente de zero na CDF
        int cdfMin = 0;
        for (int i = 0; i < 256; i++) {
            if (cdf[i] > 0) {
                cdfMin = cdf[i];
                break;
            }
        }

        // Fase 3: Mapeamento dos novos píxeis
        int[][] equalizedImage = new int[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int val = image[y][x];
                equalizedImage[y][x] = Math.round((float)(cdf[val] - cdfMin) / (totalPixels - cdfMin) * 255);
            }
        }

        return equalizedImage;
    }
}
