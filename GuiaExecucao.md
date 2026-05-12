# Guia de Execução - Equalização de Histograma (SMD)

Este documento explica os requisitos e os passos necessários para compilar, executar e testar as implementações concorrentes do algoritmo de equalização de histograma.

---

## 1. Requisitos do Sistema

Antes de tentar correr o projeto, garante que tens o seguinte software instalado na tua máquina:

*   **Java Development Kit (JDK):** Versão **21** ou superior (com a variável de ambiente `JAVA_HOME` configurada).
*   **Editor/IDE:** Visual Studio Code (VS Code).
*   **Extensões do VS Code Recomendadas:** *Extension Pack for Java* (da Microsoft/RedHat).
*   **Sistema Operativo:** Windows 10 / 11 (os scripts de automação estão configurados para o terminal Windows).

---

## 2. Estrutura e Preparação de Pastas

Garante que a raiz do teu projeto contém a seguinte estrutura de diretórios vazios para os testes funcionarem corretamente:

*   `dataset/` -> Onde deves colocar as imagens originais de teste.
*   `output/` -> Onde o programa vai gravar as imagens processadas finais.
*   `results/` -> Onde o programa vai exportar os ficheiros CSV e os logs de texto.

### Configuração do Dataset de Imagens:
Para correr a suite completa de benchmarks, coloca três imagens na pasta `dataset/` com os seguintes nomes e resoluções sugeridas:
1.  `pequena.jpg` (ex: 640x452)
2.  `media.jpg` (ex: 1080x1080 - podes usar uma cópia da `teste.png` renomeada)
3.  `grande.jpg` (ex: 3840x2160 - Resolução 4K)
4.  `teste.png` (Garante que tens uma imagem com este nome exato para o teste global)

---

## 3. Como Executar o Projeto (Passo a Passo)

Tens três formas diferentes de colocar o projeto a rodar, dependendo do tipo de análise que queres fazer:

### Opção A: Executar o Teste Global de Algoritmos (Via VS Code)
Este teste valida se todas as 5 versões concorrentes geram o mesmo resultado e mostra os tempos de execução diretos no terminal.
1. Abre a pasta raiz do projeto no teu VS Code.
2. Navega até ao ficheiro `src/BenchmarkRunner.java`.
3. Clica no botão **"Run"** que aparece por cima do método `main`.
4. Verifica os resultados e o log de sucesso impressos na consola do VS Code.

### Opção B: Gerar o Ficheiro CSV de Escalabilidade
Este teste faz um stress-test às resoluções com variação de cores (1, 2, 4, 8 threads) para alimentar os gráficos do relatório.
1. No VS Code, abre o ficheiro `src/SuperBenchmark.java`.
2. Clica no botão **"Run"** por cima da função `main`.
3. O programa vai correr a bateria de testes e criar automaticamente o ficheiro `results/dados_completos.csv`.

### Opção C: Executar o Comparativo de Garbage Collectors (Via Terminal)
Este script corre de forma automatizada o benchmark 3 vezes seguidas, alternando as flags da JVM para avaliar os coletores de lixo (Serial, Parallel e G1).
1. Abre a linha de comandos (CMD) ou o PowerShell do Windows.
2. Navega até à pasta raiz do teu projeto.
3. Executa o seguinte comando:
   ```bash
   .\run_gc_comparison.bat
   ```
4. Quando o script terminar, os relatórios detalhados de cada coletor estarão gravados na pasta `results/`.
