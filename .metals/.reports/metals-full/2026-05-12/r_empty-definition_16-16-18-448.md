error id: file:///C:/Users/Miguel/OneDrive/Documentos/GitHub/smd-histogram-equalization/src/SuperBenchmark.java:_empty_/ExplicitThreadEqualizer#
file:///C:/Users/Miguel/OneDrive/Documentos/GitHub/smd-histogram-equalization/src/SuperBenchmark.java
empty definition using pc, found symbol in pc: _empty_/ExplicitThreadEqualizer#
empty definition using semanticdb
empty definition using fallback
non-local guesses:

offset: 936
uri: file:///C:/Users/Miguel/OneDrive/Documentos/GitHub/smd-histogram-equalization/src/SuperBenchmark.java
text:
```scala


import sequential.SequentialEqualizer;
import forkjoin.ForkJoinEqualizer;
import multithreaded.ExplicitThreadEqualizer;
import java.io.PrintWriter;

import core.ImageUtils;

public class SuperBenchmark {
    public static void main(String[] args) throws Exception {
        String[] imagens = {"pequena.jpg", "media.jpg", "grande.jpg"};
        PrintWriter csv = new PrintWriter("results/dados_completos.csv");
        csv.println("Imagem,Algoritmo,Threads,TempoMS,MemoriaMB");

        System.out.println("A iniciar bateria de testes de alta performance...");

        for (String nome : imagens) {
            int[][] img = ImageUtils.loadImage("dataset/" + nome);
            
            // --- TESTE DE ESCALABILIDADE (Mudar threads) ---
            for (int t : new int[]{1, 2, 4, 8}) {
                // Warm-up (3 execuções sem contar tempo)
                ExplicitThreadEqualizer exp = new ExplicitTh@@readEqualizer(t);
                for(int i=0; i<3; i++) exp.equalize(img);

                // Medição Real
                Runtime rt = Runtime.getRuntime();
                long start = System.nanoTime();
                exp.equalize(img);
                double tempo = (System.nanoTime() - start) / 1_000_000.0;
                long mem = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);

                csv.printf("%s,ThreadsManual,%d,%.2f,%d\n", nome, t, tempo, mem);
                System.out.printf("[%s] Threads: %d | Tempo: %.2fms\n", nome, t, tempo);
            }
        }
        csv.close();
        System.out.println("Bateria concluída. Dados prontos para o relatório em results/dados_completos.csv");
    }
}

```


#### Short summary: 

empty definition using pc, found symbol in pc: _empty_/ExplicitThreadEqualizer#