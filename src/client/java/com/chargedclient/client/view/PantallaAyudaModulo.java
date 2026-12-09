package com.chargedclient.client.view;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
public class PantallaAyudaModulo extends Screen {
    private final Screen pantallaAnterior;
    private final String textoAyuda;
    public PantallaAyudaModulo(Screen pantallaAnterior, String nombreModulo, String textoAyuda) {
        super(Text.literal("¿Cómo funciona? - " + nombreModulo));
        this.pantallaAnterior = pantallaAnterior;
        this.textoAyuda = textoAyuda;
    }
    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("Volver"), boton -> close())
                .dimensions(width / 2 - 100, height - 28, 200, 20)
                .build());
    }
    @Override
    public void render(DrawContext contexto, int mouseX, int mouseY, float delta) {
        renderBackground(contexto);
        contexto.drawCenteredTextWithShadow(textRenderer, title, width / 2, 20, 0xFFFFFF);
        List<OrderedText> lineas = textRenderer.wrapLines(Text.literal(textoAyuda), width - 80);
        int y = 50;
        for (OrderedText linea : lineas) {
            contexto.drawTextWithShadow(textRenderer, linea, 40, y, 0xFFFFFF);
            y += textRenderer.fontHeight + 2;
        }
        super.render(contexto, mouseX, mouseY, delta);
    }
    @Override
    public void close() {
        client.setScreen(pantallaAnterior);
    }
}