@echo off
echo Compilando Sistema SiCA para Java 8...
echo.

REM Cria diretorio de classes se nao existir
if not exist "classes" mkdir classes

REM Compila o servidor
echo Compilando servidor...
javac -d classes -cp . -source 8 -target 8 src/main/java/com/sica/server/FileServer.java
if %errorlevel% neq 0 (
    echo Erro na compilacao do servidor!
    pause
    exit /b 1
)

REM Compila o cliente
echo Compilando cliente...
javac -d classes -cp . -source 8 -target 8 src/main/java/com/sica/client/FileClient.java
if %errorlevel% neq 0 (
    echo Erro na compilacao do cliente!
    pause
    exit /b 1
)

echo.
echo Compilacao concluida com sucesso para Java 8!
echo.
echo Para executar:
echo   Servidor: java -cp classes com.sica.server.FileServer
echo   Cliente:  java -cp classes com.sica.client.FileClient
echo.
pause
