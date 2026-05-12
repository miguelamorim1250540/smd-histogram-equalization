package sequential;

import core.HistogramEqualizer;

public class SequentialEqualizer implements HistogramEqualizer {
    @Override
    public int[][] equalize(int[][] imagem) {
        int alt = imagem.length;
        int larg = imagem[0].length; 
        int totalPixeis = alt * larg;

        // Contagem simples dos tons de cinza
        int[] hist = new int[256];
        for (int y = 0; y < alt; y++) {
            for (int x = 0; x < larg; x++) {
                hist[imagem[y][x]]++;
            }
        }

        // Fazer a soma acumulada (CDF)
        int[] cdf = new int[256];
        cdf[0] = hist[0];
        for (int i = 1; i < 256; i++) {
            cdf[i] = cdf[i - 1] + hist[i];
        }

        // Descobrir o primeiro valor maior que zero
        int minCdf = 0;
        for (int i = 0; i < 256; i++) {
            if (cdf[i] > 0) {
                minCdf = cdf[i];
                break;
            }
        }

        // Aplicar a formula para criar a imagem final
        int[][] res = new int[alt][larg];
        for (int y = 0; y < alt; y++) {
            for (int x = 0; x < larg; x++) {
                int val = imagem[y][x];
                res[y][x] = Math.round((float)(cdf[val] - minCdf) / (totalPixeis - minCdf) * 255);
            }
        }

        return res;
    }
}
