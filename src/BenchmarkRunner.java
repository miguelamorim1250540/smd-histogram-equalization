import core.ImageUtils;
import sequential.SequentialEqualizer;
import multithreaded.ExplicitThreadEqualizer;
import forkjoin.ForkJoinEqualizer;
import async.CompletableFutureEqualizer;
import ThreadPool.ThreadPoolEqualizer;

import java.io.File;
import java.util.Arrays;

public class BenchmarkRunner {
    public static void main(String[] args) {
        try {
            String caminhoImg = "dataset/teste.png"; 
            
            if (!new File(caminhoImg).exists()) {
                System.out.println("Erro: Imagem nao encontrada em -> " + caminhoImg);
                return;
            }

            int[][] img = ImageUtils.loadImage(caminhoImg);
            System.out.println("=== TESTE DOS ALGORITMOS ===");
            System.out.println("Imagem: " + caminhoImg + " (" + img.length + "x" + img.length + ")");
            System.out.println("Cores logicos no CPU: " + Runtime.getRuntime().availableProcessors());
            System.out.println("----------------------------------------");

            // 1. SEQUENCIAL
            SequentialEqualizer seq = new SequentialEqualizer();
            long s1 = System.nanoTime();
            int[][] resSeq = seq.equalize(img);
            double tSeq = (System.nanoTime() - s1) / 1_000_000.0;
            System.out.printf("Sequencial (Base)     : %10.2f ms\n", tSeq);

            // 2. MULTITHREADED MANUAL
            ExplicitThreadEqualizer multi = new ExplicitThreadEqualizer();
            long s2 = System.nanoTime();
            int[][] resMulti = multi.equalize(img);
            double tMulti = (System.nanoTime() - s2) / 1_000_000.0;
            System.out.printf("Threads Manuais       : %10.2f ms | Speedup: %.2fx\n", tMulti, (tSeq / tMulti));

            // 3. THREAD POOL
            ThreadPoolEqualizer pool = new ThreadPoolEqualizer();
            long s3 = System.nanoTime();
            int[][] resPool = pool.equalize(img);
            double tPool = (System.nanoTime() - s3) / 1_000_000.0;
            System.out.printf("Thread Pool Fixa      : %10.2f ms | Speedup: %.2fx\n", tPool, (tSeq / tPool));

            // 4. FORK / JOIN
            ForkJoinEqualizer fj = new ForkJoinEqualizer();
            long s4 = System.nanoTime();
            int[][] resFj = fj.equalize(img);
            double tFj = (System.nanoTime() - s4) / 1_000_000.0;
            System.out.printf("Fork/Join Framework   : %10.2f ms | Speedup: %.2fx\n", tFj, (tSeq / tFj));

            // 5. COMPLETABLE FUTURES
            CompletableFutureEqualizer async = new CompletableFutureEqualizer();
            long s5 = System.nanoTime();
            int[][] resAsync = async.equalize(img);
            double tAsync = (System.nanoTime() - s5) / 1_000_000.0;
            System.out.printf("CompletableFuture     : %10.2f ms | Speedup: %.2fx\n", tAsync, (tSeq / tAsync));

            // Validar se todas as matrizes estao iguais
            boolean batemCerto = true;
            for (int i = 0; i < img.length; i++) {
                if (!Arrays.equals(resSeq[i], resMulti[i]) || 
                    !Arrays.equals(resSeq[i], resPool[i])  || 
                    !Arrays.equals(resSeq[i], resFj[i])    || 
                    !Arrays.equals(resSeq[i], resAsync[i])) {
                    batemCerto = false;
                    break;
                }
            }

            System.out.println("----------------------------------------");
            if (batemCerto) {
                System.out.println("[OK] Imagens 100% iguais. Nao ha erros de concorrencia.");
                ImageUtils.saveImage(resSeq, "output/resultado_final_equalizado.png");
            } else {
                System.out.println("[ERRO] As imagens estao diferentes! Ha bugs nas threads.");
            }
            System.out.println("========================================");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}