package com.chargedclient.client.view;
import com.chargedclient.client.model.Modulo;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;
public class PantallaConfiguracionModulo extends Screen {
    private final Modulo modulo;
    private boolean esperandoTecla = false;
    public PantallaConfiguracionModulo(Modulo modulo) {
        super(Text.literal(modulo.getNombre()));
        this.modulo = modulo;
    }
    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = 40;
        addDrawableChild(ButtonWidget.builder(etiquetaEstado(), boton -> {
            modulo.alternar();
            boton.setMessage(etiquetaEstado());
        }).dimensions(x, y, 200, 20).build());
        y += 24;
        addDrawableChild(ButtonWidget.builder(etiquetaTecla(), boton -> {
            esperandoTecla = true;
            boton.setMessage(Text.literal("Presioná una tecla (Escape = borrar)"));
        }).dimensions(x, y, 200, 20).build());
        y += 24;
        addDrawableChild(ButtonWidget.builder(Text.literal("¿Cómo funciona?"), boton ->
                client.setScreen(new PantallaAyudaModulo(this, modulo.getNombre(), modulo.obtenerTextoAyuda())))
                .dimensions(x, y, 200, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Volver"), boton -> close())
                .dimensions(x, height - 30, 200, 20).build());
    }
    private Text etiquetaEstado() {
        return Text.literal("Estado: " + (modulo.estaActivado() ? "ACTIVADO" : "DESACTIVADO"))
                .formatted(modulo.estaActivado() ? Formatting.GREEN : Formatting.RED);
    }
    private Text etiquetaTecla() {
        if (modulo.getTecla() == GLFW.GLFW_KEY_UNKNOWN) return Text.literal("Tecla: ninguna");
        return Text.literal("Tecla: ")
                .append(InputUtil.fromKeyCode(modulo.getTecla(), -1).getLocalizedText());
    }
    @Override
    public boolean keyPressed(int codigoTecla, int codigoEscaneo, int modificadores) {
        if (esperandoTecla) {
            modulo.setTecla(codigoTecla == GLFW.GLFW_KEY_ESCAPE ? GLFW.GLFW_KEY_UNKNOWN : codigoTecla);
            esperandoTecla = false;
            clearAndInit();
            return true;
        }
        return super.keyPressed(codigoTecla, codigoEscaneo, modificadores);
    }
    @Override
    public void close() {
        client.setScreen(new PantallaModulos());
    }
    @Override
    public void render(DrawContext contexto, int mouseX, int mouseY, float delta) {
        renderBackground(contexto);
        contexto.drawCenteredTextWithShadow(textRenderer, title, width / 2, 15, 0xFFFFFF);
        super.render(contexto, mouseX, mouseY, delta);
    }
}