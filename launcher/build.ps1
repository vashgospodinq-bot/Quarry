$ErrorActionPreference="Stop"
New-Item -Force -ItemType Directory out | Out-Null
javac -d out Space.java Render.java ../src/main/java/quarry/client/PlanetKernel.java
if ($LASTEXITCODE) { throw "Java build" }
java -cp out quarry.client.Space
if ($LASTEXITCODE) { throw "Space artwork" }
java -cp out quarry.client.Render
if ($LASTEXITCODE) { throw "Artwork" }
python -m pip install --quiet --only-binary=:all: --upgrade Pillow
if ($LASTEXITCODE) { throw "Image tools" }
python Covers.py
if ($LASTEXITCODE) { throw "Artwork cache" }
$fx="$env:windir\Microsoft.NET\Framework64\v4.0.30319"
& "$fx\csc.exe" /nologo /codepage:65001 /target:winexe /optimize+ /out:out/Quarry-Launcher.exe /win32icon:out/logo.ico /resource:out/covers.zip,Covers /resource:out/space.png,Space /resource:Layout.xaml,Layout /resource:out/orbit.png,Orbit /resource:Iris.png,Iris /resource:../src/main/resources/assets/quarry_client/textures/gui/quarry_mark.png,Mark /reference:System.IO.Compression.dll,System.Web.Extensions.dll,System.Net.Http.dll,System.Windows.Forms.dll,System.Xaml.dll "/lib:$fx\WPF" /reference:WindowsBase.dll,PresentationCore.dll,PresentationFramework.dll *.cs
if ($LASTEXITCODE) { throw "C# build" }
$test=Start-Process .\out\Quarry-Launcher.exe -ArgumentList '--selftest' -PassThru -Wait
if (Test-Path 'out/error.txt') { Get-Content out/error.txt; throw 'Launcher self-test failed' }
if ($test.ExitCode -or !(Test-Path out/preview.png)) { throw "No preview" }

$smoke=Start-Process .\out\Quarry-Launcher.exe -ArgumentList '--catalog-test' -PassThru -Wait
if(Test-Path 'out/catalog.txt'){Get-Content out/catalog.txt}
if($smoke.ExitCode){Get-Content out/error.txt; Write-Warning "Live Modrinth check failed"}
if(Get-Command Get-MpComputerStatus -ErrorAction SilentlyContinue){
 try{
   $status=Get-MpComputerStatus -ErrorAction Stop
   if($status.AntivirusEnabled){
     Start-MpScan -ScanType CustomScan -ScanPath (Resolve-Path out/Quarry-Launcher.exe).Path -ErrorAction Stop
     Write-Host "Defender scan finished"
   }else{Write-Warning "Defender inactive"}
 }catch{Write-Warning $_}
}else{Write-Warning "Defender unavailable"}
if(!(Test-Path out/Quarry-Launcher.exe)){throw "Missing binary"}
if(Test-Path out/catalog-preview-error.txt){Get-Content out/catalog-preview-error.txt}
Get-FileHash out/Quarry-Launcher.exe | Format-List

if(Test-Path out/art.txt){Get-Content out/art.txt}
