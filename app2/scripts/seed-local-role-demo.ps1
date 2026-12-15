param(
    [switch]$ResetExistingPasswords
)

$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $PSScriptRoot
$environmentNames = @(
    'JWT_SECRET',
    'APP_ENV',
    'DEMO_USERS_ENABLED',
    'DEMO_USERS_PASSWORD',
    'DEMO_ROLE_USERS_ENABLED',
    'DEMO_ROLE_USERS_RESET_EXISTING',
    'DEMO_ROLE_USERS_PASSWORD'
)
$previousEnvironment = @{}
foreach ($name in $environmentNames) {
    $previousEnvironment[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
}

$securePassword = $null
$passwordPointer = [IntPtr]::Zero
$plainPassword = $null
$locationPushed = $false
$seedStartAttempted = $false

function Wait-ForBackend {
    $deadline = [DateTime]::UtcNow.AddSeconds(90)
    while ([DateTime]::UtcNow -lt $deadline) {
        try {
            $health = Invoke-RestMethod -Uri 'http://127.0.0.1:8080/api/v1/health' -TimeoutSec 3
            if ($health.status -eq 'UP') {
                return
            }
        } catch {
        }
        Start-Sleep -Seconds 2
    }
    throw 'El backend no alcanzó health UP dentro del tiempo esperado.'
}

function Ensure-ComposeJwtSecret {
    if (-not [string]::IsNullOrWhiteSpace($env:JWT_SECRET)) {
        return
    }

    $composeProject = Split-Path -Leaf $projectRoot
    $containerIds = docker ps --filter "label=com.docker.compose.project=$composeProject" `
        --filter 'label=com.docker.compose.service=backend' --format '{{.ID}}'
    $dockerExitCode = $LASTEXITCODE
    $containerId = $containerIds | Select-Object -First 1
    if ($dockerExitCode -ne 0 -or [string]::IsNullOrWhiteSpace($containerId)) {
        throw 'JWT_SECRET no está en esta sesión y no se encontró un backend activo de este proyecto.'
    }

    $containerEnvironment = docker inspect $containerId --format '{{range .Config.Env}}{{println .}}{{end}}'
    if ($LASTEXITCODE -ne 0) {
        throw 'No se pudo consultar la configuración del backend activo.'
    }
    $jwtLine = $containerEnvironment | Where-Object { $_.StartsWith('JWT_SECRET=') } | Select-Object -First 1
    if ($null -eq $jwtLine -or [string]::IsNullOrWhiteSpace($jwtLine.Substring('JWT_SECRET='.Length))) {
        throw 'El backend activo no tiene JWT_SECRET configurado.'
    }

    $env:JWT_SECRET = $jwtLine.Substring('JWT_SECRET='.Length)
    $jwtLine = $null
    $containerEnvironment = $null
}

function Test-DemoLogin {
    param(
        [string]$Correo,
        [string]$Rol,
        [string]$Password
    )

    $body = @{
        correo = $Correo
        password = $Password
    } | ConvertTo-Json -Compress
    $session = Invoke-RestMethod -Uri 'http://127.0.0.1:8080/api/v1/auth/login' `
        -Method Post -ContentType 'application/json' -Body $body -TimeoutSec 10
    if ($session.usuario.rol -ne $Rol) {
        throw "La cuenta demo $Correo no devolvió el rol esperado."
    }
    $session = $null
    $body = $null
}

function Restore-ProcessEnvironment {
    foreach ($name in $environmentNames) {
        $previousValue = $previousEnvironment[$name]
        if ($null -eq $previousValue) {
            Remove-Item "Env:$name" -ErrorAction SilentlyContinue
        } else {
            [Environment]::SetEnvironmentVariable($name, $previousValue, 'Process')
        }
    }
}

try {
    $securePassword = Read-Host 'Introduce la clave de demostración (no se mostrará)' -AsSecureString
    if ($securePassword.Length -lt 8 -or $securePassword.Length -gt 72) {
        throw 'La clave demo debe tener entre 8 y 72 caracteres.'
    }
    $passwordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
    $plainPassword = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPointer)

    Push-Location $projectRoot
    $locationPushed = $true
    $env:APP_ENV = 'evaluation'
    $env:DEMO_USERS_ENABLED = 'false'
    $env:DEMO_USERS_PASSWORD = ''
    $env:DEMO_ROLE_USERS_ENABLED = 'true'
    $env:DEMO_ROLE_USERS_RESET_EXISTING = if ($ResetExistingPasswords) { 'true' } else { 'false' }
    $env:DEMO_ROLE_USERS_PASSWORD = $plainPassword

    Ensure-ComposeJwtSecret
    $seedStartAttempted = $true
    docker compose 'up' '-d' '--build' '--force-recreate' 'backend'
    if ($LASTEXITCODE -ne 0) {
        throw 'No fue posible iniciar el backend con las cuentas demo acotadas.'
    }
    Wait-ForBackend
    Test-DemoLogin 'encargado-demo@resem.local' 'ENCARGADO_RECINTO' $plainPassword
    Test-DemoLogin 'supervisor-demo@resem.local' 'SUPERVISOR' $plainPassword

    $env:DEMO_ROLE_USERS_ENABLED = 'false'
    $env:DEMO_ROLE_USERS_RESET_EXISTING = 'false'
    $env:DEMO_ROLE_USERS_PASSWORD = ''
    $env:DEMO_USERS_ENABLED = 'false'
    $env:DEMO_USERS_PASSWORD = ''
    $originalAppEnvironment = $previousEnvironment['APP_ENV']
    if ($null -eq $originalAppEnvironment) {
        Remove-Item 'Env:APP_ENV' -ErrorAction SilentlyContinue
    } else {
        $env:APP_ENV = $originalAppEnvironment
    }

    docker compose 'up' '-d' '--force-recreate' 'backend'
    if ($LASTEXITCODE -ne 0) {
        throw 'Las cuentas se crearon, pero no se pudo reiniciar el backend con el seed desactivado.'
    }
    Wait-ForBackend
    Test-DemoLogin 'encargado-demo@resem.local' 'ENCARGADO_RECINTO' $plainPassword
    Test-DemoLogin 'supervisor-demo@resem.local' 'SUPERVISOR' $plainPassword
    $seedStartAttempted = $false
    if ($ResetExistingPasswords) {
        Write-Output 'Contraseñas de las dos cuentas demo restablecidas y verificadas después del reinicio. El seed quedó desactivado.'
    } else {
        Write-Output 'Cuentas demo verificadas antes y después del reinicio. El seed quedó desactivado.'
    }
} finally {
    if ($seedStartAttempted -and $locationPushed) {
        $env:DEMO_ROLE_USERS_ENABLED = 'false'
        $env:DEMO_ROLE_USERS_RESET_EXISTING = 'false'
        $env:DEMO_ROLE_USERS_PASSWORD = ''
        $env:DEMO_USERS_ENABLED = 'false'
        $env:DEMO_USERS_PASSWORD = ''
        $originalAppEnvironment = $previousEnvironment['APP_ENV']
        if ($null -eq $originalAppEnvironment) {
            Remove-Item 'Env:APP_ENV' -ErrorAction SilentlyContinue
        } else {
            $env:APP_ENV = $originalAppEnvironment
        }
        try {
            docker compose 'up' '-d' '--force-recreate' 'backend'
            if ($LASTEXITCODE -eq 0) {
                Wait-ForBackend
            } else {
                Write-Warning 'No se pudo restablecer el backend con el seed desactivado.'
            }
        } catch {
            Write-Warning 'No se pudo confirmar el backend después del seed; revisa Docker sin compartir secretos.'
        }
    }
    if ($locationPushed) {
        Pop-Location
    }
    Restore-ProcessEnvironment
    if ($passwordPointer -ne [IntPtr]::Zero) {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPointer)
    }
    if ($null -ne $securePassword) {
        $securePassword.Dispose()
    }
    $plainPassword = $null
}