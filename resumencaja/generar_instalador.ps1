
# Rutas clave
$fx = "C:\JDK-21\javafx-sdk-21.0.7\lib"
$fxBin = "C:\JDK-21\javafx-sdk-21.0.7\bin"
$libs = "libs"
$out = "out"
$runtime = "runtime"
$jdk = "C:\Program Files\Eclipse Adoptium\jdk-21.0.6.7-hotspot"
$moduleSrc = "src\main\java"

# Clase principal
$mainClass = "com.resumencaja.App"

# Eliminar instalador anterior si existe
$exePath = "dist\ResumenCaja-1.0.exe"
if (Test-Path $exePath) {
    try {
        Remove-Item $exePath -Force
        Write-Host " Instalador anterior eliminado."
    }
    catch {
        Write-Host " No se pudo eliminar el instalador anterior: $_"
    }
}

# Crear carpeta de salida si no existe
if (!(Test-Path $out)) {
    New-Item -ItemType Directory -Path $out | Out-Null
    Write-Host " Carpeta de salida creada."
}

# Compilar archivos Java (modo modular)
Write-Host " Compilando archivos Java (modo modular)..."
$moduleInfo = "$moduleSrc\module-info.java"
$javaFiles = Get-ChildItem -Recurse -Path "$moduleSrc\com\resumencaja" -Filter *.java | ForEach-Object { $_.FullName }

$javacArgs = @(
    "--module-path", "$fx;$libs",
    "--add-modules", "javafx.controls,javafx.fxml",
    "-d", $out,
    $moduleInfo
) + $javaFiles

& javac @javacArgs
if ($LASTEXITCODE -ne 0) {
    Write-Host " ERROR: Falló la compilación."
    exit 1
}

# Copiar recursos
Write-Host " Copiando recursos..."
$resourcePaths = @("src\main\resources", "src\main\resources\com\resumencaja")
foreach ($resourcePath in $resourcePaths) {
    if (Test-Path $resourcePath) {
        Get-ChildItem -Recurse -File $resourcePath | ForEach-Object {
            $destPath = $_.FullName.Replace($resourcePath, $out)
            $destDir = Split-Path $destPath
            if (!(Test-Path $destDir)) {
                New-Item -ItemType Directory -Path $destDir | Out-Null
            }
            Copy-Item $_.FullName $destPath -Force
        }
    }
}

# Crear archivo JAR ejecutable
Write-Host " Creando archivo JAR ejecutable..."
jar --create --file app.jar --main-class $mainClass -C $out .

if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: Falló la creación del JAR."
    exit 1
}

# Verificar contenido del JAR
Write-Host "Verificando contenido del JAR..."
$jarContents = & jar tf app.jar
$jarContents | ForEach-Object { " - $_" }

if (-not ($jarContents -match "com/resumencaja/login.fxml")) {
    Write-Host " ⚠ Advertencia: login.fxml no se encuentra dentro del JAR."
}
if (-not ($jarContents -match "com/resumencaja/raspy.png")) {
    Write-Host " ⚠ Advertencia: raspy.png no se encuentra dentro del JAR."
}

# Crear runtime-image con jlink (si no existe)
if (!(Test-Path $runtime)) {
    Write-Host " Generando runtime con jlink..."
    & "$jdk\bin\jlink.exe" `
        --module-path "$fx;$jdk\jmods" `
        --add-modules javafx.controls,javafx.fxml,javafx.graphics,javafx.base,java.logging `
        --output $runtime `
        --strip-debug --compress=2 --no-header-files --no-man-pages
}

# Copiar DLLs necesarios
$dllTarget = "$runtime\bin"
if (Test-Path $dllTarget) {
    Write-Host " Copiando DLLs al runtime..."
    Copy-Item "$fxBin\*.dll" -Destination $dllTarget -Force
}

# Crear instalador con jpackage
Write-Host "Generando instalador EXE con jpackage..."
jpackage `
    --name ResumenCaja `
    --input . `
    --main-jar app.jar `
    --main-class $mainClass `
    --type exe `
    --dest dist `
    --runtime-image $runtime `
    --java-options "-Xmx512m -Duser.language=es -Duser.country=CL -Duser.variant=traditional"

if ($LASTEXITCODE -eq 0) {
    Write-Host " ✅ Instalador generado correctamente en la carpeta 'dist'."
}
else {
    Write-Host " ❌ Error al generar el instalador."
}
