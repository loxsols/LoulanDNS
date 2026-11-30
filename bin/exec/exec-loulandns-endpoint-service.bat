@echo off


REM *************************************
REM LoulanDNSの汎用エンドポイントサービスの起動コマンド
REM 
REM USAGE : <endpoint-user> <endpoint-name>
REM ************************


REM 本バッチファイルのあるディレクトリのパス.
set CMD_DIR=%~dp0


REM プロジェクトのディレクトリ
set PRJ_DIR=%CMD_DIR%\..\..\



REM 共通モジュール(common.bat)のパス
set COMMON_BAT=%PRJ_DIR%\bin\lib\common\common.bat


REM ----- 共通モジュール(common.bat)を呼び出す.
call %COMMON_BAT%


if "%~1"=="" (
	call :PRINT_USAGE
	exit /b 201
)
set ENDPOINT_USER=%1


if "%~2"=="" (
	call :PRINT_USAGE
	exit /b 201
)
set ENDPOINT_NAME=%2


java ^
-Dspring.datasource.url="%SPRING_DATASOURCE_URL%" ^
-Dlogging.level.org.springframework.web=DEBUG ^
-jar %PRJ_DIR%\LoulanDNS\target\LoulanDNSEndpointService.jar ^
-load database ^
-eu %ENDPOINT_USER% ^
-en %ENDPOINT_NAME% ^
 




exit /b %ERRORLEVEL%



rem -----------
rem SUB PRINT_USAGE
rem -----------
:PRINT_USAGE
echo "USAGE : <endpoint-user> <endpoint-name>"


exit /b 0



