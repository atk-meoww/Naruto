@echo off
set CP=C:\Users\ADMIN\.m2\repository\dev\folia\folia-api\1.21.11-R0.1-SNAPSHOT\folia-api-1.21.11-R0.1-20260222.203011-14.jar;C:\Users\ADMIN\.m2\repository\net\kyori\adventure-api\4.26.1\adventure-api-4.26.1.jar;C:\Users\ADMIN\.m2\repository\net\kyori\adventure-key\4.26.1\adventure-key-4.26.1.jar;C:\Users\ADMIN\.m2\repository\net\kyori\adventure-text-serializer-legacy\4.26.1\adventure-text-serializer-legacy-4.26.1.jar;C:\Users\ADMIN\.m2\repository\net\kyori\adventure-nbt\4.26.1\adventure-nbt-4.26.1.jar;C:\Users\ADMIN\.m2\repository\net\kyori\examination-api\1.3.0\examination-api-1.3.0.jar;C:\Users\ADMIN\.m2\repository\net\kyori\option\1.1.0\option-1.1.0.jar;C:\Users\ADMIN\.m2\repository\net\md-5\bungeecord-chat\1.21-R0.2-deprecated+build.21\bungeecord-chat-1.21-R0.2-deprecated+build.21.jar
if not exist target\classes mkdir target\classes
echo Compiling Java sources...
javac -encoding UTF-8 -cp "%CP%" -d target\classes @sources.txt
if %ERRORLEVEL% NEQ 0 (
    echo Compilation failed!
    exit /b %ERRORLEVEL%
)
echo Copying plugin.yml...
copy src\main\resources\plugin.yml target\classes\
echo Building jar...
cd target\classes
jar cf ..\Naruto.jar .
echo Build successful!
