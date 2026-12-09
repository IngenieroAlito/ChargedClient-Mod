package com.chargedclient.client.controller;
import com.chargedclient.client.model.GestorModulos;
import com.chargedclient.client.model.Modulo;
import com.chargedclient.client.view.PantallaModulos;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
public class ControladorEntrada {
    private static KeyBinding teclaAbrirGui;
    public static void registrar() {
        teclaAbrirGui = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.chargedclient.abrir_gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.chargedclient"
        ));
        ClientTickEvents.END_CLIENT_TICK.register(cliente -> {
            while (teclaAbrirGui.wasPressed()) {
                cliente.setScreen(new PantallaModulos());
            }
            GestorModulos.getInstancia().alTick(cliente);
        });
    }
    public static void alTeclaPresionada(int tecla, int accion) {
        if (accion != GLFW.GLFW_PRESS) return;
        MinecraftClient cliente = MinecraftClient.getInstance();
        if (cliente.player == null || cliente.currentScreen != null) return;
        for (Modulo m : GestorModulos.getInstancia().getModulos()) {
            if (m.getTecla() != GLFW.GLFW_KEY_UNKNOWN && m.getTecla() == tecla) {
                m.alternar();
            }
        }
    }
}