$ErrorActionPreference = 'Stop'
Set-Location "$PSScriptRoot\.."
$base = "$env:LOCALAPPDATA\SpendWise"
$bin = "$env:ProgramFiles\MySQL\MySQL Server 8.0\bin"
$port = 3317
if ($env:SPENDWISE_DB_URL) { Write-Host 'Using externally configured MySQL'; exit 0 }
if (!(Test-Path "$bin\mysqld.exe")) { throw 'Install MySQL Server 8.0 or set SPENDWISE_DB_URL, SPENDWISE_DB_USER and SPENDWISE_DB_PASSWORD.' }
$fresh = !(Test-Path $base)
if ($fresh) {
    if (Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue) { throw 'Port 3317 is busy' }
    New-Item -ItemType Directory -Path $base | Out-Null
    function New-DatabaseSecret {
        $bytes = New-Object byte[] 32
        [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
        return [Convert]::ToBase64String($bytes)
    }
    $admin = New-DatabaseSecret
    $password = New-DatabaseSecret
    "[client]`nuser=root`npassword=$admin`nport=$port`nhost=127.0.0.1" | Set-Content "$base\admin.cnf" -Encoding ascii
    "spendwise.local-password=$password" | Set-Content "$base\db.properties" -Encoding ascii
    "ALTER USER 'root'@'localhost' IDENTIFIED BY '$admin';" | Set-Content "$base\first.sql" -Encoding ascii
    & "$bin\mysqld.exe" --no-defaults --initialize-insecure "--datadir=$base\data"
    if ($LASTEXITCODE) { throw 'MySQL initialization failed. Check the local data directory.' }
}
if (!(Test-Path "$base\admin.cnf")) { throw 'Unexpected SpendWise directory. Inspect before continuing.' }
function Test-SpendWiseServer {
    & "$bin\mysql.exe" "--defaults-file=$base\admin.cnf" --connect-timeout=2 -N -e "SELECT 1" *> $null
    return ($LASTEXITCODE -eq 0)
}
if (!(Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue)) {
    $options = "--no-defaults --datadir=`"$base\data`" --bind-address=127.0.0.1 --port=$port --mysqlx=OFF"
    if ($fresh) { $options += " --init-file=`"$base\first.sql`"" }
    $proc = Start-Process "$bin\mysqld.exe" -ArgumentList $options -WindowStyle Hidden -PassThru
    for ($i=0; $i -lt 40; $i++) {
        Start-Sleep -Milliseconds 500
        if ($proc.HasExited) { throw 'Local MySQL stopped. Check its .err file.' }
        if (Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue) { break }
    }
}
if (!(Test-SpendWiseServer)) { throw 'Cannot authenticate to local MySQL on 3317.' }
if ($fresh) {
    Remove-Item -LiteralPath "$base\first.sql"
    $sql = Get-Content -Raw database\schema.sql
    $sql += "`nCREATE USER 'spendwise'@'localhost' IDENTIFIED BY '$password';`nGRANT SELECT, INSERT, UPDATE, DELETE ON spendwise_db.* TO 'spendwise'@'localhost';"
    $sql | & "$bin\mysql.exe" "--defaults-file=$base\admin.cnf"
    if ($LASTEXITCODE) { throw 'Schema provisioning failed' }
}
& "$bin\mysql.exe" "--defaults-file=$base\admin.cnf" -e "SHOW TABLES FROM spendwise_db"
exit $LASTEXITCODE
