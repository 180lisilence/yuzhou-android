# 手工构建 APK：aapt2 link + javac + d8 + zipalign + apksigner（不依赖 Gradle）
$ErrorActionPreference = "Stop"

$BT       = "D:\TOOL\Android\Sdk\build-tools\35.0.0"
$PLATFORM = "D:\TOOL\Android\Sdk\platforms\android-35\android.jar"
$JDK      = "D:\TOOL\jdk\bin"
$PROJ     = "E:\new-address\doubao1\doubao-clone\doubao-clone"
$VPFILE   = "E:\new-address\doubao1\version.properties"
$OUT      = Join-Path $PROJ "build"

if (Test-Path $OUT) { Remove-Item $OUT -Recurse -Force }
New-Item -ItemType Directory -Force "$OUT\compiled","$OUT\gen","$OUT\classes","$OUT\dex" | Out-Null

Write-Host "[1/6] aapt2 compile"
& "$BT\aapt2.exe" compile --dir "$PROJ\res" -o "$OUT\compiled\res.zip"

# 版本号从 version.properties 读取
$VC = 2
$VN = "1.1.0"
if (Test-Path $VPFILE) {
  foreach ($line in Get-Content $VPFILE) {
    if ($line -match '^versionCode=(\d+)') { $VC = $Matches[1] }
    if ($line -match '^versionName=([0-9\.]+)') { $VN = $Matches[1] }
  }
}
# 用临时 Manifest 写入版本号（aapt2 的 --version-code 在本环境不生效）
$mf = Get-Content "$PROJ\AndroidManifest.xml" -Raw
$mf = [regex]::Replace($mf, 'android:versionCode="\d+"', ('android:versionCode="' + $VC + '"'))
$mf = [regex]::Replace($mf, 'android:versionName="[^"]*"', ('android:versionName="' + $VN + '"'))
[System.IO.File]::WriteAllText("$OUT\AndroidManifest.xml", $mf, (New-Object System.Text.UTF8Encoding($false)))
& "$BT\aapt2.exe" link -o "$OUT\base.apk" `
  -I $PLATFORM `
  --manifest "$OUT\AndroidManifest.xml" `
  -R "$OUT\compiled\res.zip" `
  --java "$OUT\gen" `
  --auto-add-overlay

Write-Host "[3/6] javac"
$src = Get-ChildItem "$PROJ\java" -Recurse -Filter *.java | ForEach-Object { $_.FullName }
$rJava = Get-ChildItem "$OUT\gen" -Recurse -Filter R.java | ForEach-Object { $_.FullName }
$all = @($src) + @($rJava)
& "$JDK\javac.exe" -source 8 -target 8 -encoding UTF-8 -nowarn -bootclasspath $PLATFORM -d "$OUT\classes" @all
if ($LASTEXITCODE -ne 0) { throw "javac 失败" }

Write-Host "[4/6] d8"
$classDir = "$OUT\classes"
& "$JDK\jar.exe" cf "$OUT\classes.jar" -C $classDir .
& "$BT\d8.bat" --min-api 21 --lib $PLATFORM --output "$OUT\dex" "$OUT\classes.jar"
if ($LASTEXITCODE -ne 0) { throw "d8 失败" }

Write-Host "[5/6] 打包 classes.dex"
Copy-Item "$OUT\base.apk" "$OUT\unsigned.apk" -Force
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open("$OUT\unsigned.apk", 'Update')
try {
  $entryName = "classes.dex"
  $old = $zip.GetEntry($entryName)
  if ($old) { $zip.Delete($entryName) }
  [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
      $zip, "$OUT\dex\classes.dex", $entryName,
      [System.IO.Compression.CompressionLevel]::Optimal) | Out-Null
} finally { $zip.Dispose() }
$chk = [System.IO.Compression.ZipFile]::OpenRead("$OUT\unsigned.apk")
try { if (-not ($chk.Entries | Where-Object { $_.FullName -eq 'classes.dex' })) { throw "classes.dex 未写入" } } finally { $chk.Dispose() }

Write-Host "version: $VN ($VC)"
$KS = "$PROJ\keystore\doubao.jks"
if (!(Test-Path $KS)) {
  New-Item -ItemType Directory -Force "$PROJ\keystore" | Out-Null
  & "$JDK\keytool.exe" -genkeypair -keystore $KS -storepass doubao123 -keypass doubao123 `
    -alias doubao -keyalg RSA -keysize 2048 -validity 10000 `
    -dname "CN=doubao-clone, OU=demo, O=demo, L=Beijing, C=CN" | Out-Null
}
& "$BT\zipalign.exe" -f 4 "$OUT\unsigned.apk" "$OUT\aligned.apk"
& "$BT\apksigner.bat" sign --ks $KS --ks-pass pass:doubao123 --key-pass pass:doubao123 `
  --out "$PROJ\doubao-clone.apk" "$OUT\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "签名失败" }

& "$BT\apksigner.bat" verify --print-certs "$PROJ\doubao-clone.apk" | Select-Object -First 3
Get-ChildItem "$PROJ\doubao-clone.apk" | Select-Object FullName,Length,LastWriteTime | Format-List

