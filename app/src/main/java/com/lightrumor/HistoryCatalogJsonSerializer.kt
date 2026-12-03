package com.lightrumor

import org.json.JSONArray
import org.json.JSONObject

/**
 * Serializer and deserializer for DevelopmentParams and MaskLayerState into JSON.
 * Extracted from EditHistoryCatalog to separate persistence JSON concerns from catalog lifecycle.
 */
object HistoryCatalogJsonSerializer {

    private fun safeDouble(v: Float, fallback: Double = 0.0): Double =
        if (v.isFinite()) v.toDouble() else fallback

    fun paramsToJson(params: DevelopmentParams): String {
        val obj = JSONObject()
        obj.put("exposureEV", safeDouble(params.exposureEV))
        obj.put("kelvin", safeDouble(params.kelvin))
        obj.put("tint", safeDouble(params.tint))
        obj.put("shadowTintR", safeDouble(params.shadowTintR))
        obj.put("shadowTintG", safeDouble(params.shadowTintG))
        obj.put("shadowTintB", safeDouble(params.shadowTintB))
        obj.put("contrast", safeDouble(params.contrast))
        obj.put("highlights", safeDouble(params.highlights))
        obj.put("shadows", safeDouble(params.shadows))
        obj.put("whites", safeDouble(params.whites))
        obj.put("blacks", safeDouble(params.blacks))
        obj.put("vibrance", safeDouble(params.vibrance))
        obj.put("saturation", safeDouble(params.saturation))
        obj.put("dehaze", safeDouble(params.dehaze))
        obj.put("clarity", safeDouble(params.clarity))
        obj.put("texture", safeDouble(params.texture))
        obj.put("colorProfile", params.colorProfile)
        obj.put("isMonochrome", params.isMonochrome)

        // HSL Bands
        val hslArray = JSONArray()
        for (band in params.hslBands) {
            val bObj = JSONObject()
            bObj.put("h", safeDouble(band.hueShift))
            bObj.put("s", safeDouble(band.saturation))
            bObj.put("l", safeDouble(band.luminance))
            hslArray.put(bObj)
        }
        obj.put("hslBands", hslArray)

        // Monochrome Weights
        val mwArray = JSONArray()
        for (w in params.monochromeWeights) {
            mwArray.put(safeDouble(w))
        }
        obj.put("monochromeWeights", mwArray)

        // Noise Reduction & Sharpening
        obj.put("luminanceNR", safeDouble(params.luminanceNR))
        obj.put("luminanceNRDetail", safeDouble(params.luminanceNRDetail))
        obj.put("luminanceNRContrast", safeDouble(params.luminanceNRContrast))
        obj.put("chromaNR", safeDouble(params.chromaNR))
        obj.put("chromaNRDetail", safeDouble(params.chromaNRDetail))
        obj.put("chromaNRSmoothness", safeDouble(params.chromaNRSmoothness))
        obj.put("sharpeningAmount", safeDouble(params.sharpeningAmount))
        obj.put("sharpeningRadius", safeDouble(params.sharpeningRadius))
        obj.put("sharpeningDetail", safeDouble(params.sharpeningDetail))
        obj.put("sharpeningMasking", safeDouble(params.sharpeningMasking))
        obj.put("sharpeningPreviewMask", params.sharpeningPreviewMask)

        // Tone Curve LUT (if defined)
        val tcArray = JSONArray()
        for (v in params.toneCurveLUT) {
            tcArray.put(safeDouble(v))
        }
        obj.put("toneCurveLUT", tcArray)

        // Primary Calibration
        val prObj = JSONObject().apply {
            put("h", safeDouble(params.primaryRed.hueShift))
            put("s", safeDouble(params.primaryRed.saturationShift))
        }
        obj.put("primaryRed", prObj)
        val pgObj = JSONObject().apply {
            put("h", safeDouble(params.primaryGreen.hueShift))
            put("s", safeDouble(params.primaryGreen.saturationShift))
        }
        obj.put("primaryGreen", pgObj)
        val pbObj = JSONObject().apply {
            put("h", safeDouble(params.primaryBlue.hueShift))
            put("s", safeDouble(params.primaryBlue.saturationShift))
        }
        obj.put("primaryBlue", pbObj)

        // Split Toning
        val stObj = JSONObject().apply {
            put("hh", safeDouble(params.splitToning.highlightsHue))
            put("hs", safeDouble(params.splitToning.highlightsSat))
            put("sh", safeDouble(params.splitToning.shadowsHue))
            put("ss", safeDouble(params.splitToning.shadowsSat))
            put("bal", safeDouble(params.splitToning.balance))
        }
        obj.put("splitToning", stObj)

        // Lens Correction
        val lcObj = JSONObject().apply {
            put("enable", params.lensCorrection.enableProfileCorrection)
            put("dist", safeDouble(params.lensCorrection.distortionCorrection))
            put("vig", safeDouble(params.lensCorrection.vignettingCorrection))
            put("ca", safeDouble(params.lensCorrection.chromaticAberration))
            put("dfp", safeDouble(params.lensCorrection.defringePurple))
            put("dfg", safeDouble(params.lensCorrection.defringeGreen))
        }
        obj.put("lensCorrection", lcObj)

        // Geometry
        val gObj = JSONObject().apply {
            put("x", safeDouble(params.geometry.cropX))
            put("y", safeDouble(params.geometry.cropY))
            put("w", safeDouble(params.geometry.cropW))
            put("h", safeDouble(params.geometry.cropH))
            put("ratio", params.geometry.aspectRatio.name)
            put("rot", safeDouble(params.geometry.rotationDegrees))
            put("steps", params.geometry.rotationSteps)
            put("flipH", params.geometry.flipHorizontal)
            put("flipV", params.geometry.flipVertical)
            put("perspV", safeDouble(params.geometry.perspectiveVertical))
            put("perspH", safeDouble(params.geometry.perspectiveHorizontal))
            put("dist", safeDouble(params.geometry.distortion))
            put("guide", params.geometry.guide.name)
        }
        obj.put("geometry", gObj)

        obj.put("outputColorSpace", params.outputColorSpace.name)
        obj.put("enableDithering", params.enableDithering)
        return obj.toString()
    }

    fun jsonToParams(json: String): DevelopmentParams {
        val params = DevelopmentParams()
        try {
            val obj = JSONObject(json)
            if (obj.has("exposureEV")) params.exposureEV = obj.getDouble("exposureEV").toFloat()
            if (obj.has("kelvin")) params.kelvin = obj.getDouble("kelvin").toFloat()
            if (obj.has("tint")) params.tint = obj.getDouble("tint").toFloat()
            if (obj.has("shadowTintR")) params.shadowTintR = obj.getDouble("shadowTintR").toFloat()
            if (obj.has("shadowTintG")) params.shadowTintG = obj.getDouble("shadowTintG").toFloat()
            if (obj.has("shadowTintB")) params.shadowTintB = obj.getDouble("shadowTintB").toFloat()
            if (obj.has("contrast")) params.contrast = obj.getDouble("contrast").toFloat()
            if (obj.has("highlights")) params.highlights = obj.getDouble("highlights").toFloat()
            if (obj.has("shadows")) params.shadows = obj.getDouble("shadows").toFloat()
            if (obj.has("whites")) params.whites = obj.getDouble("whites").toFloat()
            if (obj.has("blacks")) params.blacks = obj.getDouble("blacks").toFloat()
            if (obj.has("vibrance")) params.vibrance = obj.getDouble("vibrance").toFloat()
            if (obj.has("saturation")) params.saturation = obj.getDouble("saturation").toFloat()
            if (obj.has("dehaze")) params.dehaze = obj.getDouble("dehaze").toFloat()
            if (obj.has("clarity")) params.clarity = obj.getDouble("clarity").toFloat()
            if (obj.has("texture")) params.texture = obj.getDouble("texture").toFloat()
            if (obj.has("colorProfile")) params.colorProfile = obj.getString("colorProfile")
            if (obj.has("isMonochrome")) params.isMonochrome = obj.getBoolean("isMonochrome")

            if (obj.has("hslBands")) {
                val arr = obj.getJSONArray("hslBands")
                for (i in 0 until minOf(arr.length(), params.hslBands.size)) {
                    val bObj = arr.getJSONObject(i)
                    params.hslBands[i] = HSLBandAdjust(
                        hueShift = bObj.optDouble("h", 0.0).toFloat(),
                        saturation = bObj.optDouble("s", 0.0).toFloat(),
                        luminance = bObj.optDouble("l", 0.0).toFloat()
                    )
                }
            }

            if (obj.has("monochromeWeights")) {
                val arr = obj.getJSONArray("monochromeWeights")
                val weights = FloatArray(arr.length()) { idx -> arr.optDouble(idx, 0.0).toFloat() }
                if (weights.size == 8) {
                    params.monochromeWeights = weights
                }
            }

            if (obj.has("luminanceNR")) params.luminanceNR = obj.getDouble("luminanceNR").toFloat()
            if (obj.has("luminanceNRDetail")) params.luminanceNRDetail = obj.getDouble("luminanceNRDetail").toFloat()
            if (obj.has("luminanceNRContrast")) params.luminanceNRContrast = obj.getDouble("luminanceNRContrast").toFloat()
            if (obj.has("chromaNR")) params.chromaNR = obj.getDouble("chromaNR").toFloat()
            if (obj.has("chromaNRDetail")) params.chromaNRDetail = obj.getDouble("chromaNRDetail").toFloat()
            if (obj.has("chromaNRSmoothness")) params.chromaNRSmoothness = obj.getDouble("chromaNRSmoothness").toFloat()
            if (obj.has("sharpeningAmount")) params.sharpeningAmount = obj.getDouble("sharpeningAmount").toFloat()
            if (obj.has("sharpeningRadius")) params.sharpeningRadius = obj.getDouble("sharpeningRadius").toFloat()
            if (obj.has("sharpeningDetail")) params.sharpeningDetail = obj.getDouble("sharpeningDetail").toFloat()
            if (obj.has("sharpeningMasking")) params.sharpeningMasking = obj.getDouble("sharpeningMasking").toFloat()
            if (obj.has("sharpeningPreviewMask")) params.sharpeningPreviewMask = obj.getBoolean("sharpeningPreviewMask")

            if (obj.has("toneCurveLUT")) {
                val arr = obj.getJSONArray("toneCurveLUT")
                params.toneCurveLUT = FloatArray(arr.length()) { idx -> arr.optDouble(idx, 0.0).toFloat() }
            }

            if (obj.has("primaryRed")) {
                val p = obj.getJSONObject("primaryRed")
                params.primaryRed = PrimaryCalibration(p.optDouble("h", 0.0).toFloat(), p.optDouble("s", 0.0).toFloat())
            }
            if (obj.has("primaryGreen")) {
                val p = obj.getJSONObject("primaryGreen")
                params.primaryGreen = PrimaryCalibration(p.optDouble("h", 0.0).toFloat(), p.optDouble("s", 0.0).toFloat())
            }
            if (obj.has("primaryBlue")) {
                val p = obj.getJSONObject("primaryBlue")
                params.primaryBlue = PrimaryCalibration(p.optDouble("h", 0.0).toFloat(), p.optDouble("s", 0.0).toFloat())
            }

            if (obj.has("splitToning")) {
                val st = obj.getJSONObject("splitToning")
                params.splitToning = SplitToningParams(
                    highlightsHue = st.optDouble("hh", 0.0).toFloat(),
                    highlightsSat = st.optDouble("hs", 0.0).toFloat(),
                    shadowsHue = st.optDouble("sh", 0.0).toFloat(),
                    shadowsSat = st.optDouble("ss", 0.0).toFloat(),
                    balance = st.optDouble("bal", 0.0).toFloat()
                )
            }

            if (obj.has("lensCorrection")) {
                val lc = obj.getJSONObject("lensCorrection")
                params.lensCorrection = LensCorrectionParams(
                    enableProfileCorrection = lc.optBoolean("enable", false),
                    distortionCorrection = lc.optDouble("dist", 100.0).toFloat(),
                    vignettingCorrection = lc.optDouble("vig", 100.0).toFloat(),
                    chromaticAberration = lc.optDouble("ca", 100.0).toFloat(),
                    defringePurple = lc.optDouble("dfp", 0.0).toFloat(),
                    defringeGreen = lc.optDouble("dfg", 0.0).toFloat()
                )
            }

            if (obj.has("geometry")) {
                val g = obj.getJSONObject("geometry")
                val aspect = try {
                    AspectRatioMode.valueOf(g.optString("ratio", AspectRatioMode.ORIGINAL.name))
                } catch (_: Exception) {
                    AspectRatioMode.ORIGINAL
                }
                val guide = try {
                    CompositionGuide.valueOf(g.optString("guide", CompositionGuide.NONE.name))
                } catch (_: Exception) {
                    CompositionGuide.NONE
                }
                params.geometry = CropTransformParams(
                    cropX = g.optDouble("x", 0.0).toFloat(),
                    cropY = g.optDouble("y", 0.0).toFloat(),
                    cropW = g.optDouble("w", 1.0).toFloat(),
                    cropH = g.optDouble("h", 1.0).toFloat(),
                    aspectRatio = aspect,
                    rotationDegrees = g.optDouble("rot", 0.0).toFloat(),
                    rotationSteps = g.optInt("steps", 0),
                    flipHorizontal = g.optBoolean("flipH", false),
                    flipVertical = g.optBoolean("flipV", false),
                    perspectiveVertical = g.optDouble("perspV", 0.0).toFloat(),
                    perspectiveHorizontal = g.optDouble("perspH", 0.0).toFloat(),
                    distortion = g.optDouble("dist", 0.0).toFloat(),
                    guide = guide
                )
            }

            if (obj.has("outputColorSpace")) {
                params.outputColorSpace = try {
                    ColorSpace.valueOf(obj.getString("outputColorSpace"))
                } catch (_: Exception) {
                    ColorSpace.sRGB
                }
            }
            if (obj.has("enableDithering")) params.enableDithering = obj.getBoolean("enableDithering")

        } catch (e: Exception) {
            e.printStackTrace()
        }
        return params
    }

    fun masksToJson(masks: List<MaskLayerState>): String {
        if (masks.isEmpty()) return ""
        val array = JSONArray()
        for (m in masks) {
            val obj = JSONObject()
            obj.put("id", m.id)
            obj.put("name", m.name)
            obj.put("enabled", m.enabled)
            obj.put("inverted", m.inverted)
            obj.put("opacity", safeDouble(m.opacity))
            obj.put("type", m.type.name)
            obj.put("booleanOp", m.booleanOp.name)

            obj.put("linearStartX", safeDouble(m.linearStartX))
            obj.put("linearStartY", safeDouble(m.linearStartY))
            obj.put("linearEndX", safeDouble(m.linearEndX))
            obj.put("linearEndY", safeDouble(m.linearEndY))
            obj.put("linearFeather", safeDouble(m.linearFeather))

            obj.put("radialCenterX", safeDouble(m.radialCenterX))
            obj.put("radialCenterY", safeDouble(m.radialCenterY))
            obj.put("radialRadiusX", safeDouble(m.radialRadiusX))
            obj.put("radialRadiusY", safeDouble(m.radialRadiusY))
            obj.put("radialAngle", safeDouble(m.radialAngle))
            obj.put("radialFeather", safeDouble(m.radialFeather))

            val polyArr = JSONArray()
            for (pt in m.polygonVertices) {
                val pObj = JSONObject()
                pObj.put("x", safeDouble(pt.x))
                pObj.put("y", safeDouble(pt.y))
                polyArr.put(pObj)
            }
            obj.put("polygonVertices", polyArr)

            val brushArr = JSONArray()
            for (b in m.brushStrokes) {
                val bObj = JSONObject()
                bObj.put("x", safeDouble(b.x))
                bObj.put("y", safeDouble(b.y))
                bObj.put("p", safeDouble(b.pressure))
                bObj.put("r", safeDouble(b.radius))
                bObj.put("f", safeDouble(b.flow))
                bObj.put("er", b.isEraser)
                brushArr.put(bObj)
            }
            obj.put("brushStrokes", brushArr)
            obj.put("brushRadius", safeDouble(m.brushRadius))
            obj.put("brushFeather", safeDouble(m.brushFeather))

            obj.put("lumaMin", safeDouble(m.lumaMin))
            obj.put("lumaMax", safeDouble(m.lumaMax))
            obj.put("lumaFeather", safeDouble(m.lumaFeather))

            obj.put("colorTargetHue", safeDouble(m.colorTargetHue))
            obj.put("colorTargetSat", safeDouble(m.colorTargetSat))
            obj.put("colorTargetLum", safeDouble(m.colorTargetLum))
            obj.put("colorTolHue", safeDouble(m.colorTolHue))
            obj.put("colorTolSat", safeDouble(m.colorTolSat))
            obj.put("colorTolLum", safeDouble(m.colorTolLum))

            obj.put("depthMin", safeDouble(m.depthMin))
            obj.put("depthMax", safeDouble(m.depthMax))
            obj.put("edgeThreshold", safeDouble(m.edgeThreshold))

            val adjObj = JSONObject()
            adjObj.put("exposureEV", safeDouble(m.adjustments.exposureEV))
            adjObj.put("contrast", safeDouble(m.adjustments.contrast))
            adjObj.put("highlights", safeDouble(m.adjustments.highlights))
            adjObj.put("shadows", safeDouble(m.adjustments.shadows))
            adjObj.put("whites", safeDouble(m.adjustments.whites))
            adjObj.put("blacks", safeDouble(m.adjustments.blacks))
            adjObj.put("kelvinOffset", safeDouble(m.adjustments.kelvinOffset))
            adjObj.put("tintOffset", safeDouble(m.adjustments.tintOffset))
            adjObj.put("saturation", safeDouble(m.adjustments.saturation))
            adjObj.put("clarity", safeDouble(m.adjustments.clarity))
            adjObj.put("dehaze", safeDouble(m.adjustments.dehaze))
            obj.put("adjustments", adjObj)

            array.put(obj)
        }
        return array.toString()
    }

    fun jsonToMasks(json: String): List<MaskLayerState> {
        if (json.isEmpty()) return emptyList()
        val list = mutableListOf<MaskLayerState>()
        try {
            val array = JSONArray(json)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val polyList = mutableListOf<MaskPoint>()
                if (obj.has("polygonVertices")) {
                    val pArr = obj.getJSONArray("polygonVertices")
                    for (j in 0 until pArr.length()) {
                        val p = pArr.getJSONObject(j)
                        polyList.add(MaskPoint(p.optDouble("x", 0.0).toFloat(), p.optDouble("y", 0.0).toFloat()))
                    }
                }
                val brushList = mutableListOf<BrushStrokePoint>()
                if (obj.has("brushStrokes")) {
                    val bArr = obj.getJSONArray("brushStrokes")
                    for (j in 0 until bArr.length()) {
                        val b = bArr.getJSONObject(j)
                        brushList.add(
                            BrushStrokePoint(
                                x = b.optDouble("x", 0.0).toFloat(),
                                y = b.optDouble("y", 0.0).toFloat(),
                                pressure = b.optDouble("p", 1.0).toFloat(),
                                radius = b.optDouble("r", 25.0).toFloat(),
                                flow = b.optDouble("f", 1.0).toFloat(),
                                isEraser = b.optBoolean("er", false)
                            )
                        )
                    }
                }
                val adj = LocalAdjustmentState()
                if (obj.has("adjustments")) {
                    val a = obj.getJSONObject("adjustments")
                    adj.exposureEV = a.optDouble("exposureEV", 0.0).toFloat()
                    adj.contrast = a.optDouble("contrast", 0.0).toFloat()
                    adj.highlights = a.optDouble("highlights", 0.0).toFloat()
                    adj.shadows = a.optDouble("shadows", 0.0).toFloat()
                    adj.whites = a.optDouble("whites", 0.0).toFloat()
                    adj.blacks = a.optDouble("blacks", 0.0).toFloat()
                    adj.kelvinOffset = a.optDouble("kelvinOffset", 0.0).toFloat()
                    adj.tintOffset = a.optDouble("tintOffset", 0.0).toFloat()
                    adj.saturation = a.optDouble("saturation", 0.0).toFloat()
                    adj.clarity = a.optDouble("clarity", 0.0).toFloat()
                    adj.dehaze = a.optDouble("dehaze", 0.0).toFloat()
                }
                val mask = MaskLayerState(
                    id = obj.optString("id", java.util.UUID.randomUUID().toString()),
                    name = obj.optString("name", "Mask Layer"),
                    enabled = obj.optBoolean("enabled", true),
                    inverted = obj.optBoolean("inverted", false),
                    opacity = obj.optDouble("opacity", 1.0).toFloat(),
                    type = try { MaskType.valueOf(obj.optString("type", MaskType.RADIAL_GRADIENT.name)) } catch (_: Exception) { MaskType.RADIAL_GRADIENT },
                    booleanOp = try { BooleanOp.valueOf(obj.optString("booleanOp", BooleanOp.UNION.name)) } catch (_: Exception) { BooleanOp.UNION },
                    linearStartX = obj.optDouble("linearStartX", 0.2).toFloat(),
                    linearStartY = obj.optDouble("linearStartY", 0.2).toFloat(),
                    linearEndX = obj.optDouble("linearEndX", 0.8).toFloat(),
                    linearEndY = obj.optDouble("linearEndY", 0.8).toFloat(),
                    linearFeather = obj.optDouble("linearFeather", 0.2).toFloat(),
                    radialCenterX = obj.optDouble("radialCenterX", 0.5).toFloat(),
                    radialCenterY = obj.optDouble("radialCenterY", 0.5).toFloat(),
                    radialRadiusX = obj.optDouble("radialRadiusX", 0.3).toFloat(),
                    radialRadiusY = obj.optDouble("radialRadiusY", 0.3).toFloat(),
                    radialAngle = obj.optDouble("radialAngle", 0.0).toFloat(),
                    radialFeather = obj.optDouble("radialFeather", 0.5).toFloat(),
                    polygonVertices = polyList,
                    brushStrokes = brushList,
                    brushRadius = obj.optDouble("brushRadius", 30.0).toFloat(),
                    brushFeather = obj.optDouble("brushFeather", 0.5).toFloat(),
                    lumaMin = obj.optDouble("lumaMin", 0.0).toFloat(),
                    lumaMax = obj.optDouble("lumaMax", 1.0).toFloat(),
                    lumaFeather = obj.optDouble("lumaFeather", 0.1).toFloat(),
                    colorTargetHue = obj.optDouble("colorTargetHue", 0.0).toFloat(),
                    colorTargetSat = obj.optDouble("colorTargetSat", 0.0).toFloat(),
                    colorTargetLum = obj.optDouble("colorTargetLum", 0.5).toFloat(),
                    colorTolHue = obj.optDouble("colorTolHue", 30.0).toFloat(),
                    colorTolSat = obj.optDouble("colorTolSat", 0.3).toFloat(),
                    colorTolLum = obj.optDouble("colorTolLum", 0.3).toFloat(),
                    depthMin = obj.optDouble("depthMin", 0.0).toFloat(),
                    depthMax = obj.optDouble("depthMax", 1.0).toFloat(),
                    edgeThreshold = obj.optDouble("edgeThreshold", 0.15).toFloat(),
                    adjustments = adj
                )
                list.add(mask)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }
}
