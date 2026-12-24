$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\javac.exe")) {
    $javac = "$env:JAVA_HOME\bin\javac.exe"
    $java = "$env:JAVA_HOME\bin\java.exe"
} else {
    $javac = (Get-Command javac.exe).Source
    $java = (Get-Command java.exe).Source
}
$credential = Get-Credential -UserName 'hospital_app' -Message 'Enter MySQL credentials'
if (-not $credential) { throw 'Credentials required' }
$env:MYSQL_USER = $credential.UserName
$env:MYSQL_PASSWORD = $credential.GetNetworkCredential().Password
try {
    New-Item -ItemType Directory -Force target/classes | Out-Null
    & $javac --release 17 -encoding UTF-8 -d target/classes `
        Server.java ApiSupport.java Database.java ResultsApi.java EventsApi.java HealthSummaryApi.java
    if ($LASTEXITCODE -ne 0) { throw 'Compilation failed' }
    & $java -cp 'target/classes;lib/mysql-connector-j-9.4.0.jar' Server
    if ($LASTEXITCODE -ne 0) { throw 'Server failed; check MySQL and port 8080' }
} finally {
    Remove-Item Env:MYSQL_PASSWORD -ErrorAction SilentlyContinue
}
