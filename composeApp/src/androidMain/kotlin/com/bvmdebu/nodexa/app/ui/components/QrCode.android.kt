package com.bvmdebu.nodexa.app.ui.components

import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder

actual fun qrMatrix(payload: String): Array<BooleanArray>? = runCatching {
    val hints = mapOf<EncodeHintType, Any>(
        EncodeHintType.CHARACTER_SET to "UTF-8",
        EncodeHintType.MARGIN to 1,
    )
    val matrix = Encoder.encode(payload, ErrorCorrectionLevel.M, hints).matrix
    Array(matrix.height) { y -> BooleanArray(matrix.width) { x -> matrix.get(x, y).toInt() == 1 } }
}.getOrNull()
