package core;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

public class ImageUtils {
    
    // Carrega a imagem e passa para matriz em tons de cinzento
    public static int[][] loadImage(String caminho) throws Exception {
        BufferedImage img = ImageIO.read(new File(caminho));
        int larg = img.getWidth();
        int alt = img.getHeight();
        int[][] cinzento = new int[alt][larg];

        for (int y = 0; y < alt; y++) {
            for (int x = 0; x < larg; x++) {
                int rgb = img.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                
                // Converte usando os pesos padrão de luminosidade
                cinzento[y][x] = (int) (0.299 * r + 0.587 * g + 0.114 * b);
            }
        }
        return cinzento;
    }

    // Grava a matriz final de volta para um ficheiro de imagem
    public static void saveImage(int[][] matrizCinzento, String caminhoSaida) throws Exception {
        int alt = matrizCinzento.length;
        int larg = matrizCinzento[0].length;
        BufferedImage img = new BufferedImage(larg, alt, BufferedImage.TYPE_BYTE_GRAY);

        for (int y = 0; y < alt; y++) {
            for (int x = 0; x < larg; x++) {
                // Garante que o valor nao sai dos limites de 0 a 255
                int pixel = Math.min(255, Math.max(0, matrizCinzento[y][x]));
                int rgb = (pixel << 16) | (pixel << 8) | pixel;
                img.setRGB(x, y, rgb);
            }
        }
        ImageIO.write(img, "png", new File(caminhoSaida));
    }
}