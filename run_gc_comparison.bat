@echo off
echo =======================================================
echo     EXECUTANDO COMPARATIVO DE GARBAGE COLLECTORS
echo =======================================================

set BIN_PATH="C:\Users\Miguel\AppData\Roaming\Code\User\workspaceStorage\ecb8467e2991302aff4aee01d00910bf\redhat.java\jdt_ws\smd-histogram-equalization_fff0f364\bin"

echo [1/3] Executando com Serial GC...
"C:\Program Files\Java\jdk-21\bin\java.exe" -XX:+UseSerialGC -cp %BIN_PATH% BenchmarkRunner > results_serial_gc.txt

echo [2/3] Executando com Parallel GC...
"C:\Program Files\Java\jdk-21\bin\java.exe" -XX:+UseParallelGC -cp %BIN_PATH% BenchmarkRunner > results_parallel_gc.txt

echo [3/3] Executando com G1 GC...
"C:\Program Files\Java\jdk-21\bin\java.exe" -XX:+UseG1GC -cp %BIN_PATH% BenchmarkRunner > results_g1_gc.txt

echo =======================================================
echo   TESTES CONCLUIDOS! Resultados guardados em ficheiros txt.
echo =======================================================
pause
