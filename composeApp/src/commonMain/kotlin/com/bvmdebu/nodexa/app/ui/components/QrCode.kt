package com.bvmdebu.nodexa.app.ui.components

/** Encodes [payload] into a QR module matrix (true = dark) or null when no encoder is available. */
expect fun qrMatrix(payload: String): Array<BooleanArray>?
