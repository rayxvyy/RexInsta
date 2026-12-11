# Non-Root (LSPatch) Helper Script for RexInsta
# 1. Merges an APKMirror .apkm bundle into a single Instagram APK using APKEditor.jar.
# 2. Embeds RexInsta.apk into the merged Instagram APK using lspatch.jar (portable non-root).
param(
    [Parameter(Mandatory=$true)][string]$ApkmPath,
    [Parameter(Mandatory=$true)][string]$ModuleApkPath,
    [string]$ApkEditorJar = ".\tools\APKEditor.jar",
    [string]$LspatchJar = ".\tools\lspatch.jar",
    [string]$OutDir = ".\patched_out"
)

New-Item -ItemType Directory -Force $OutDir | Out-Null
$mergedApk = Join-Path $OutDir "instagram_merged.apk"

Write-Host "[1/2] Merging split .apkm bundle into single APK..."
java -jar $ApkEditorJar m -i $ApkmPath -o $mergedApk
if ($LASTEXITCODE -ne 0) { throw "APKEditor merge failed" }

Write-Host "[2/2] Embedding RexInsta module with LSPatch (non-root portable mode)..."
java -jar $LspatchJar $mergedApk -m $ModuleApkPath -o $OutDir
if ($LASTEXITCODE -ne 0) { throw "LSPatch failed" }

Write-Host "Done! Install the patched APK in $OutDir on any non-rooted Android device."
