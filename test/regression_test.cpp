#include <iostream>
#include <vector>
#include <cmath>
#include <limits>
#include <cassert>

#include "light_rumor/Common.h"
#include "light_rumor/Dither.h"
#include "light_rumor/ImageWriter.h"
#include "light_rumor/DenoiseEngine.h"
#include "light_rumor/AstroAligner.h"
#include "light_rumor/FocusStacker.h"
#include "light_rumor/SoftProofingEngine.h"
#include "light_rumor/MaskEngine.h"
#include "light_rumor/LensfunIntegration.h"
#include "light_rumor/ExportPipeline.h"

#define REG_ASSERT(cond, msg) do { if (!(cond)) { std::cerr << "[FAIL] " << msg << " (" << __FILE__ << ":" << __LINE__ << ")\n"; return 1; } } while (0)

int main() {
    using namespace lightrumor;

    // 1. P0-1: High-contrast quality=100 JPEG must produce valid SOI..EOI
    {
        const int w = 16, h = 16;
        std::vector<uint8_t> rgb(w * h * 3, 0);
        for (int y = 0; y < h; ++y) {
            for (int x = 0; x < w; ++x) {
                uint8_t v = ((x / 4 + y / 4) % 2 == 0) ? 255 : 0;
                rgb[(y * w + x) * 3 + 0] = v;
                rgb[(y * w + x) * 3 + 1] = v;
                rgb[(y * w + x) * 3 + 2] = v;
            }
        }
        std::vector<uint8_t> jpeg;
        bool ok = ImageWriter::writeJPEGMemory(rgb.data(), w, h, 100, ChromaSubsampling::YUV444, nullptr, jpeg);
        REG_ASSERT(ok && jpeg.size() > 100, "quality=100 JPEG write failed");
        REG_ASSERT(jpeg[0] == 0xFF && jpeg[1] == 0xD8, "Missing JPEG SOI");
        REG_ASSERT(jpeg[jpeg.size() - 2] == 0xFF && jpeg[jpeg.size() - 1] == 0xD9, "Missing JPEG EOI");
    }

    // 2. P0-5: DenoiseEngine::applySharpening with 1px width & null/zero guards
    {
        std::vector<FloatRGBA> src(16, FloatRGBA(0.5f, 0.5f, 0.5f, 1.0f));
        std::vector<FloatRGBA> dst(16);
        DenoiseEngine::applySharpening(src.data(), dst.data(), 1, 16, 50.0f, 2.0f, 25.0f, 20.0f, false);
        REG_ASSERT(std::isfinite(dst[0].r), "1px sharpen output must be finite");
        DenoiseEngine::applyLuminanceNR(nullptr, nullptr, 0, 0, 50.0f, 50.0f, 0.0f);
        DenoiseEngine::applyChromaNR(nullptr, nullptr, -1, 10, 50.0f, 50.0f, 50.0f);
    }

    // 3. P0-6: Dither NaN/Inf/HDR safety + AstroAligner warpFrame NaN transform safety
    {
        float nanVal = std::numeric_limits<float>::quiet_NaN();
        float infVal = std::numeric_limits<float>::infinity();
        REG_ASSERT(Dither::quantize8(nanVal, 0, 0, 0, true) == 0, "quantize8(NaN) must be 0");
        REG_ASSERT(Dither::quantize16(nanVal, 0, 0, 0, true) == 0, "quantize16(NaN) must be 0");
        REG_ASSERT(Dither::quantize8(infVal, 0, 0, 0, false) == 0, "quantize8(Inf) must be 0");
        REG_ASSERT(Dither::quantize8(10.0f, 0, 0, 0, false) == 255, "quantize8(HDR) must clamp to 255");

        std::vector<FloatRGBA> frame(16, FloatRGBA(0.5f, 0.5f, 0.5f, 1.0f));
        std::vector<FloatRGBA> warped;
        AffineTransform2D nanTf;
        nanTf.tx = nanVal;
        AstroAligner::warpFrame(frame, 4, 4, nanTf, warped);
        REG_ASSERT(warped.size() == 16 && warped[0].r == 0.0f, "warpFrame with NaN must safely skip");
    }

    // 4. P0-7: Undersized buffer & negative dimension guards across engines
    {
        std::vector<FloatRGBA> tiny(2);
        std::vector<float> sharp;
        FocusStacker::computeSharpnessMap(tiny, 10, 10, 1, sharp);
        REG_ASSERT(sharp.empty(), "FocusStacker must reject undersized buffer");

        std::vector<FloatRGBA> proofOut;
        std::vector<float> gamutMask;
        SoftProofConfig spCfg;
        REG_ASSERT(!SoftProofingEngine::applySoftProof(tiny, 10, 10, spCfg, proofOut, gamutMask),
                   "SoftProofingEngine must reject undersized buffer");

        std::vector<float> mOut;
        MaskLayer layer;
        MaskEngine::evaluateSingleMask(layer, tiny, -1, 10, {}, mOut);
        REG_ASSERT(mOut.empty(), "MaskEngine must reject negative width");

        LensfunIntegration::applyDefringe(nullptr, nullptr, 10, 10, 50.0f, 50.0f);
    }


    // 5. P1-3: ExportPipeline neutral gray monochrome preservation & HDR passthrough
    {
        std::vector<FloatRGBA> src = {
            FloatRGBA(0.18f, 0.18f, 0.18f, 1.0f),
            FloatRGBA(2.0f, 1.2f, 0.8f, 1.0f)
        };
        std::vector<FloatRGBA> out;
        DevelopmentParams monoParams;
        monoParams.isMonochrome = true;
        ExportPipeline::processTileLinear(src, 2, 1, 2, 1, 0, monoParams, out);
        REG_ASSERT(std::fabs(out[0].r - 0.18f) < 0.01f, "Neutral gray monochrome luminance must be preserved");

        DevelopmentParams defaultParams;
        ExportPipeline::processTileLinear(src, 2, 1, 2, 1, 0, defaultParams, out);
        REG_ASSERT(out[1].r > 1.5f, "Default develop must preserve HDR linear values > 1.0");
    }

    // 6. P1-4: Unknown lens must return false instead of silently applying Sony 24-70mm
    {
        LensfunIntegration lf;
        lf.init();
        ExifMetadata unknownExif;
        unknownExif.make = "UnknownOptics";
        unknownExif.lensModel = "Completely Unknown Vintage Lens 58mm";
        unknownExif.focalLength = 58.0;
        LensProfile prof;
        REG_ASSERT(!lf.findProfile(unknownExif, prof), "Unknown lens must not match fallback profile");
    }

    // 7. P1-5: MaskEngine local WB (+ warms), Highlights (+ boosts), Clarity HDR non-negative
    {
        std::vector<FloatRGBA> px = { FloatRGBA(0.5f, 0.5f, 0.5f, 1.0f) };
        std::vector<float> mask = { 1.0f };
        LocalAdjustmentParams warm;
        warm.kelvinOffset = 1000.0f;
        MaskEngine::applyLocalAdjustments(px, 1, 1, mask, warm);
        REG_ASSERT(px[0].r > 0.5f && px[0].b < 0.5f, "Positive local kelvinOffset must warm (+R, -B)");

        std::vector<FloatRGBA> hiPx = { FloatRGBA(1.2f, 1.2f, 1.2f, 1.0f) };
        LocalAdjustmentParams hiBoost;
        hiBoost.highlights = 50.0f;
        MaskEngine::applyLocalAdjustments(hiPx, 1, 1, mask, hiBoost);
        REG_ASSERT(hiPx[0].r > 1.2f, "Positive local highlights must boost, not compress");

        std::vector<FloatRGBA> hdrPx = { FloatRGBA(3.0f, 3.0f, 3.0f, 1.0f) };
        LocalAdjustmentParams clarityAdj;
        clarityAdj.clarity = 100.0f;
        MaskEngine::applyLocalAdjustments(hdrPx, 1, 1, mask, clarityAdj);
        REG_ASSERT(hdrPx[0].r >= 0.0f, "Local clarity must never produce negative HDR RGB");
    }

    std::cout << "[PASS] Plan 1 & Plan 2 cpp-core regression tests passed.\n";
    return 0;
}
