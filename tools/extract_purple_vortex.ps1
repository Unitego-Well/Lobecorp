[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string] $Source,
    [Parameter(Mandatory = $true)]
    [string] $OutputDirectory,
    [switch] $Force
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName PresentationCore

if (-not ('PurpleVortexFrameComposer' -as [type])) {
    Add-Type -TypeDefinition @'
using System;

public static class PurpleVortexFrameComposer {
    public static void Composite(byte[] canvas, byte[] frame) {
        if (canvas.Length != frame.Length) {
            throw new ArgumentException("Frame dimensions do not match the canvas.");
        }

        for (int offset = 0; offset < frame.Length; offset += 4) {
            byte alpha = frame[offset + 3];
            if (alpha == 255) {
                Buffer.BlockCopy(frame, offset, canvas, offset, 4);
            } else if (alpha != 0) {
                throw new ArgumentException("GIF frame contains an unexpected alpha value.");
            }
        }
    }

    public static byte[] PadSquare(byte[] canvas, int width, int height, int side) {
        byte[] result = new byte[side * side * 4];
        int left = (side - width) / 2;
        int top = (side - height) / 2;
        for (int row = 0; row < height; row++) {
            Buffer.BlockCopy(canvas, row * width * 4, result, ((row + top) * side + left) * 4, width * 4);
        }
        return result;
    }
}
'@
}

$sourcePath = (Resolve-Path -LiteralPath $Source).Path
$outputPath = [IO.Path]::GetFullPath($OutputDirectory)
$sourceStream = [IO.File]::OpenRead($sourcePath)
try {
    $decoder = [Windows.Media.Imaging.GifBitmapDecoder]::new(
        $sourceStream,
        [Windows.Media.Imaging.BitmapCreateOptions]::PreservePixelFormat,
        [Windows.Media.Imaging.BitmapCacheOption]::OnLoad)
    $frameCount = $decoder.Frames.Count
    $width = $decoder.Frames[0].PixelWidth
    $height = $decoder.Frames[0].PixelHeight
    $side = [Math]::Max($width, $height)

    for ($frameIndex = 0; $frameIndex -lt $frameCount; $frameIndex++) {
        $outputFile = Join-Path $outputPath "frame_$frameIndex.png"
        if ((Test-Path -LiteralPath $outputFile) -and -not $Force) {
            throw "目标帧已存在：$outputFile"
        }
        $frame = $decoder.Frames[$frameIndex]
        if ($frame.PixelWidth -ne $width -or $frame.PixelHeight -ne $height `
                -or $frame.Metadata.GetQuery('/imgdesc/Left') -ne 0 `
                -or $frame.Metadata.GetQuery('/imgdesc/Top') -ne 0 `
                -or -not $frame.Metadata.GetQuery('/grctlext/TransparencyFlag')) {
            throw "GIF 帧必须覆盖完整画布并提供透明背景：$frameIndex"
        }
        if ([int]$frame.Metadata.GetQuery('/grctlext/Disposal') -notin @(0, 1, 2, 3)) {
            throw "不支持 GIF 帧清理方式：$frameIndex"
        }
    }

    [IO.Directory]::CreateDirectory($outputPath) | Out-Null
    $canvas = [byte[]]::new($width * $height * 4)
    $restoreCanvas = $null
    $previousDisposal = 0
    $frameDelaysMs = [Collections.Generic.List[int]]::new()

    for ($frameIndex = 0; $frameIndex -lt $frameCount; $frameIndex++) {
        if ($previousDisposal -eq 2) {
            [Array]::Clear($canvas, 0, $canvas.Length)
        } elseif ($previousDisposal -eq 3) {
            [Array]::Copy($restoreCanvas, $canvas, $canvas.Length)
        }

        $frame = $decoder.Frames[$frameIndex]
        $disposal = [int]$frame.Metadata.GetQuery('/grctlext/Disposal')
        if ($disposal -eq 3) {
            $restoreCanvas = [byte[]]$canvas.Clone()
        }

        $converted = [Windows.Media.Imaging.FormatConvertedBitmap]::new(
            $frame, [Windows.Media.PixelFormats]::Bgra32, $null, 0)
        $pixels = [byte[]]::new($canvas.Length)
        $converted.CopyPixels($pixels, $width * 4, 0)
        [PurpleVortexFrameComposer]::Composite($canvas, $pixels)

        $squarePixels = [PurpleVortexFrameComposer]::PadSquare($canvas, $width, $height, $side)
        $squareImage = [Windows.Media.Imaging.BitmapSource]::Create(
            $side, $side, 96, 96, [Windows.Media.PixelFormats]::Bgra32, $null, $squarePixels, $side * 4)
        $encoder = [Windows.Media.Imaging.PngBitmapEncoder]::new()
        $encoder.Frames.Add([Windows.Media.Imaging.BitmapFrame]::Create($squareImage))
        $outputFile = Join-Path $outputPath "frame_$frameIndex.png"
        $fileMode = if ($Force) { [IO.FileMode]::Create } else { [IO.FileMode]::CreateNew }
        $outputStream = [IO.File]::Open($outputFile, $fileMode, [IO.FileAccess]::Write)
        try {
            $encoder.Save($outputStream)
        } finally {
            $outputStream.Dispose()
        }

        $frameDelaysMs.Add([int]$frame.Metadata.GetQuery('/grctlext/Delay') * 10)
        $previousDisposal = $disposal
    }

    [pscustomobject]@{
        Frames = $frameCount
        OriginalWidth = $width
        OriginalHeight = $height
        FrameSize = $side
        LeftPadding = [Math]::Floor(($side - $width) / 2)
        TopPadding = [Math]::Floor(($side - $height) / 2)
        DelaysMs = @($frameDelaysMs | Sort-Object -Unique)
    } | ConvertTo-Json -Compress
} finally {
    $sourceStream.Dispose()
}
