package com.chargedclient.client.view;
import com.chargedclient.client.model.APICliente;
import com.chargedclient.client.model.GestorPerfiles;
import com.chargedclient.client.model.GestorPerfiles.EntradaPerfil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import java.util.ArrayList;
import java.util.List;
public class PantallaPerfiles extends Screen {
    private static final int ANCHO = 240;
    private static final int Y_LISTA = 68;
    private static final int PASO = 22;
    private static final int RESERVA_INFERIOR = 76;
    private final Screen anterior;
    private TextFieldWidget campoNombre;
    private Text estado = Text.empty();
    private List<EntradaPerfil> entradas = new ArrayList<>();
    private Boolean ultimaSesion = null;
    private boolean necesitaRefresco = false;
    private boolean ocupado = false;
    private int pagina = 0;
    private int totalPaginas = 1;
    public PantallaPerfiles(Screen anterior) {
        super(Text.literal("Perfiles"));
        this.anterior = anterior;
    }
    @Override
    protected void init() {
        String previo = (campoNombre != null) ? campoNombre.getText() : "";
        int x = width / 2 - ANCHO / 2;
        campoNombre = new TextFieldWidget(textRenderer, x, 40, ANCHO - 74, 20, Text.literal("Nombre"));
        campoNombre.setMaxLength(30);
        campoNombre.setText(previo);
        addDrawableChild(campoNombre);
        addDrawableChild(ButtonWidget.builder(Text.literal("Guardar"), boton -> guardar())
                .dimensions(x + ANCHO - 70, 40, 70, 20).build());
        boolean sesion = APICliente.getInstancia().haySesion();
        if (ultimaSesion == null || ultimaSesion != sesion) {
            ultimaSesion = sesion;
            entradas = GestorPerfiles.getInstancia().listarSoloLocales();
            necesitaRefresco = true;
        }
        int porPagina = Math.max(1, (height - RESERVA_INFERIOR - Y_LISTA) / PASO);
        totalPaginas = Math.max(1, (entradas.size() + porPagina - 1) / porPagina);
        if (pagina >= totalPaginas) pagina = totalPaginas - 1;
        int desde = pagina * porPagina;
        int hasta = Math.min(entradas.size(), desde + porPagina);
        for (int i = desde; i < hasta; i++) {
            EntradaPerfil entrada = entradas.get(i);
            int y = Y_LISTA + (i - desde) * PASO;
            addDrawableChild(ButtonWidget.builder(etiqueta(entrada), boton -> cargar(entrada))
                    .dimensions(x, y, ANCHO - 24, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("X").formatted(Formatting.RED),
                            boton -> pedirConfirmacion(entrada))
                    .dimensions(x + ANCHO - 20, y, 20, 20).build());
        }
        int yNavegacion = height - 52;
        ButtonWidget BotonAnterior = ButtonWidget.builder(Text.literal("<"), boton -> {
            pagina--;
            clearAndInit();
        }).dimensions(x, yNavegacion, 20, 20).build();
        BotonAnterior.active = pagina > 0;
        addDrawableChild(BotonAnterior);
        String textoSesion = sesion ? "Cuenta: conectada" : "Iniciar sesión";
        addDrawableChild(ButtonWidget.builder(Text.literal(textoSesion),
                        boton -> client.setScreen(new PantallaIniciarSesion(this)))
                .dimensions(x + 24, yNavegacion, ANCHO - 48, 20).build());
        ButtonWidget BotonSiguiente = ButtonWidget.builder(Text.literal(">"), boton -> {
            pagina++;
            clearAndInit();
        }).dimensions(x + ANCHO - 20, yNavegacion, 20, 20).build();
        BotonSiguiente.active = pagina < totalPaginas - 1;
        addDrawableChild(BotonSiguiente);
        addDrawableChild(ButtonWidget.builder(Text.literal("Volver"), boton -> close())
                .dimensions(x, height - 28, ANCHO, 20).build());
    }
    @Override
    public void tick() {
        if (necesitaRefresco) {
            necesitaRefresco = false;
            refrescar();
        }
    }
    private Text etiqueta(EntradaPerfil entrada) {
        String marca = entrada.idNube() != null
                ? (entrada.local() ? " (ambos)" : " (nube)")
                : " (local)";
        return Text.literal(entrada.nombre() + marca);
    }
    private void refrescar() {
        GestorPerfiles.getInstancia().listar().thenAccept(listado -> client.execute(() -> {
            entradas = listado.entradas();
            if (!listado.aviso().isEmpty()) {
                estado = Text.literal(listado.aviso()).formatted(Formatting.YELLOW);
            }
            if (client.currentScreen == this) clearAndInit();
        }));
    }
    private void guardar() {
        if (ocupado) return;
        ocupado = true;
        estado = Text.literal("Guardando...").formatted(Formatting.GRAY);
        GestorPerfiles.getInstancia().guardar(campoNombre.getText()).whenComplete((resultado, error) ->
                client.execute(() -> {
                    ocupado = false;
                    if (error != null) {
                        estado = Text.literal("Error: " + GestorPerfiles.describir(error)).formatted(Formatting.RED);
                    } else {
                        estado = Text.literal(resultado.mensaje())
                                .formatted(resultado.completo() ? Formatting.GREEN : Formatting.YELLOW);
                        refrescar();
                    }
                }));
    }
    private void cargar(EntradaPerfil entrada) {
        if (ocupado) return;
        ocupado = true;
        estado = Text.literal("Cargando...").formatted(Formatting.GRAY);
        GestorPerfiles.getInstancia().cargar(entrada).whenComplete((resultado, error) ->
                client.execute(() -> {
                    ocupado = false;
                    if (error != null) {
                        estado = Text.literal("Error: " + GestorPerfiles.describir(error)).formatted(Formatting.RED);
                    } else {
                        estado = Text.literal(resultado.mensaje())
                                .formatted(resultado.completo() ? Formatting.GREEN : Formatting.YELLOW);
                    }
                }));
    }
    private void pedirConfirmacion(EntradaPerfil entrada) {
        if (ocupado) return;
        boolean tambienNube = entrada.idNube() != null && APICliente.getInstancia().haySesion();
        String mensaje = "¿Seguro que querés borrar '" + entrada.nombre() + "'?"
                + (tambienNube ? " También se borra de la nube." : "");
        client.setScreen(new ConfirmScreen(confirmado -> {
            client.setScreen(this);
            if (confirmado) eliminar(entrada);
        }, Text.literal("Borrar perfil"), Text.literal(mensaje)));
    }
    private void eliminar(EntradaPerfil entrada) {
        if (ocupado) return;
        ocupado = true;
        estado = Text.literal("Eliminando...").formatted(Formatting.GRAY);
        GestorPerfiles.getInstancia().eliminar(entrada).whenComplete((resultado, error) ->
                client.execute(() -> {
                    ocupado = false;
                    if (error != null) {
                        estado = Text.literal("Error: " + GestorPerfiles.describir(error)).formatted(Formatting.RED);
                    } else {
                        estado = Text.literal(resultado.mensaje())
                                .formatted(resultado.completo() ? Formatting.GREEN : Formatting.YELLOW);
                    }
                    refrescar();
                }));
    }
    @Override
    public void close() {
        client.setScreen(anterior);
    }
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 15, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);
        if (totalPaginas > 1) {
            context.drawCenteredTextWithShadow(textRenderer,
                    Text.literal("Página " + (pagina + 1) + "/" + totalPaginas), width / 2, 58, 0xAAAAAA);
        }
        context.drawCenteredTextWithShadow(textRenderer, estado, width / 2, height - 66, 0xFFFFFF);
    }
}