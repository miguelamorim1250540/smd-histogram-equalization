package core;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

public class ImageUtils {
    public static int[][] loadImage(String path) throws Exception {
        BufferedImage img = ImageIO.read(new File(path));
        int width = img.getWidth();
        int height = img.getHeight();
        int[][] grayscale = new int[height][width];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = img.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                // Fórmula oficial de luminosidade (NTSC)
                grayscale[y][x] = (int) (0.299 * r + 0.587 * g + 0.114 * b);
            }
        }
        return grayscale;
    }

    public static void saveImage(int[][] grayscale, String outputPath) throws Exception {
        int height = grayscale.length;
        int width = grayscale[0].length;
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int val = Math.min(255, Math.max(0, grayscale[y][x]));
                int rgb = (val << 16) | (val << 8) | val;
                img.setRGB(x, y, rgb);
            }
        }
        ImageIO.write(img, "png", new File(outputPath));
    }
}
