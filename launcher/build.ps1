$ErrorActionPreference="Stop"
New-Item -Force -ItemType Directory out | Out-Null
javac -d out Space.java Render.java ../src/main/java/quarry/client/PlanetKernel.java
if ($LASTEXITCODE) { throw "Java build" }
java -cp out quarry.client.Space
if ($LASTEXITCODE) { throw "Space artwork" }
java -cp out quarry.client.Render
if ($LASTEXITCODE) { throw "Artwork" }
$fx="$env:windir\Microsoft.NET\Framework64\v4.0.30319"
& "$fx\csc.exe" /nologo /codepage:65001 /target:winexe /optimize+ /out:out/Quarry-Launcher.exe /win32icon:out/logo.ico /resource:out/space.png,Space /resource:Layout.xaml,Layout /resource:out/orbit.png,Orbit /resource:Iris.png,Iris /resource:../src/main/resources/assets/quarry_client/textures/gui/quarry_mark.png,Mark /reference:System.IO.Compression.dll,System.Web.Extensions.dll,System.Net.Http.dll,System.Windows.Forms.dll,System.Xaml.dll "/lib:$fx\WPF" /reference:WindowsBase.dll,PresentationCore.dll,PresentationFramework.dll *.cs
if ($LASTEXITCODE) { throw "C# build" }
$test=Start-Process .\out\Quarry-Launcher.exe -ArgumentList '--selftest' -PassThru -Wait
if (Test-Path 'out/error.txt') { Get-Content out/error.txt; throw 'Launcher self-test failed' }
if ($test.ExitCode -or !(Test-Path out/preview.png)) { throw "No preview" }

