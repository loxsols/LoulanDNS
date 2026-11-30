REM @echo off

REM **************************************
REM ドメイン情報検証コマンド (SteavenBlack)
REM "USAGE : <dname> 
REM 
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


REM hostsファイルの保存先パス
set HOSTS_FILE=%CMD_DIR%\tmp\steaven-black.hosts.txt

REM etagファイルの保存パス
set ETAG_FILE=%CMD_DIR%\tmp\steaven-black.hosts.etag.txt


REM hostsファイルのURL
set URL="https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts"



if "%~1"=="" (
	call :PRINT_USAGE
	exit /b 201
)
set DNAME=%1




REM ローカルのhostsファイルのETag値を比較し、ファイルが更新されていれば上書きDLする.
REM なお、hostsファイルの存在有無までは検証しないため、
call :GET_HOSTS_FILE


call :CHECK_DNAME



exit /b %ERRORLEVEL%




rem -----------
rem SUB GET_HOSTS_FILE
rem -----------
:GET_HOSTS_FILE


if not exist "%HOSTS_FILE%" (
	REM hostsファイルが存在するかをチェックし、無ければcurlコマンドで新規取得する.
	%CURL_CMD% %URL% > %HOSTS_FILE%
) else (
	REM ローカルのhostsファイルとサーバー上のファイルのETag値を比較し、更新されていれば上書きDLする.
	%CURL_CMD% --etag-save %ETAG_FILE% --etag-compare %ETAG_FILE% -o %HOSTS_FILE%  %URL% 
)


exit /b 0



rem -----------
rem SUB CHECK_DNAME
rem -----------
rem 指定したドメイン名がhostsファイルに含まれているかを検証し、結果を戻り値(一致:0以外、不一致:0)で返す.
:CHECK_DNAME

REM type %HOSTS_FILE% | findstr %DNAME%
REM set FIND_RET=%ERRORLEVEL%

awk -v dname="%DNAME%" "{ sub(/#.*/, \"\"); if (tolower($2) == tolower(dname)) { found=1; exit } } END { exit !found }" "%HOSTS_FILE%"
set AWK_RET=%ERRORLEVEL%


if %AWK_RET% equ 0 (
	echo "[WARN] Specified dname is MATCH in hosts file. dname=%DNAME%, hosts-file=%HOSTS_FILE%"
	exit /b 101
) else (
	echo "[IFNO] Specified dname is NOT match in hosts file. dname=%DNAME%, hosts-file=%HOSTS_FILE%"
	exit /b 0
)



rem -----------
rem SUB PRINT_USAGE
rem -----------
:PRINT_USAGE
echo "USAGE : <dname> 


exit /b 0








