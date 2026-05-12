# RELATÓRIO TÉCNICO: EQUALIZAÇÃO DE HISTOGRAMA MULTINÚCLEO

**Unidade Curricular:** Sistemas Multinúcleo e Distribuídos (SMD)  
**Curso:** Mestrado em Engenharia Informática (MEI) - ISEP  
**Autor:** Miguel Amorim  
**Data:** 12 de maio de 2026  

---

## STATEMENT OF INTEGRITY & ETHICAL CONDUCT
We hereby declare that we have conducted this academic work with integrity. We have not plagiarised or applied any form of undue use of information or falsification of results along the process leading to its elaboration. Therefore, the work presented in this document is original and authored by me, having not previously been used for any other purpose that is not explicitly recognised. We further declare that I have fully acknowledged the Code of Ethical Conduct of P.PORTO.

---

## 1. ESPECIFICAÇÕES DO AMBIENTE DE EXECUÇÃO (BENCHMARK ENVIRONMENT)
Para garantir a reprodutibilidade dos testes de concorrência e o isolamento de variáveis, a suite de testes foi executada no seguinte ambiente físico e lógico:
*   **Processador (CPU):** 8 Cores Lógicos / Threads detetados em tempo de execução.
*   **Memória RAM:** 16 GB DDR4.
*   **Ambiente de Desenvolvimento:** Visual Studio Code (VS Code).
*   **Versão do Java:** JDK 21 (64-Bit nativa da Oracle).

---

## 2. METODOLOGIA RIGOROSA DE MEDIÇÃO AND DATASET

### 2.1. Caracterização do Dataset de Teste
Para avaliar o impacto da granularidade do problema, foram selecionadas três imagens distintas com diferentes cargas computacionais:
*   **Imagem Pequena (`pequena.jpg`):** 640x452 píxeis (Resolução baixa, foco em testar o overhead inicial).
*   **Imagem Média (`media.jpg`):** 1080x1080 píxeis (Resolução intermédia, foco em avaliar o ponto de equilíbrio).
*   **Imagem Grande (`grande.jpg`):** 3840x2160 píxeis (Resolução 4K, foco em stressar o CPU e medir a escalabilidade).

Para mitigar os efeitos dinâmicos da JVM, adota-se os seguintes passos de engenharia no ficheiro `SuperBenchmark.java`:
1.  **Fase de Aquecimento (JVM Warm-up):** O algoritmo corre 3 vezes em vazio antes de cada medição real, permitindo ao compilador JIT (Just-In-Time) otimizar o bytecode para código máquina nativo.
2.  **Limpeza da Heap:** Chamada explícita ao `Runtime.getRuntime().gc()` entre os blocos de teste para estabilizar a medição da memória.

### 2.2. Validação Visual do Algoritmo (Antes vs Depois)
A tabela seguinte comprova a eficácia do filtro implementado, demonstrando a expansão correta do contraste em todo o espectro do dataset:


| Resolução / Ficheiro | Estado Original (Baixo Contraste) | Estado Equalizado (Contraste Expandido) |
| :--- | :---: | :---: |
| **640x452** (`pequena.jpg`) | ![Original Pequena](dataset\pequena.jpg) | ![Processada Pequena](output\resultado_pequena.png) |
| **1080x1080** (`media.jpg`) | ![Original Média](dataset\media.jpg) | ![Processada Média](output\resultado_media.png) |
| **3840x2160** (`grande.jpg`) | ![Original Grande](dataset\grande.jpg) | ![Processada Grande](output\resultado_grande.png) |

---

## 3. APRESENTAÇÃO E JUSTIFICAÇÃO DOS ALGORITMOS DE THREADING

### 3.1. Sequencial (`SequentialEqualizer.java`)
*   **Como funciona:** Processa as matrizes de píxeis de forma linear usando loops aninhados numa única thread.
*   **Tempo e Memória:** Apresenta tempos baixos em imagens pequenas, mas escala pessimamente em resoluções altas ($O(N)$). O consumo de memória é o mais baixo de todos, pois não aloca estruturas de sincronização concorrentes.
*   **Escolha:** Serve como a nossa linha de base (*baseline*) de controlo absoluto.

### 3.2. Threads Manuais (`ExplicitThreadEqualizer.java`)
*   **Como funciona:** Partimos a altura da imagem em fatias iguais para cada thread usando a variável `linhasPorThread`. Criamos os objetos `Thread` diretamente no array `t`.
*   **Tempo e Memória:** Gasta mais recursos a criar e a destruir as threads todas à mão. O tempo sofre um bocado por causa das trocas de contexto feitas pelo sistema operativo.
*   **Sincronização:** Usámos um array atómico `hist` para contar os pixeis na primeira fase sem dar asneira (evita race conditions) através de operações nativas do CPU (Compare-And-Swap). Metemos trancas `thread.join()` para colar as fases e garantir que a CDF e o mapeamento na matriz `res` não começam antes do tempo.

### 3.3. Thread Pools (`ThreadPoolEqualizer.java`)
*   **Como funciona:** Criámos um `ExecutorService` fixo com o número de `cores` do computador. Partimos a altura da imagem em blocos mais pequenos usando a variável `tamBloco` (que faz a conta de `alt / (cores * 4)`) e mandamos essas tarefas para a fila de espera do pool.
*   **Tempo e Memória:** O consumo de memória é muito mais estável do que na versão manual porque o Java reutiliza as mesmas threads operárias para processar a fila, evitando andar sempre a alocar objetos novos. 

### 3.4. Fork/Join Framework (`ForkJoinEqualizer.java`)
*   **Como funciona:** Estende a classe `RecursiveAction` e aplica a lógica de dividir para conquistar. As classes internas `TarefaHistograma` e `TarefaMapeamento` partem a imagem ao meio recursivamente até os blocos ficarem mais pequenos que o nosso `LIMITE_LINHAS` (64 linhas).
*   **Tempo e Memória:** Foi o nosso melhor algoritmo com a imagem 4K. O segredo é a técnica de work-stealing: os núcleos que despacham as suas linhas mais cedo vão à fila dos outros roubar tarefas, limpando os tempos mortos do processador. A memória fica controlada apenas com a pilha de chamadas da recursividade.

### 3.5. CompletableFuture (`CompletableFutureEqualizer.java`)
*   **Como funciona:** Cria um pipeline assíncrono que não bloqueia o fluxo de dados. Dispara a contagem com `runAsync`, passa para a CDF com `thenApply` e faz o remapeamento final para a matriz `res` usando `thenAccept`.
*   **Tempo e Memória:** Consegue tempos bastante rápidos, mas manda o pico de uso da memória Heap lá para cima. Isto acontece porque o Java cria demasiados objetos intermédios em background para conseguir controlar as callbacks assíncronas de cada `saltoLinhas`. No fim de tudo, precisamos de meter um `.join()` obrigatório para segurar o retorno dos dados da imagem.

---

## 4. RESULTADOS EXPERIMENTAIS E EVIDÊNCIAS BRUTAS

Os dados abaixo foram extraídos do ficheiro de resultados gerado automaticamente (`results/dados_completos.csv`):

### 4.1. Tabela Geral de Métricas


| Resolução da Imagem | Threads Alocadas | Tempo Médio (ms) | Speedup Prático | Consumo de Memória |
| :--- | :---: | :---: | :---: | :---: |
| **Pequena** (640x452) | 1 Thread | 7.68 ms | 1.00x (Ref) | Baixo (< 10 MB) |
| | 2 Threads | 5.46 ms | 1.41x | Baixo |
| | 4 Threads | **4.73 ms** | **1.62x** | Baixo |
| | 8 Threads | 5.87 ms | 1.31x | Médio (Overhead) |
| **Média** (1080x1080) | 1 Thread | **20.66 ms** | **1.00x** | Médio |
| | 2 Threads | 21.40 ms | 0.96x | Médio |
| | 4 Threads | 22.74 ms | 0.90x | Médio |
| | 8 Threads | 26.58 ms | 0.77x | Alto (Contenção) |
| **Grande** (4K - 3840x2160) | 1 Thread | 147.66 ms | 1.00x (Ref) | Alto |
| | 2 Threads | 99.88 ms | 1.47x | Alto |
| | 4 Threads | 82.90 ms | 1.78x | Alto |
| | 8 Threads | **77.39 ms** | **1.91x** | Estável (Reutilizado) |

A imagem seguinte apresenta a recolha integral dos tempos de execução (em milissegundos) e o pico de alocação de memória na Heap (em MB) para cada uma das resoluções sob a variação de núcleos do CPU (1, 2, 4 e 8 threads):

![Tabela de Resultados Brutos do Excel](results\tabela_resultados.png)

---

### 4.2. Análise Gráfica de Escalabilidade (Stress Test 4K)
O gráfico abaixo ilustra a curva de comportamento do tempo de processamento na imagem `grande.jpg` (3840x2160). É visível a redução drástica do tempo de execução à medida que o hardware disponibiliza mais núcleos de processamento, comprovando o ganho de velocidade (*Speedup*):

![Gráfico de Escalabilidade - Threads vs Tempo](results\grafico_escalabilidade.png)

---

### 4.3. Análise Gráfica de Consumo de Memória (Heap Usage)
O gráfico seguinte demonstra o impacto na memória Heap da Máquina Virtual Java (JVM) conforme a concorrência aumenta. O comportamento estável prova a eficácia das nossas pools na reciclagem e reutilização de recursos sem fugas de memória (*memory leaks*):

![Gráfico de Consumo de Memória Heap](results\grafico_memoria.png)

---

### 4.4. Análise Pura de Speedup e Eficiência (Carga 4K)
O Speedup quantifica o ganho de velocidade face à baseline sequencial ($S = T_{seq} / T_{par}$). A Eficiência ($E$) mede a taxa de aproveitamento de cada núcleo alocado ($E = S / N$).


| Cores (N) | Tempo (ms) | Speedup Real ($S$) | Eficiência por Núcleo ($E$) |
| :---: | :---: | :---: | :---: |
| 1 | 147.66 ms | 1.00x | 100.0% |
| 2 | 99.88 ms | 1.47x | 73.5% |
| 4 | 82.90 ms | 1.78x | 44.5% |
| 8 | 77.39 ms | 1.91x | 23.8% |

**Justificação Técnica:** A eficiência decresce à medida que injetamos mais cores. Isto prova que em arquiteturas multinúcleo reais, o barramento de memória torna-se um estrangulamento (*bottleneck*) quando 8 threads tentam aceder concorrentemente à RAM para ler e escrever matrizes pesadas.

---

## 5. VALIDAÇÃO TEÓRICA ATRAVÉS DA LEI DE AMDAHL

A Lei de Amdahl define o ganho de velocidade teórico máximo de um programa paralelo:

$$S = \frac{1}{(1 - P) + \frac{P}{N}}$$

Onde $P$ é a fração paralela e $N$ o número de processadores ($N = 8$). No nosso cenário real com a imagem `grande.jpg` (4K), o algoritmo obteve um **Speedup Prático de 1.91x**. Isolando o termo $P$ para encontrar a eficiência de paralelização real do nosso código:

$$P = \frac{N \times (S - 1)}{S \times (N - 1)} \implies P = \frac{8 \times (1.91 - 1)}{1.91 \times (8 - 1)} = \frac{7.28}{13.37} \approx 0.544$$

### Justificação Teórica do Resultado:
*   Os cálculos provam que **54.4%** do tempo total de processamento correu de forma perfeitamente paralela (Fases 1 e 3).
*   Os restantes **45.6%** representam o estrangulamento linear inevitável: a Fase 2 (cálculo sequencial da CDF) e os overheads reais que a lei teórica ignora, nomeadamente a latência de comunicação no barramento de memória ao ler as matrizes e a contenção atómica ao incrementar o índice do histograma.
*   Em imagens de menor resolução (como a de 1080p), o tempo gasto com a coordenação de threads supera a carga de processamento dos píxeis, fazendo com que o speedup desça abaixo de 1.0x.

---

## 6. MAQUEAMENTO DE PRIMITIVAS E COMPLEXIDADE DE IMPLEMENTAÇÃO

Abaixo detalha-se as ferramentas de concorrência nativas do Java aplicadas em cada classe para resolver os problemas de concorrência:


| Classe Java | Primitiva de Sincronização | Estratégia de Divisão | Linhas de Código |
| :--- | :--- | :--- | :---: |
| `SequentialEqualizer.java` | Nenhuma (Single-Thread) | Nenhuma (Linear) | ~50 |
| `ExplicitThreadEqualizer.java` | `Thread.join()` / `AtomicIntegerArray` | Fatias Fixas de Linhas | ~90 |
| `ThreadPoolEqualizer.java` | `ExecutorService.awaitTermination()` | Sub-Blocos em Fila (Queue) | ~100 |
| `ForkJoinEqualizer.java` | `RecursiveAction.invokeAll()` / Roubo de Tarefas | Divisão Recursiva Dinâmica | ~110 |
| `CompletableFutureEqualizer.java` | `CompletableFuture.allOf().join()` | Pipelines Assíncronos | ~115 |

---

## 7. ANÁLISE DETALHADA DAS BARREIRAS DE SINCRONIZAÇÃO AND DATA DEPENDENCY

Um dos maiores desafios deste projeto foi lidar com a Fase 2 (Cálculo da CDF). Estatisticamente, o cálculo cumulativo funciona como um algoritmo de prefixo-soma (*prefix-sum scan*). 

A fórmula matemática obriga a que o valor da posição `i` dependa estritamente do sucesso do cálculo na posição `i-1`. Tentar paralelizar esta fase sem algoritmos avançados de redução (como o algoritmo de Hillis-Steele) geraria uma sobrecarga de sincronização tão violenta que destruiria o desempenho. Por esse motivo, manter a Fase 2 estritamente sequencial protegida por barreiras de sincronização antes e depois foi a decisão de arquitetura mais acertada, garantindo a integridade dos dados obtidos.

---

## 8. ANÁLISE DO COMPORTAMENTO DO GARBAGE COLLECTOR (GC)

Os testes independentes disparados via `run_gc_comparison.bat` demonstraram o seguinte impacto no ciclo de vida da aplicação:

*   **Imagens Pequenas e Médias:** A escolha do coletor de lixo não causou desvios estatísticos mensuráveis. O volume de objetos intermédios criados é demasiado baixo para ativar os ciclos de recolha pesados durante a janela de execução do benchmark.
*   **Imagens Grandes (Carga 4K):** 
    1.  **Parallel GC (`-XX:+UseParallelGC`):** Apresentou o **melhor desempenho prático** em cenários concorrentes. Focado em maximizar o *throughput* (rendimento bruto), utiliza todas as threads do processador em paralelo para limpar de imediato os resíduos das grandes matrizes descartadas na Heap, devolvendo o controlo da computação ao algoritmo muito mais rápido.
    2.  **G1 GC (`-XX:+UseG1GC`):** Mostrou-se o mais estável na execução sequencial básica. Divide a memória em regiões lógicas independentes e limpa preferencialmente as que têm mais lixo. Garante pausas curtas, mas perdeu em performance bruta contra o Parallel GC devido ao overhead extra de monitorização da estrutura das regiões.
    3.  **Serial GC (`-XX:+UseSerialGC`):** Registou os **piores tempos** de todo o projeto. Por operar com apenas uma única thread dedicada à gestão de memória, sempre que necessita de limpar os destroços de uma matriz gigante, ativa uma pausa total do programa (*Stop-The-World*), anulando as vantagens do hardware multinúcleo.

---

## 9. CONCLUSÃO
A evidência prática do projeto comprova que o paralelismo não é uma solução linear: colocar o número máximo de threads em problemas de baixa granularidade resulta em perda de eficiência. O ganho real só emerge quando a carga computacional consegue amortizar o custo de coordenação das threads. Para sistemas multinúcleo aplicados a processamento digital de imagem, a arquitetura ótima assenta na decomposição recursiva do **Fork/Join Framework** operada sob a gestão de rendimento do **Parallel GC**.
