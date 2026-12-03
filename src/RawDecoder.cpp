#include "light_rumor/RawDecoder.h"
#include "light_rumor/ImageWriter.h"
#include <fstream>
#include <iostream>
#include <cmath>
#include <cstring>
#include <random>

#if defined(LIGHT_RUMOR_ENABLE_LIBRAW)
#include <libraw/libraw.h>
#endif

namespace lightrumor {

struct RawDecoder::Impl {
#if defined(LIGHT_RUMOR_ENABLE_LIBRAW)
    LibRaw rawProcessor;
    bool hasLibRaw = true;
#else
    bool hasLibRaw = false;
#endif
};

RawDecoder::RawDecoder() : m_impl(std::make_unique<Impl>()) {}

RawDecoder::~RawDecoder() {
    close();
}

void RawDecoder::close() {
    m_width = 0;
    m_height = 0;
    m_rawWidth = 0;
    m_rawHeight = 0;
    m_isLoaded = false;
    m_linearBuffer.clear();
    m_linearBuffer.shrink_to_fit();
#if defined(LIGHT_RUMOR_ENABLE_LIBRAW)
    m_impl->rawProcessor.recycle();
#endif
}

namespace {

inline uint16_t readU16(const uint8_t* p, bool le) {
    return le ? static_cast<uint16_t>(p[0] | (p[1] << 8))
              : static_cast<uint16_t>((p[0] << 8) | p[1]);
}

inline uint32_t readU32(const uint8_t* p, bool le) {
    return le ? (static_cast<uint32_t>(p[0]) |
                (static_cast<uint32_t>(p[1]) << 8) |
                (static_cast<uint32_t>(p[2]) << 16) |
                (static_cast<uint32_t>(p[3]) << 24))
              : ((static_cast<uint32_t>(p[0]) << 24) |
                (static_cast<uint32_t>(p[1]) << 16) |
                (static_cast<uint32_t>(p[2]) << 8) |
                static_cast<uint32_t>(p[3]));
}

bool decodeTiffDngInternal(const uint8_t* data, size_t size,
                           int32_t& outW, int32_t& outH,
                           std::vector<FloatRGBA>& outLinearBuffer,
                           ExifMetadata& outMeta) {
    if (!data || size < 16) return false;
    bool le = false;
    if (data[0] == 'I' && data[1] == 'I' && data[2] == 0x2A && data[3] == 0x00) {
        le = true;
    } else if (data[0] == 'M' && data[1] == 'M' && data[2] == 0x00 && data[3] == 0x2A) {
        le = false;
    } else {
        return false;
    }

    size_t ifdOffset = static_cast<size_t>(readU32(data + 4, le));
    if (ifdOffset > size || ifdOffset + 2 > size) return false;

    uint16_t numEntries = readU16(data + ifdOffset, le);
    size_t ifdEntriesSize = static_cast<size_t>(numEntries) * 12;
    if (ifdOffset + 2 > size || ifdOffset + 2 + ifdEntriesSize > size) return false;

    uint32_t width = 0, height = 0;
    uint32_t bitsPerSample = 8;
    uint32_t samplesPerPixel = 3;
    uint32_t stripOffset = 0;
    uint32_t compression = 1;

    for (uint16_t i = 0; i < numEntries; ++i) {
        const uint8_t* entry = data + ifdOffset + 2 + static_cast<size_t>(i) * 12;
        uint16_t tag = readU16(entry, le);
        uint16_t type = readU16(entry + 2, le);
        uint32_t count = readU32(entry + 4, le);
        uint32_t val = (type == 3 && count <= 2) ? readU16(entry + 8, le) : readU32(entry + 8, le);

        if (tag == 0x0100) width = val;
        else if (tag == 0x0101) height = val;
        else if (tag == 0x0102) {
            if (count == 1) bitsPerSample = val;
            else if (count == 2) bitsPerSample = readU16(entry + 8, le);
            else if (static_cast<size_t>(val) + 2 <= size) bitsPerSample = readU16(data + val, le);
        }
        else if (tag == 0x0103) compression = val;
        else if (tag == 0x0111) {
            if (count > 1) return false;
            stripOffset = val;
        }
        else if (tag == 0x0115) samplesPerPixel = val;
    }

    if (width == 0 || height == 0 || compression != 1) return false;
    if (width > 16384 || height > 16384) return false;
    if (samplesPerPixel == 0 || samplesPerPixel > 4) return false;
    if (bitsPerSample != 8 && bitsPerSample != 16) return false;

    uint64_t totalPixels = static_cast<uint64_t>(width) * static_cast<uint64_t>(height);
    if (totalPixels > 200000000ULL) return false;

    size_t pixelCount = static_cast<size_t>(totalPixels);
    size_t bytesPerSample = (bitsPerSample <= 8) ? 1 : 2;
    uint64_t reqBytes64 = totalPixels * samplesPerPixel * bytesPerSample;
    if (static_cast<size_t>(stripOffset) > size || reqBytes64 > static_cast<uint64_t>(size - stripOffset)) return false;

    outLinearBuffer.resize(pixelCount);
    const uint8_t* src = data + stripOffset;

    if (bytesPerSample == 2) {
        for (size_t i = 0; i < pixelCount; ++i) {
            if (samplesPerPixel >= 3) {
                float r = static_cast<float>(readU16(src + (i * samplesPerPixel + 0) * 2, le)) / 65535.0f;
                float g = static_cast<float>(readU16(src + (i * samplesPerPixel + 1) * 2, le)) / 65535.0f;
                float b = static_cast<float>(readU16(src + (i * samplesPerPixel + 2) * 2, le)) / 65535.0f;
                outLinearBuffer[i] = FloatRGBA(r, g, b, 1.0f);
            } else {
                float v = static_cast<float>(readU16(src + (i * samplesPerPixel) * 2, le)) / 65535.0f;
                outLinearBuffer[i] = FloatRGBA(v, v, v, 1.0f);
            }
        }
    } else {
        for (size_t i = 0; i < pixelCount; ++i) {
            if (samplesPerPixel >= 3) {
                float r = static_cast<float>(src[i * samplesPerPixel + 0]) / 255.0f;
                float g = static_cast<float>(src[i * samplesPerPixel + 1]) / 255.0f;
                float b = static_cast<float>(src[i * samplesPerPixel + 2]) / 255.0f;
                outLinearBuffer[i] = FloatRGBA(r, g, b, 1.0f);
            } else {
                float v = static_cast<float>(src[i * samplesPerPixel]) / 255.0f;
                outLinearBuffer[i] = FloatRGBA(v, v, v, 1.0f);
            }
        }
    }

    outW = static_cast<int32_t>(width);
    outH = static_cast<int32_t>(height);
    outMeta.make = "DNG/TIFF";
    outMeta.model = "LinearRaw";
    return true;
}

} // namespace

bool RawDecoder::openFile(const std::string& filePath) {
    close();

#if defined(LIGHT_RUMOR_ENABLE_LIBRAW)
    int ret = m_impl->rawProcessor.open_file(filePath.c_str());
    if (ret == LIBRAW_SUCCESS) {
        ret = m_impl->rawProcessor.unpack();
        if (ret == LIBRAW_SUCCESS) {
            const auto& idata = m_impl->rawProcessor.imgdata.idata;
            const auto& other = m_impl->rawProcessor.imgdata.other;
            const auto& lens = m_impl->rawProcessor.imgdata.lens;

            m_metadata.make = idata.make ? idata.make : "Camera";
            m_metadata.model = idata.model ? idata.model : "RawModel";
            m_metadata.lensModel = lens.Lens ? lens.Lens : "Standard Lens";
            m_metadata.isoSpeed = static_cast<uint32_t>(other.iso_speed);
            m_metadata.exposureTime = other.shutter > 0 ? other.shutter : 1.0 / 250.0;
            m_metadata.fNumber = other.aperture > 0 ? other.aperture : 2.8;
            m_metadata.focalLength = other.focal_len > 0 ? other.focal_len : 50.0;

            m_impl->rawProcessor.imgdata.params.output_bps = 16;
            m_impl->rawProcessor.imgdata.params.gamm[0] = 1.0f;
            m_impl->rawProcessor.imgdata.params.gamm[1] = 1.0f;
            m_impl->rawProcessor.imgdata.params.no_auto_bright = 1;
            m_impl->rawProcessor.imgdata.params.use_camera_wb = 0;
            m_impl->rawProcessor.imgdata.params.output_color = 0;

            ret = m_impl->rawProcessor.dcraw_process();
            if (ret == LIBRAW_SUCCESS) {
                libraw_processed_image_t* image = m_impl->rawProcessor.dcraw_make_mem_image(&ret);
                if (image && image->type == LIBRAW_IMAGE_BITMAP && image->bits == 16 &&
                    (image->colors == 3 || image->colors == 1)) {
                    const size_t totalPixels = static_cast<size_t>(image->width) * static_cast<size_t>(image->height);
                    const size_t requiredBytes = totalPixels * static_cast<size_t>(image->colors) * sizeof(uint16_t);
                    if (image->data_size < requiredBytes) {
                        LibRaw::dcraw_clear_mem(image);
                        return false;
                    }
                    m_width = image->width;
                    m_height = image->height;
                    m_rawWidth = m_width;
                    m_rawHeight = m_height;

                    m_linearBuffer.resize(totalPixels);
                    const uint16_t* src16 = reinterpret_cast<const uint16_t*>(image->data);

                    if (image->colors == 3) {
                        for (size_t i = 0; i < totalPixels; ++i) {
                            float r = static_cast<float>(src16[i * 3 + 0]) / 65535.0f;
                            float g = static_cast<float>(src16[i * 3 + 1]) / 65535.0f;
                            float b = static_cast<float>(src16[i * 3 + 2]) / 65535.0f;
                            m_linearBuffer[i] = FloatRGBA(r, g, b, 1.0f);
                        }
                    } else {
                        for (size_t i = 0; i < totalPixels; ++i) {
                            float v = static_cast<float>(src16[i]) / 65535.0f;
                            m_linearBuffer[i] = FloatRGBA(v, v, v, 1.0f);
                        }
                    }

                    LibRaw::dcraw_clear_mem(image);
                    m_isLoaded = true;
                    return true;
                }
                if (image) LibRaw::dcraw_clear_mem(image);
            }
        }
        m_impl->rawProcessor.recycle();
    }
#endif

    // Fallback: Read file into memory and decode via built-in DNG/TIFF parser
    std::ifstream file(filePath, std::ios::binary | std::ios::ate);
    if (!file.is_open()) {
        std::cerr << "[RawDecoder] Cannot open RAW file: " << filePath << std::endl;
        return false;
    }
    std::streamsize size = file.tellg();
    if (size <= 0) return false;
    std::vector<uint8_t> buffer(static_cast<size_t>(size));
    file.seekg(0);
    file.read(reinterpret_cast<char*>(buffer.data()), size);
    file.close();

    return openBuffer(buffer.data(), buffer.size());
}

bool RawDecoder::openBuffer(const uint8_t* data, size_t size) {
    close();
#if defined(LIGHT_RUMOR_ENABLE_LIBRAW)
    int ret = m_impl->rawProcessor.open_buffer(data, size);
    if (ret == LIBRAW_SUCCESS) {
        ret = m_impl->rawProcessor.unpack();
        if (ret == LIBRAW_SUCCESS) {
            const auto& idata = m_impl->rawProcessor.imgdata.idata;
            const auto& other = m_impl->rawProcessor.imgdata.other;
            const auto& lens = m_impl->rawProcessor.imgdata.lens;

            m_metadata.make = idata.make ? idata.make : "Camera";
            m_metadata.model = idata.model ? idata.model : "RawModel";
            m_metadata.lensModel = lens.Lens ? lens.Lens : "Standard Lens";
            m_metadata.isoSpeed = static_cast<uint32_t>(other.iso_speed);
            m_metadata.exposureTime = other.shutter > 0 ? other.shutter : 1.0 / 250.0;
            m_metadata.fNumber = other.aperture > 0 ? other.aperture : 2.8;
            m_metadata.focalLength = other.focal_len > 0 ? other.focal_len : 50.0;

            m_impl->rawProcessor.imgdata.params.output_bps = 16;
            m_impl->rawProcessor.imgdata.params.gamm[0] = 1.0f;
            m_impl->rawProcessor.imgdata.params.gamm[1] = 1.0f;
            m_impl->rawProcessor.imgdata.params.no_auto_bright = 1;
            m_impl->rawProcessor.imgdata.params.use_camera_wb = 0;
            m_impl->rawProcessor.imgdata.params.output_color = 0;

            ret = m_impl->rawProcessor.dcraw_process();
            if (ret == LIBRAW_SUCCESS) {
                libraw_processed_image_t* image = m_impl->rawProcessor.dcraw_make_mem_image(&ret);
                if (image && image->type == LIBRAW_IMAGE_BITMAP && image->bits == 16 &&
                    (image->colors == 3 || image->colors == 1)) {
                    const size_t totalPixels = static_cast<size_t>(image->width) * static_cast<size_t>(image->height);
                    const size_t requiredBytes = totalPixels * static_cast<size_t>(image->colors) * sizeof(uint16_t);
                    if (image->data_size < requiredBytes) {
                        LibRaw::dcraw_clear_mem(image);
                        return false;
                    }
                    m_width = image->width;
                    m_height = image->height;
                    m_rawWidth = m_width;
                    m_rawHeight = m_height;

                    m_linearBuffer.resize(totalPixels);
                    const uint16_t* src16 = reinterpret_cast<const uint16_t*>(image->data);

                    if (image->colors == 3) {
                        for (size_t i = 0; i < totalPixels; ++i) {
                            float r = static_cast<float>(src16[i * 3 + 0]) / 65535.0f;
                            float g = static_cast<float>(src16[i * 3 + 1]) / 65535.0f;
                            float b = static_cast<float>(src16[i * 3 + 2]) / 65535.0f;
                            m_linearBuffer[i] = FloatRGBA(r, g, b, 1.0f);
                        }
                    } else {
                        for (size_t i = 0; i < totalPixels; ++i) {
                            float v = static_cast<float>(src16[i]) / 65535.0f;
                            m_linearBuffer[i] = FloatRGBA(v, v, v, 1.0f);
                        }
                    }

                    LibRaw::dcraw_clear_mem(image);
                    m_isLoaded = true;
                    return true;
                }
                if (image) LibRaw::dcraw_clear_mem(image);
            }
        }
        m_impl->rawProcessor.recycle();
    }
#endif

    // Built-in DNG/TIFF decode fallback
    if (decodeTiffDngInternal(data, size, m_width, m_height, m_linearBuffer, m_metadata)) {
        m_rawWidth = m_width;
        m_rawHeight = m_height;
        m_isLoaded = true;
        return true;
    }

    std::cerr << "[RawDecoder] Failed to decode raw image from buffer." << std::endl;
    return false;
}

bool RawDecoder::extractTile(int32_t tileX, int32_t tileY, 
                             int32_t tileW, int32_t tileH, 
                             int32_t padding, 
                             std::vector<FloatRGBA>& outBuffer,
                             Rect& outPaddedRect) {
    if (!m_isLoaded || m_linearBuffer.empty()) {
        return false;
    }

    // Compute padded bounds clamped to image bounds
    int32_t paddedX0 = std::max(0, tileX - padding);
    int32_t paddedY0 = std::max(0, tileY - padding);
    int32_t paddedX1 = std::min(m_width, tileX + tileW + padding);
    int32_t paddedY1 = std::min(m_height, tileY + tileH + padding);

    int32_t paddedW = paddedX1 - paddedX0;
    int32_t paddedH = paddedY1 - paddedY0;
    if (paddedW <= 0 || paddedH <= 0) return false;

    outPaddedRect.x = paddedX0;
    outPaddedRect.y = paddedY0;
    outPaddedRect.width = paddedW;
    outPaddedRect.height = paddedH;

    outBuffer.resize(static_cast<size_t>(paddedW) * static_cast<size_t>(paddedH));

    // Extract rows into outBuffer
    for (int32_t py = 0; py < paddedH; ++py) {
        int32_t srcY = paddedY0 + py;
        const FloatRGBA* srcRow = &m_linearBuffer[static_cast<size_t>(srcY) * static_cast<size_t>(m_width) + paddedX0];
        FloatRGBA* dstRow = &outBuffer[static_cast<size_t>(py) * static_cast<size_t>(paddedW)];
        std::memcpy(dstRow, srcRow, sizeof(FloatRGBA) * paddedW);
    }

    return true;
}

bool RawDecoder::generateSyntheticRaw(int32_t width, int32_t height, const ExifMetadata& metadata) {
    if (width <= 0 || height <= 0) return false;
    close();

    m_width = width;
    m_height = height;
    m_rawWidth = width;
    m_rawHeight = height;
    m_metadata = metadata;

    m_linearBuffer.resize(static_cast<size_t>(width) * static_cast<size_t>(height));

    // Generate realistic linear RAW sensor dataset:
    // 1. Top half: Sky gradient with smooth blue gradient (linear values 0.20 to 0.70)
    // 2. Center: Macbeth-like color chart (8 distinct color bands: Red, Orange, Yellow, Green, Aqua, Blue, Purple, Magenta) + Skin tone + Middle gray (0.18) + White (1.0) + Specular highlight (2.5) + Deep shadow (0.01)
    // 3. Bottom half: High frequency resolution test patterns (fine edges, horizontal/vertical frequency sweeps)
    // 4. Added realistic Poisson-Gaussian sensor noise (shot noise + read noise) to test NR

    std::mt19937 rng(1337);
    std::normal_distribution<float> noiseDist(0.0f, 0.015f); // ~1.5% sensor noise

    int32_t chartTop = height / 3;
    int32_t chartBottom = (height * 2) / 3;

    // 8 reference colors + skin tone + neutral tones (Linear RGB values)
    const struct ColorPatch {
        float r, g, b;
    } patches[12] = {
        { 0.70f, 0.08f, 0.08f }, // 0: Red
        { 0.78f, 0.32f, 0.05f }, // 1: Orange
        { 0.75f, 0.65f, 0.06f }, // 2: Yellow
        { 0.08f, 0.55f, 0.10f }, // 3: Green
        { 0.05f, 0.52f, 0.58f }, // 4: Aqua
        { 0.06f, 0.15f, 0.72f }, // 5: Blue
        { 0.40f, 0.08f, 0.60f }, // 6: Purple
        { 0.65f, 0.08f, 0.45f }, // 7: Magenta
        { 0.62f, 0.42f, 0.32f }, // 8: Skin Tone (Caucasian/Asian portrait range)
        { 0.18f, 0.18f, 0.18f }, // 9: Middle Gray 18%
        { 2.50f, 2.50f, 2.50f }, // 10: Specular Highlight (> 1.0, for highlight recovery)
        { 0.015f, 0.015f, 0.015f }// 11: Deep Shadow (for shadow recovery)
    };

    for (int32_t y = 0; y < height; ++y) {
        float v = static_cast<float>(y) / static_cast<float>(height);

        for (int32_t x = 0; x < width; ++x) {
            float u = static_cast<float>(x) / static_cast<float>(width);
            FloatRGBA pixel;

            if (y < chartTop) {
                // Sky gradient: Smooth transition from deep blue to cyan-blue
                float skyR = 0.15f * (1.0f - v * 1.5f) + 0.30f * (v * 1.5f);
                float skyG = 0.30f * (1.0f - v * 1.5f) + 0.55f * (v * 1.5f);
                float skyB = 0.65f * (1.0f - v * 1.5f) + 0.75f * (v * 1.5f);
                pixel.r = skyR;
                pixel.g = skyG;
                pixel.b = skyB;
            } else if (y < chartBottom) {
                // Color chart band
                int32_t patchIdx = static_cast<int32_t>(u * 12.0f);
                patchIdx = std::clamp(patchIdx, 0, 11);
                pixel.r = patches[patchIdx].r;
                pixel.g = patches[patchIdx].g;
                pixel.b = patches[patchIdx].b;

                // Add fine border around patches
                int32_t localX = static_cast<int32_t>(x - (static_cast<int64_t>(patchIdx) * width / 12));
                int32_t patchW = width / 12;
                if (localX < 4 || localX > patchW - 4 || y - chartTop < 4 || chartBottom - y < 4) {
                    pixel.r = 0.02f;
                    pixel.g = 0.02f;
                    pixel.b = 0.02f;
                }
            } else {
                // Resolution chart & texture area
                if (u < 0.5f) {
                    // Siemens star / frequency bars
                    float freq = 10.0f + u * 200.0f;
                    float wave = std::sin(static_cast<float>(x) * 0.1f * freq) * 0.5f + 0.5f;
                    float base = 0.10f + 0.70f * wave;
                    pixel.r = base;
                    pixel.g = base;
                    pixel.b = base;
                } else {
                    // Fine high-contrast edge step
                    float stepVal = (x % 32 < 16) ? 0.85f : 0.15f;
                    pixel.r = stepVal;
                    pixel.g = stepVal * 0.9f;
                    pixel.b = stepVal * 0.8f;
                }
            }

            // Add realistic sensor noise (shot + read noise)
            // Color noise has chromatic variation
            float nLum = noiseDist(rng);
            float nChromaR = noiseDist(rng) * 0.6f;
            float nChromaB = noiseDist(rng) * 0.6f;

            pixel.r = std::max(0.0f, pixel.r + nLum + nChromaR);
            pixel.g = std::max(0.0f, pixel.g + nLum);
            pixel.b = std::max(0.0f, pixel.b + nLum + nChromaB);
            pixel.a = 1.0f;

            m_linearBuffer[static_cast<size_t>(y) * static_cast<size_t>(width) + x] = pixel;
        }
    }

    m_isLoaded = true;
    return true;
}

// -------------------------------------------------------------------------
// Fast Embedded Thumbnail & Preview Extraction (<10ms)
// -------------------------------------------------------------------------

static bool parseJpegInfo(const uint8_t* data, size_t size, int32_t& outW, int32_t& outH) {
    if (size < 4 || data[0] != 0xFF || data[1] != 0xD8) return false;
    size_t pos = 2;
    while (pos + 4 <= size) {
        if (data[pos] != 0xFF) {
            pos++;
            continue;
        }
        uint8_t marker = data[pos + 1];
        pos += 2;
        if (marker == 0xD9 || marker == 0xDA) break; // EOI or SOS
        if (marker == 0x00 || (marker >= 0xD0 && marker <= 0xD7)) continue;
        if (pos + 2 > size) break;
        uint16_t len = (static_cast<uint16_t>(data[pos]) << 8) | data[pos + 1];
        if (len < 2 || pos + len > size) break;
        if (marker >= 0xC0 && marker <= 0xC3) { // SOF0, SOF1, SOF2
            if (pos + 7 <= size) {
                outH = (static_cast<int32_t>(data[pos + 3]) << 8) | data[pos + 4];
                outW = (static_cast<int32_t>(data[pos + 5]) << 8) | data[pos + 6];
                return (outW > 0 && outH > 0);
            }
        }
        pos += len;
    }
    return false;
}

bool RawDecoder::extractEmbeddedThumbnailFromBuffer(const uint8_t* data,
                                                    size_t size,
                                                    std::vector<uint8_t>& outJpegBytes,
                                                    int32_t& outWidth,
                                                    int32_t& outHeight) {
    if (!data || size < 64) return false;

    // 1. Direct JPEG: if buffer starts with SOI
    if (data[0] == 0xFF && data[1] == 0xD8) {
        if (parseJpegInfo(data, size, outWidth, outHeight)) {
            outJpegBytes.assign(data, data + size);
            return true;
        }
    }

    // 2. Scan buffer for embedded JPEG SOI (0xFF 0xD8 0xFF)
    size_t bestSoi = 0;
    size_t bestEoi = 0;
    size_t bestLen = 0;
    int32_t bestW = 0, bestH = 0;

    for (size_t i = 0; i + 3 < size; ++i) {
        if (data[i] == 0xFF && data[i + 1] == 0xD8 && data[i + 2] == 0xFF) {
            int32_t curW = 0, curH = 0;
            if (parseJpegInfo(data + i, size - i, curW, curH)) {
                size_t eoi = 0;
                for (size_t j = i + 2; j + 1 < size; ++j) {
                    if (data[j] == 0xFF && data[j + 1] == 0xD9) {
                        eoi = j + 2;
                        break;
                    }
                }
                if (eoi > i) {
                    size_t len = eoi - i;
                    if (len > bestLen) {
                        bestSoi = i;
                        bestEoi = eoi;
                        bestLen = len;
                        bestW = curW;
                        bestH = curH;
                    }
                }
            }
        }
    }

    if (bestLen > 0) {
        outJpegBytes.assign(data + bestSoi, data + bestEoi);
        outWidth = bestW;
        outHeight = bestH;
        return true;
    }

    return false;
}

bool RawDecoder::extractEmbeddedThumbnail(const std::string& filePath,
                                         std::vector<uint8_t>& outJpegBytes,
                                         int32_t& outWidth,
                                         int32_t& outHeight) {
    std::ifstream file(filePath, std::ios::binary | std::ios::ate);
    if (!file.is_open()) return false;
    std::streamoff size = file.tellg();
    if (size <= 0) return false;

    // Read up to first 8MB or entire file if smaller
    size_t readSize = std::min<size_t>(static_cast<size_t>(size), 8 * 1024 * 1024);
    std::vector<uint8_t> buffer(readSize);
    file.seekg(0);
    file.read(reinterpret_cast<char*>(buffer.data()), readSize);
    file.close();

    return extractEmbeddedThumbnailFromBuffer(buffer.data(), readSize, outJpegBytes, outWidth, outHeight);
}

} // namespace lightrumor
