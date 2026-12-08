@echo off
REM ============================================================
REM  FNC Client - build local no Windows 10/11 x64
REM  Precisa ter instalado:
REM    - JDK 17 (para rodar o Gradle)  e  JDK 8 (para compilar os mods)
REM    - Gradle 8.8 no PATH
REM    - Node.js 20 LTS
REM  Ajuste o caminho do JDK 8 abaixo se for diferente.
REM ============================================================
setlocal
if "%JAVA_HOME_8%"=="" set "JAVA_HOME_8=C:\Program Files\Eclipse Adoptium\jdk-8.0.432.6-hotspot"

if not exist "%JAVA_HOME_8%\bin\javac.exe" (
  echo [ERRO] JDK 8 nao encontrado em "%JAVA_HOME_8%".
  echo        Instale o Temurin 8 JDK e ajuste JAVA_HOME_8 neste arquivo.
  exit /b 1
)

echo === [1/4] Mod 1.8.9 ===
pushd mod-1.8.9
call gradle build --no-daemon || (popd & echo [ERRO] build 1.8.9 falhou & exit /b 1)
popd

echo === [2/4] Mod 1.7.10 ===
pushd mod-1.7.10
call gradle build --no-daemon || (popd & echo [ERRO] build 1.7.10 falhou & exit /b 1)
popd

echo === [3/4] Copiando mods para o launcher ===
if not exist launcher\resources\mods mkdir launcher\resources\mods
copy /Y mod-1.8.9\build\libs\fnc-mod-1.8.9.jar launcher\resources\mods\ || exit /b 1
set "JAR1710="
for %%F in (mod-1.7.10\build\libs\*.jar) do (
  echo %%~nF | findstr /R /C:"-dev$" /C:"-sources$" /C:"-javadoc$" >nul || set "JAR1710=%%F"
)
if "%JAR1710%"=="" (echo [ERRO] jar da 1.7.10 nao encontrado & exit /b 1)
copy /Y "%JAR1710%" launcher\resources\mods\fnc-mod-1.7.10.jar || exit /b 1

echo === [4/4] Gerando o .exe ===
pushd launcher
call npm install --no-audit --no-fund || (popd & exit /b 1)
set CSC_IDENTITY_AUTO_DISCOVERY=false
call npx electron-builder --win --x64 --publish never || (popd & exit /b 1)
popd

echo.
echo Pronto! O instalador esta em launcher\dist\
endlocal
