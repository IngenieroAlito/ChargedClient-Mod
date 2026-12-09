package com.chargedclient.client.view;
import com.chargedclient.client.model.APICliente;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;
public class PantallaIniciarSesion extends Screen {
    private static final String PISTA_USUARIO = "Usuario o correo";
    private static final String PISTA_CLAVE = "Contraseña";
    private final Screen anterior;
    private TextFieldWidget campoUsuario;
    private TextFieldWidget campoClave;
    private ButtonWidget botonOjo;
    private Text estado = Text.empty();
    private boolean ocupado = false;
    private boolean mostrarClave = false;
    public PantallaIniciarSesion(Screen anterior) {
        super(Text.literal("Iniciar sesión"));
        this.anterior = anterior;
    }
    @Override
    protected void init() {
        int x = width / 2 - 100;
        campoUsuario = new TextFieldWidget(textRenderer, x, 50, 200, 20, Text.literal("Usuario"));
        campoUsuario.setMaxLength(100);
        campoUsuario.setSuggestion(PISTA_USUARIO);
        campoUsuario.setChangedListener(t -> campoUsuario.setSuggestion(t.isEmpty() ? PISTA_USUARIO : ""));
        addDrawableChild(campoUsuario);
        campoClave = new TextFieldWidget(textRenderer, x, 80, 176, 20, Text.literal("Contraseña"));
        campoClave.setMaxLength(72);
        campoClave.setSuggestion(PISTA_CLAVE);
        campoClave.setChangedListener(t -> campoClave.setSuggestion(t.isEmpty() ? PISTA_CLAVE : ""));
        campoClave.setRenderTextProvider((texto, indice) ->
                OrderedText.styledForwardsVisitedString(
                        mostrarClave ? texto : "*".repeat(texto.length()), Style.EMPTY));
        addDrawableChild(campoClave);
        botonOjo = ButtonWidget.builder(Text.empty(), boton -> {
            mostrarClave = !mostrarClave;
            actualizarTooltipOjo();
        }).dimensions(x + 180, 80, 20, 20).build();
        actualizarTooltipOjo();
        addDrawableChild(botonOjo);
        addDrawableChild(ButtonWidget.builder(Text.literal("Entrar"), boton -> entrar())
                .dimensions(x, 110, 200, 20).build());
        if (APICliente.getInstancia().haySesion()) {
            estado = Text.literal("Ya iniciaste sesión").formatted(Formatting.GREEN);
            addDrawableChild(ButtonWidget.builder(Text.literal("Cerrar sesión"), boton -> {
                APICliente.getInstancia().cerrarSesion();
                estado = Text.literal("Sesión cerrada").formatted(Formatting.GRAY);
            }).dimensions(x, 134, 200, 20).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Volver"), boton -> close())
                .dimensions(x, height - 30, 200, 20).build());

        setInitialFocus(campoUsuario);
    }
    private void actualizarTooltipOjo() {
        botonOjo.setTooltip(Tooltip.of(Text.literal(
                mostrarClave ? "Ocultar contraseña" : "Mostrar contraseña")));
    }
    private void entrar() {
        if (ocupado) return;
        String usuario = campoUsuario.getText().trim();
        String clave = campoClave.getText();
        if (usuario.isEmpty() || clave.isEmpty()) {
            estado = Text.literal("Completá usuario y contraseña").formatted(Formatting.RED);
            return;
        }
        ocupado = true;
        estado = Text.literal("Conectando...").formatted(Formatting.GRAY);
        campoClave.setText("");
        APICliente.getInstancia().iniciarSesion(usuario, clave).thenAccept(ok ->
                client.execute(() -> {
                    ocupado = false;
                    if (ok) {
                        client.setScreen(anterior);
                    } else {
                        estado = Text.literal(APICliente.getInstancia().getUltimoError()).formatted(Formatting.RED);
                    }
                }));
    }
    @Override
    public boolean keyPressed(int codigoTecla, int codigoEscaneo, int modificadores) {
        if (codigoTecla == GLFW.GLFW_KEY_ENTER || codigoTecla == GLFW.GLFW_KEY_KP_ENTER) {
            entrar();
            return true;
        }
        return super.keyPressed(codigoTecla, codigoEscaneo, modificadores);
    }
    @Override
    public void close() {
        client.setScreen(anterior);
    }
    @Override
    public void render(DrawContext contexto, int mouseX, int mouseY, float delta) {
        renderBackground(contexto);
        contexto.drawCenteredTextWithShadow(textRenderer, title, width / 2, 20, 0xFFFFFF);
        super.render(contexto, mouseX, mouseY, delta);
        dibujarOjo(contexto);
        contexto.drawCenteredTextWithShadow(textRenderer, estado, width / 2, height - 50, 0xFFFFFF);
    }
    private void dibujarOjo(DrawContext c) {
        int cx = botonOjo.getX() + 10;
        int cy = botonOjo.getY() + 10;
        int blanco = 0xFFFFFFFF;
        c.fill(cx - 2, cy - 3, cx + 3, cy - 2, blanco);
        c.fill(cx - 4, cy - 2, cx + 5, cy - 1, blanco);
        c.fill(cx - 5, cy - 1, cx + 6, cy, blanco);
        c.fill(cx - 6, cy, cx + 7, cy + 1, blanco);
        c.fill(cx - 5, cy + 1, cx + 6, cy + 2, blanco);
        c.fill(cx - 4, cy + 2, cx + 5, cy + 3, blanco);
        c.fill(cx - 2, cy + 3, cx + 3, cy + 4, blanco);
        c.fill(cx - 2, cy - 1, cx + 3, cy + 2, 0xFF3A7BD5);
        c.fill(cx - 1, cy, cx + 2, cy + 1, 0xFF000000);    
        if (!mostrarClave) {
            for (int i = 0; i <= 12; i++) {
                c.fill(cx - 6 + i, cy - 5 + (i * 9 / 12), cx - 4 + i, cy - 4 + (i * 9 / 12), 0xFFFF4444);
            }
        }
    }
}