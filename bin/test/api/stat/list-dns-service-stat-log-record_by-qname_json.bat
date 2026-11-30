@echo off

REM **************************************
REM DNSサービスインスタンス層のDNS統計情報ログの取得バッチ
REM 
REM "USAGE : <server port> <admin user> <admin password> <user> <service-name> <qname> [from-date (Ex."2024-06-10T15:30:30Z")] [until-time (Ex."2024-06-10T15:30:30Z")] [max-size]"
REM 
REM **************************************


REM 本バッチファイルのあるディレクトリのパス.
set CMD_DIR=%~dp0

REM LoulanDNSプロジェクトのルートディレクトリのパス
set PRJ_ROOT_DIR=%CMD_DIR%\..\..\..\..\

REM CURLコマンドのスタブのパス
set CURL_CMD=%PRJ_ROOT_DIR%\bin\test\tools\curl.bat


REM JQコマンドのスタブのパス
set JQ_CMD=%PRJ_ROOT_DIR%\bin\test\tools\jq.bat




if "%~1"=="" (
	call :PRINT_USAGE
	exit /b 201
)
set SERVER_PORT=%1


if "%~2"=="" (
	call :PRINT_USAGE
	exit /b 201
)
set LOGIN_USER_NAME=%2



if "%~3"=="" (
	call :PRINT_USAGE
	exit /b 201
)
set LOGIN_PASSWORD=%3



if "%~4"=="" (
	call :PRINT_USAGE
	exit /b 201
)
set USER_NAME=%4



if "%~5"=="" (
	call :PRINT_USAGE
	exit /b 201
)
set SERVICE_NAME=%5



if "%~6"=="" (
	call :PRINT_USAGE
	exit /b 201
)
set QNAME=%6



set FROM_DATE=%7


set UNTIL_DATE=%8


set MAX_SIZE=%9




call %CURL_CMD% -X GET localhost:8080/stat/api/dns/list/dns-service-stat-log-record -u %LOGIN_USER_NAME%:%LOGIN_PASSWORD%  -G -d "UserName=%USER_NAME%" -d "DNSServiceInstanceName=%SERVICE_NAME%" -d "QName=%QNAME%" -d "FromDateTime=%FROM_DATE%" -d "UntilDateTime=%UNTIL_DATE%" -d "MaxSize=%MAX_SIZE%" | %JQ_CMD% . 




exit /b %ERRORLEVEL%




rem -----------
rem SUB PRINT_USAGE
rem -----------
:PRINT_USAGE
echo "USAGE : <server port> <admin user> <admin password> <user> <service-name> <qname> [from-date (Ex."2024-06-10T15:30:30Z")] [until-time (Ex."2024-06-10T15:30:30Z")] [max-size]"

exit /b 0



