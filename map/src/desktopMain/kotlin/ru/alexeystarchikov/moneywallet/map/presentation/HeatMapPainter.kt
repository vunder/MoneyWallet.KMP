package ru.alexeystarchikov.moneywallet.map.presentation

import org.jxmapviewer.JXMapViewer
import org.jxmapviewer.painter.Painter
import java.awt.Graphics2D
import java.awt.Rectangle
import java.awt.image.BufferedImage


class HeatMapPainter : Painter<JXMapViewer> {
    private var image: BufferedImage? = null
    private var originX: Int = 0
    private var originY: Int = 0

    fun clear() {
        image = null
    }

    fun setData(rgba: ByteArray?, rect: Rectangle) {
        if (rgba == null) {
            image = null
            return
        }

        originX = rect.x
        originY = rect.y

        if (image == null || image?.width != rect.width || image?.height != rect.height) {
            image = BufferedImage(rect.width, rect.height, BufferedImage.TYPE_INT_ARGB)
        }

        var i = 0
        while (i < rgba.size) {
            val row: Int = (i / 4) / rect.width
            val column: Int = (i / 4) % rect.width

            val red: Int = rgba[i].toInt()
            val green: Int = rgba[i + 1].toInt()
            val blue: Int = rgba[i + 2].toInt()
            val alpha: Int = rgba[i + 3].toInt()

            // rgb value is 8 + 8 + 8 + 8 bits, each for r/g/b/a number
            val rgb = (alpha shl 24) or (red shl 16) or (green shl 8) or blue

            image?.setRGB(column, row, rgb)
            i += 4
        }
    }

    override fun paint(
        parentGraphics: Graphics2D,
        mapViewer: JXMapViewer,
        width: Int,
        height: Int
    ) {
        if (image == null)
            return

        val graphics = parentGraphics.create()
        try {
            val x = originX - mapViewer.viewportBounds.x
            val y = originY - mapViewer.viewportBounds.y
            graphics.drawImage(image, x, y, width, height, null)
        } finally {
            graphics.dispose()
        }
    }
}
