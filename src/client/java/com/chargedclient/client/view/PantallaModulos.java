package com.chargedclient.client.view;
import com.chargedclient.client.model.Categoria;
import com.chargedclient.client.model.GestorModulos;
import com.chargedclient.client.model.Modulo;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
public class PantallaModulos extends Screen {
    private static final int ARRIBA = 30;    
    private static final int MARGEN_ABAJO = 60; 
    private static final int ANCHO_BARRA = 6;
    private static final int PASO_RUEDA = 20;
    private static final int PASO_FLECHA = 14;
    private record Fila(ButtonWidget boton, int baseY) {}
    private final Map<Integer, String> titulos = new LinkedHashMap<>();
    private final List<Fila> filas = new ArrayList<>();
    private ButtonWidget botonPerfiles;
    private ButtonWidget botonCuenta;
    private double desplazamiento = 0;
    private int desplazamientoMaximo = 0;
    private int contenido = 0;
    private boolean arrastrandoBarra = false;
    private boolean arrastrandoLista = false;
    public PantallaModulos() {
        super(Text.literal("Charged Client"));
    }
    @Override
    protected void init() {
        titulos.clear();
        filas.clear();
        int x = width / 2 - 100;
        int y = ARRIBA;
        for (Categoria categoria : Categoria.values()) {
            List<Modulo> lista = GestorModulos.getInstancia().getPorCategoria(categoria);
            if (lista.isEmpty()) continue;
            titulos.put(y, categoria.name());
            y += 12;
            for (Modulo modulo : lista) {
                ButtonWidget alternar = ButtonWidget.builder(etiquetaModulo(modulo), boton -> {
                    modulo.alternar();
                    boton.setMessage(etiquetaModulo(modulo));
                }).dimensions(x, y, 174, 20).build();
                ButtonWidget config = ButtonWidget.builder(Text.literal("..."),
                                boton -> client.setScreen(new PantallaConfiguracionModulo(modulo)))
                        .dimensions(x + 178, y, 22, 20).build();
                addSelectableChild(alternar);
                addSelectableChild(config);
                filas.add(new Fila(alternar, y));
                filas.add(new Fila(config, y));
                y += 24;
            }
            y += 6;
        }
        contenido = y - ARRIBA;
        botonPerfiles = ButtonWidget.builder(Text.literal("Perfiles"),
        boton -> client.setScreen(new PantallaPerfiles(this)))
        .dimensions(width / 2 - 100, height - 30, 200, 20).build();
        botonCuenta = ButtonWidget.builder(Text.literal("Cuenta"),
        boton -> client.setScreen(new PantallaIniciarSesion(this)))
        .dimensions(width / 2 - 100, height - 54, 200, 20).build();
        addDrawableChild(botonPerfiles);
        addDrawableChild(botonCuenta);
        desplazamientoMaximo = Math.max(0, contenido - altoVisible());
        desplazamiento = MathHelper.clamp(desplazamiento, 0, desplazamientoMaximo);
        actualizarPosiciones();
    }
    private int abajo() {
        return height - MARGEN_ABAJO;
    }
    private int altoVisible() {
        return abajo() - ARRIBA;
    }
    private int xBarra() {
        return width / 2 + 100 + 8;
    }
    private void desplazar(double cantidad) {
        desplazamiento = MathHelper.clamp(desplazamiento + cantidad, 0, desplazamientoMaximo);
        actualizarPosiciones();
    }
    private void actualizarPosiciones() {
        for (Fila f : filas) {
            f.boton().setY((int) Math.round(f.baseY() - desplazamiento));
        }
    }
    private int altoPulgar() {
        return Math.max(20, altoVisible() * altoVisible() / Math.max(1, contenido));
    }
    private void moverBarra(double mouseY) {
        int recorrido = altoVisible() - altoPulgar();
        if (recorrido <= 0) return;
        double proporcion = (mouseY - ARRIBA - altoPulgar() / 2.0) / recorrido;
        desplazamiento = MathHelper.clamp(proporcion * desplazamientoMaximo, 0, desplazamientoMaximo);
        actualizarPosiciones();
    }
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (desplazamientoMaximo <= 0) return false;
        desplazar(-amount * PASO_RUEDA);
        return true;
    }
    @Override
    public boolean keyPressed(int codigoTecla, int codigoEscaneo, int modificadores) {
        if (desplazamientoMaximo > 0) {
            if (codigoTecla == GLFW.GLFW_KEY_DOWN) { desplazar(PASO_FLECHA); return true; }
            if (codigoTecla == GLFW.GLFW_KEY_UP) { desplazar(-PASO_FLECHA); return true; }
            if (codigoTecla == GLFW.GLFW_KEY_PAGE_DOWN) { desplazar(altoVisible()); return true; }
            if (codigoTecla == GLFW.GLFW_KEY_PAGE_UP) { desplazar(-altoVisible()); return true; }
        }
        return super.keyPressed(codigoTecla, codigoEscaneo, modificadores);
    }
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean dentro = mouseY >= ARRIBA && mouseY <= abajo();
        if (button == 0 && desplazamientoMaximo > 0 && dentro
                && mouseX >= xBarra() && mouseX <= xBarra() + ANCHO_BARRA) {
            arrastrandoBarra = true;
            moverBarra(mouseY);
            return true;
        }
                if (!dentro) {
            return botonPerfiles.mouseClicked(mouseX, mouseY, button)
                    || botonCuenta.mouseClicked(mouseX, mouseY, button);
        }
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (button == 0 && desplazamientoMaximo > 0) {
            arrastrandoLista = true;
            return true;
        }
        return false;
    }
    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (arrastrandoBarra) {
            moverBarra(mouseY);
            return true;
        }
        if (arrastrandoLista) {
            desplazar(-deltaY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }
    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        arrastrandoBarra = false;
        arrastrandoLista = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }
    private Text etiquetaModulo(Modulo modulo) {
        return Text.literal(modulo.getNombre())
                .formatted(modulo.estaActivado() ? Formatting.GREEN : Formatting.RED);
    }
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 12, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta); 
        context.enableScissor(0, ARRIBA, width, abajo());
        for (Map.Entry<Integer, String> t : titulos.entrySet()) {
            context.drawTextWithShadow(textRenderer, t.getValue(), width / 2 - 100,
                    (int) Math.round(t.getKey() - desplazamiento), 0xAAAAAA);
        }
        for (Fila f : filas) {
            f.boton().render(context, mouseX, mouseY, delta);
        }
        context.disableScissor();
        if (desplazamientoMaximo > 0) {
            int x = xBarra();
            context.fill(x, ARRIBA, x + ANCHO_BARRA, abajo(), 0x66000000);
            int alto = altoPulgar();
            int y = ARRIBA + (int) ((altoVisible() - alto) * (desplazamiento / desplazamientoMaximo));
            context.fill(x, y, x + ANCHO_BARRA, y + alto, arrastrandoBarra ? 0xFFFFFFFF : 0xFFAAAAAA);
        }
    }
}