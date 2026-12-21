package org.valkyrienskies.eureka.gui.shiphelm

import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.network.chat.Component
import net.minecraft.util.FormattedCharSequence

class ShipHelmButton(x: Int, y: Int, text: Component, private val font: Font, onPress: OnPress) :
    Button(x, y, 156, 23, text, onPress, DEFAULT_NARRATION) {

    var isPressed = false

    init {
        active = true
    }

    override fun extractContents(guiGraphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTicks: Float) {
        if (!isHovered) isPressed = false

        if (this.isPressed || !this.active) {
            blit(guiGraphics, BUTTON_P_X, BUTTON_P_Y)
        } else if (this.isHovered) {
            blit(guiGraphics, BUTTON_H_X, BUTTON_H_Y)
        }

        val color = 0xFF404040.toInt()
        val formattedCharSequence: FormattedCharSequence = message.visualOrderText
        guiGraphics.text(
            font,
            formattedCharSequence,
            ((x + width / 2) - font.width(formattedCharSequence) / 2),
            (y + (height - 8) / 2),
            color,
            false
        )
    }

    private fun blit(guiGraphics: GuiGraphicsExtractor, u: Int, v: Int) {
        guiGraphics.blit(
            RenderPipelines.GUI_TEXTURED, ShipHelmScreen.TEXTURE, x, y, u.toFloat(), v.toFloat(), width, height, 256, 256
        )
    }

    override fun onClick(event: MouseButtonEvent, doubleClick: Boolean) {
        isPressed = true
        super.onClick(event, doubleClick)
    }

    override fun onRelease(event: MouseButtonEvent) {
        isPressed = false
    }

    companion object {
        private const val BUTTON_H_X = 0
        private const val BUTTON_H_Y = 166
        private const val BUTTON_P_X = 0
        private const val BUTTON_P_Y = 189
    }
}
