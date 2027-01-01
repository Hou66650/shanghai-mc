param([Parameter(Mandatory=$true)][string]$JavaBin,[Parameter(Mandatory=$true)][string]$PrismLibraries,[Parameter(Mandatory=$true)][string]$Python,[Parameter(Mandatory=$true)][string]$IntermediaryClasspath)
$ErrorActionPreference="Stop"
$p=$PSScriptRoot
$ad=Join-Path $p "build/tools"
$cl="$p/classes"
[void](New-Item -ItemType Directory -Path $cl -Force)
$all=(Get-ChildItem $PrismLibraries -Recurse -File -Filter "*.jar"|Where-Object Name -NotMatch 'client.*1\.20\.1|^minecraft.*|natives-'|Select-Object -ExpandProperty FullName) -join ';'
$files=(Get-ChildItem "$p/src" -Filter '*.java' -Recurse).FullName
& "$JavaBin/javac.exe" -proc:none --release 17 -encoding UTF-8 -cp "$ad/named.jar;$ad/fabric-api-compile.jar;$all" -d "$cl" @files
if($LASTEXITCODE -ne 0){throw "Compile failed"}
& "$JavaBin/javac.exe" --release 17 -encoding UTF-8 -cp $cl -d "$p/check" "$p/TestFront.java"
if($LASTEXITCODE -ne 0){throw "Test compile failed"}
& "$JavaBin/java.exe" -cp "$cl;$p/check" cn.shanghai.army.front.TestFront
if($LASTEXITCODE -ne 0){throw "Simulation failed"}
& $Python -c "import pathlib,zipfile,sys;p=pathlib.Path(sys.argv[1]);z=zipfile.ZipFile(p/'named-mod.jar','w');[z.write(f,f.relative_to(p/'classes')) for f in (p/'classes').rglob('*.class')];z.close()" $p
$r="$p/remap-$([DateTime]::Now.Ticks).jar"
& "$JavaBin/java.exe" -Xmx768m -cp "$ad/tiny-remapper-0.10.4-fat.jar" net.fabricmc.tinyremapper.Main "$p/named-mod.jar" $r "$ad/yarn.tiny" named intermediary "$ad/named.jar" --ignoreConflicts
if($LASTEXITCODE -ne 0){throw "Remap failed"}
& "$JavaBin/javac.exe" -proc:none --release 17 -encoding UTF-8 -cp "$r;$IntermediaryClasspath;$all" -d "$p/opt-bin" "$p/opt/Kit.java" "$p/opt/View.java" "$p/opt/Controls.java"
if($LASTEXITCODE -ne 0){throw "Optics compile failed"}
& $Python "$p/mesh.py"
if($LASTEXITCODE -ne 0){throw "Models failed"}
& $Python "$p/release.py"  $r

if($LASTEXITCODE -ne 0){throw "Package failed"}
