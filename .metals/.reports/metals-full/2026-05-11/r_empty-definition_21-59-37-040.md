error id: file:///C:/Users/Miguel/OneDrive/Documentos/GitHub/smd-histogram-equalization/src/BenchmarkRunner.java:
file:///C:/Users/Miguel/OneDrive/Documentos/GitHub/smd-histogram-equalization/src/BenchmarkRunner.java
empty definition using pc, found symbol in pc: 
empty definition using semanticdb
empty definition using fallback
non-local guesses:

offset: 1243
uri: file:///C:/Users/Miguel/OneDrive/Documentos/GitHub/smd-histogram-equalization/src/BenchmarkRunner.java
text:
```scala
import core.ImageUtils;
import sequential.SequentialEqualizer;
import java.io.File;

public class BenchmarkRunner {
    public static void main(String[] args) {
        try {
            // Garante que as pastas de output existem
            new File("dataset").mkdirs();
            new File("output").mkdirs();

            System.out.println("=== Teste de Equalização de Histograma ===");
            System.out.println("Por favor, coloca uma imagem chamada 'teste.png' dentro da pasta 'dataset'.");

            String inputPath = "dataset/teste.png";
            String outputPath = "output/resultado_sequencial.png";

            if (!new File(inputPath).exists()) {
                System.out.println("Aviso: Imagem '" + inputPath + "' não encontrada. Coloca lá uma imagem para testar.");
                return;
            }

            int[][] image = ImageUtils.loadImage(inputPath);
            System.out.println("Imagem carregada com sucesso! Resolução: " + image[0].length + "x" + image.length);

            SequentialEqualizer seqEqualizer = new SequentialEqualizer();
            long start = System.currentTimeMillis();
            int[][] result = seqEqualizer.equalize(image);
            long@@ end = System.currentTimeMillis();

            ImageUtils.saveImage(result, outputPath);
            System.out.println("Fase Sequencial Concluída! Tempo: " + (end - start) + "ms");
            System.out.println("Imagem guardada em: " + outputPath);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

```


#### Short summary: 

empty definition using pc, found symbol in pc: 