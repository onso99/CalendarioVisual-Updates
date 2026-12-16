$ErrorActionPreference = 'Stop'

$keystoreDirectory = Join-Path $env:USERPROFILE '.android\keystores'
$legacyKeystore = Join-Path $keystoreDirectory 'calendario-legacy.jks'
$newKeystore = Join-Path $keystoreDirectory 'calendario-release-v2.p12'
$lineageFile = Join-Path (Resolve-Path (Join-Path $PSScriptRoot '..')) 'app\signing\certificate-lineage.bin'
$newKeystoreExists = Test-Path -LiteralPath $newKeystore -PathType Leaf

if (-not (Test-Path -LiteralPath $legacyKeystore -PathType Leaf)) {
    throw "Legacy keystore not found at the expected user-profile path."
}
if (Test-Path -LiteralPath $lineageFile) {
    throw "The certificate lineage already exists. Refusing to overwrite it."
}

$sdkRoot = $env:ANDROID_SDK_ROOT
if (-not $sdkRoot) {
    $sdkRoot = $env:ANDROID_HOME
}
if (-not $sdkRoot) {
    $sdkRoot = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
}

$buildTools = Get-ChildItem -Path (Join-Path $sdkRoot 'build-tools') -Directory |
    Where-Object { $_.Name -match '^\d+(\.\d+)*$' } |
    Sort-Object { [version]$_.Name } -Descending |
    Select-Object -First 1
if (-not $buildTools) {
    throw "Android SDK Build Tools were not found."
}

$apksigner = Join-Path $buildTools.FullName 'apksigner.bat'
if (-not (Test-Path -LiteralPath $apksigner -PathType Leaf)) {
    throw "apksigner was not found in the selected Android Build Tools."
}

$keytoolCommand = Get-Command keytool.exe -ErrorAction SilentlyContinue
if ($keytoolCommand) {
    $keytool = $keytoolCommand.Source
} else {
    $keytool = Join-Path $env:ProgramFiles 'Android\Android Studio\jbr\bin\keytool.exe'
}
if (-not (Test-Path -LiteralPath $keytool -PathType Leaf)) {
    throw "keytool was not found. Set JAVA_HOME or install Android Studio."
}

New-Item -ItemType Directory -Path $keystoreDirectory -Force | Out-Null
if ($newKeystoreExists) {
    Write-Host "Reusing the existing new keystore; it will not be overwritten."
} else {
    Write-Host "Creating a new release key outside the repository. Store its password in a password manager."
    & $keytool -genkeypair `
        -alias calendario-release-v2 `
        -keyalg RSA `
        -keysize 3072 `
        -validity 10000 `
        -dname 'CN=Calendario Visual' `
        -keystore $newKeystore `
        -storetype PKCS12
    if ($LASTEXITCODE -ne 0) {
        throw "Could not create the new release keystore."
    }
}

function Read-SecretText([string]$Prompt) {
    $secureValue = Read-Host -Prompt $Prompt -AsSecureString
    $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureValue)
    try {
        [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)
    }
}

$environmentNames = @(
    'CALENDARIO_LEGACY_SIGNING_STORE_PASSWORD',
    'CALENDARIO_LEGACY_SIGNING_KEY_PASSWORD',
    'CALENDARIO_SIGNING_STORE_PASSWORD',
    'CALENDARIO_SIGNING_KEY_PASSWORD'
)

try {
    $env:CALENDARIO_LEGACY_SIGNING_STORE_PASSWORD = Read-SecretText 'Legacy keystore password'
    $env:CALENDARIO_LEGACY_SIGNING_KEY_PASSWORD = Read-SecretText 'Legacy key password'
    $env:CALENDARIO_SIGNING_STORE_PASSWORD = Read-SecretText 'New PKCS#12 password (use the same password for store and key)'
    $env:CALENDARIO_SIGNING_KEY_PASSWORD = $env:CALENDARIO_SIGNING_STORE_PASSWORD

    $lineageDirectory = Split-Path -Parent $lineageFile
    New-Item -ItemType Directory -Path $lineageDirectory -Force | Out-Null
    & $apksigner rotate `
        --out $lineageFile `
        --old-signer `
        --ks $legacyKeystore `
        --ks-pass env:CALENDARIO_LEGACY_SIGNING_STORE_PASSWORD `
        --ks-key-alias key0 `
        --key-pass env:CALENDARIO_LEGACY_SIGNING_KEY_PASSWORD `
        --new-signer `
        --ks $newKeystore `
        --ks-pass env:CALENDARIO_SIGNING_STORE_PASSWORD `
        --ks-key-alias calendario-release-v2 `
        --key-pass env:CALENDARIO_SIGNING_KEY_PASSWORD
    if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $lineageFile -PathType Leaf)) {
        throw "Could not create the signing certificate lineage."
    }

    Write-Host "Certificate lineage created. It contains public certificate history, not private keys."
    Write-Host "Commit app/signing/certificate-lineage.bin; never commit either keystore."
} finally {
    foreach ($name in $environmentNames) {
        Remove-Item -LiteralPath "Env:\$name" -ErrorAction SilentlyContinue
    }
}
