@echo off
title Dong Goi File JAR Cho Du An Chat
setlocal EnableDelayedExpansion
echo ========================================================
echo   DANG TAO FILE DONG GOI EXECUTABLE JAR CHO SERVER ^& CLIENT
echo ========================================================

rem 1. Bien dich truoc
javac -encoding UTF-8 -cp ".;lib/*" common/*.java server/*.java server/db/*.java server/web/*.java server/ui/*.java client/*.java client/network/*.java client/ui/*.java
if errorlevel 1 (
    echo [THAT BAI] Khong the bien dich ma nguon Java.
    exit /b 1
)

echo.
echo [1/2] Dang dong goi chat_client.jar...
set "CLIENT_CLASSES="
for %%F in (client\*.class client\network\*.class client\ui\*.class common\*.class) do if exist "%%~fF" set "CLIENT_CLASSES=!CLIENT_CLASSES! %%F"
jar cfe chat_client.jar client.ClientMain !CLIENT_CLASSES! client\stickers web\stickers
if errorlevel 1 exit /b 1

echo.
echo [2/2] Dang dong goi chat_server.jar...
echo Main-Class: server.ServerMain > server_manifest.txt
echo Class-Path: lib/sqlite-jdbc.jar lib/slf4j-api.jar lib/slf4j-simple.jar >> server_manifest.txt
echo. >> server_manifest.txt

set "SERVER_CLASSES="
for %%F in (server\*.class server\db\*.class server\web\*.class server\ui\*.class client\*.class client\network\*.class client\ui\*.class common\*.class) do if exist "%%~fF" set "SERVER_CLASSES=!SERVER_CLASSES! %%F"
jar cfm chat_server.jar server_manifest.txt !SERVER_CLASSES!
if errorlevel 1 exit /b 1
if exist server_manifest.txt del server_manifest.txt

echo.
echo ========================================================
echo [HOAN TAT] Da tao thanh cong:
echo  1. chat_client.jar (Gui cho ban be hoac may khac de chay)
echo  2. chat_server.jar (May chu trung tam)
echo ========================================================
pause
