import core.ImageUtils;
import sequential.SequentialEqualizer;
import forkjoin.ForkJoinEqualizer;
import multithreaded.ExplicitThreadEqualizer;
import java.io.PrintWriter;

public class SuperBenchmark {
    public static void main(String[] args) throws Exception {
        String[] faturasImagens = {"pequena.jpg", "media.jpg", "grande.jpg"};
        PrintWriter fCsv = new PrintWriter("results/dados_completos.csv");
        fCsv.println("Imagem,Algoritmo,Threads,TempoMS,MemoriaMB");

        System.out.println("A iniciar testes de performance...");

        for (String nome : faturasImagens) {
            int[][] m = ImageUtils.loadImage("dataset/" + nome);
            int[][] resParaGravar = null;
            
            // Ciclo para testar a escalabilidade das threads
            for (int t : new int[]{1, 2, 4, 8}) {
                
                // Fase de warm-up para aquecer a JVM (3 vezes)
                ExplicitThreadEqualizer tManual = new ExplicitThreadEqualizer(t);
                for(int i = 0; i < 3; i++) {
                    tManual.equalize(m);
                }

                // Medição oficial do tempo e memoria
                Runtime runtime = Runtime.getRuntime();
                long inicio = System.nanoTime();
                resParaGravar = tManual.equalize(m); // Guarda o ultimo resultado (8 threads)
                double tTotal = (System.nanoTime() - inicio) / 1_000_000.0;
                long mGasta = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);

                fCsv.printf("%s,ThreadsManual,%d,%.2f,%d\n", nome, t, tTotal, mGasta);
                System.out.printf("[%s] Cores forcados: %d | Tempo obtido: %.2f ms\n", nome, t, tTotal);
            }

            // NOVO: Grava a imagem individual correspondente na pasta output
            String nomeLimpo = nome.substring(0, nome.lastIndexOf('.'));
            ImageUtils.saveImage(resParaGravar, "output/resultado_" + nomeLimpo + ".png");
        }
        fCsv.close();
        System.out.println("Terminado. Imagens individuais geradas na pasta output!");
    }
}
