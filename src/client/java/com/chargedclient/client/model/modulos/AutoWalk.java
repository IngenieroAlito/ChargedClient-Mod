package com.chargedclient.client.model.modulos;
import com.chargedclient.client.model.Categoria;
import com.chargedclient.client.model.Modulo;
import net.minecraft.client.MinecraftClient;
public class AutoWalk extends Modulo {
    public AutoWalk() {
        super("AutoWalk", Categoria.MOVIMIENTO);
    }
    @Override
    public String obtenerTextoAyuda() {
        return "Cuando actives o le asignes una tecla a este modulo y lo actives con esa tecla lo que pasara es que tu personaje comenzara a caminar solo, puedes orientar la direccion, saltar, correr, pero caminara solo (Es como si tuvieras la W apretada). Sinergiza bien con Flight";
    }
    @Override
    public void alTick(MinecraftClient cliente) {
        if (cliente.player == null) return;
        if (cliente.currentScreen != null) return;
        cliente.options.forwardKey.setPressed(true);
    }
    @Override
    protected void alDesactivar() {
        MinecraftClient cliente = MinecraftClient.getInstance();
        cliente.options.forwardKey.setPressed(false);
    }
}