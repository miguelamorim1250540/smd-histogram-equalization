error id: file:///C:/Users/Miguel/OneDrive/Documentos/GitHub/smd-histogram-equalization/src/BenchmarkRunner.java:java/io/PrintStream#println(+8).
file:///C:/Users/Miguel/OneDrive/Documentos/GitHub/smd-histogram-equalization/src/BenchmarkRunner.java
empty definition using pc, found symbol in pc: 
empty definition using semanticdb
empty definition using fallback
non-local guesses:

offset: 647
uri: file:///C:/Users/Miguel/OneDrive/Documentos/GitHub/smd-histogram-equalization/src/BenchmarkRunner.java
text:
```scala
import core.ImageUtils;
import sequential.SequentialEqualizer;
import multithreaded.ExplicitThreadEqualizer;
import forkjoin.ForkJoinEqualizer;
import async.CompletableFutureEqualizer;

import java.io.File;
import java.util.Arrays;

import ThreadPool.ThreadPoolEqualizer;

public class BenchmarkRunner {
    public static void main(String[] args) {
        try {
            String inputPath = "dataset/foto.jpg"; 
            
            if (!new File(inputPath).exists()) {
                System.out.println("[ERRO] Imagem não encontrada em: " + inputPath);
                return;
            }

            int[][] image@@ = ImageUtils.loadImage(inputPath);
            System.out.println("====== BENCHMARK GLOBAL ENGENHARIA ======");
            System.out.println("Imagem: " + inputPath + " (" + image.length + "x" + image.length + ")");
            System.out.println("Núcleos detetados no CPU: " + Runtime.getRuntime().availableProcessors());
            System.out.println("----------------------------------------");

            // 1. SEQUENCIAL
            SequentialEqualizer seq = new SequentialEqualizer();
            long s1 = System.nanoTime();
            int[][] resSeq = seq.equalize(image);
            double tSeq = (System.nanoTime() - s1) / 1_000_000.0;
            System.out.printf("1. Sequencial (Baseline) : %10.2f ms\n", tSeq);

            // 2. MULTITHREADED MANUAL
            ExplicitThreadEqualizer multi = new ExplicitThreadEqualizer();
            long s2 = System.nanoTime();
            int[][] resMulti = multi.equalize(image);
            double tMulti = (System.nanoTime() - s2) / 1_000_000.0;
            System.out.printf("2. Multithreaded Manual  : %10.2f ms | Speedup: %.2fx\n", tMulti, (tSeq / tMulti));

            // 3. THREAD POOL
            ThreadPoolEqualizer pool = new ThreadPoolEqualizer();
            long s3 = System.nanoTime();
            int[][] resPool = pool.equalize(image);
            double tPool = (System.nanoTime() - s3) / 1_000_000.0;
            System.out.printf("3. Thread Pool (Fixed)   : %10.2f ms | Speedup: %.2fx\n", tPool, (tSeq / tPool));

            // 4. FORK / JOIN
            ForkJoinEqualizer fj = new ForkJoinEqualizer();
            long s4 = System.nanoTime();
            int[][] resFj = fj.equalize(image);
            double tFj = (System.nanoTime() - s4) / 1_000_000.0;
            System.out.printf("4. Fork/Join Framework   : %10.2f ms | Speedup: %.2fx\n", tFj, (tSeq / tFj));

            // 5. COMPLETABLE FUTURES (ASYNC)
            CompletableFutureEqualizer async = new CompletableFutureEqualizer();
            long s5 = System.nanoTime();
            int[][] resAsync = async.equalize(image);
            double tAsync = (System.nanoTime() - s5) / 1_000_000.0;
            System.out.printf("5. CompletableFuture     : %10.2f ms | Speedup: %.2fx\n", tAsync, (tSeq / tAsync));

            // Validação de Integridade entre todas as matrizes resultantes
            boolean allMatch = true;
            for (int i = 0; i < image.length; i++) {
                if (!Arrays.equals(resSeq[i], resMulti[i]) || 
                    !Arrays.equals(resSeq[i], resPool[i])  || 
                    !Arrays.equals(resSeq[i], resFj[i])    || 
                    !Arrays.equals(resSeq[i], resAsync[i])) {
                    allMatch = false;
                    break;
                }
            }

            System.out.println("----------------------------------------");
            if (allMatch) {
                System.out.println("[SUCESSO] Todos os algoritmos geraram resultados idênticos!");
                ImageUtils.saveImage(resSeq, "output/resultado_final_equalizado.png");
            } else {
                System.out.println("[ALERTA] Diferenças detetadas! Há erros de concorrência ativa.");
            }
            System.out.println("========================================");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

```


#### Short summary: 

empty definition using pc, found symbol in pc: 