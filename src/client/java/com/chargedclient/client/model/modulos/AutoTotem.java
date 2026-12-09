package com.chargedclient.client.model.modulos;
import com.chargedclient.client.model.Categoria;
import com.chargedclient.client.model.Modulo;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
public class AutoTotem extends Modulo {
    private static final int RETRASO = 3; 
    private int espera = 0;
    public AutoTotem() {
        super("AutoTotem", Categoria.UTILIDAD);
    }
    @Override
    public String obtenerTextoAyuda() {
        return "Cuando actives este modulo manualmente o con una tecla si popeas un totem y tienes otro en el inventario se pondra automaticamente en tu mano secundaria";
    }
    public void alTick(MinecraftClient c) {
        ClientPlayerEntity j = c.player;
        if (j == null || c.interactionManager == null) return;
        if (c.currentScreen != null) return;
        if (j.currentScreenHandler != j.playerScreenHandler) return;
        if (!j.currentScreenHandler.getCursorStack().isEmpty()) return;
        if (espera > 0) { espera--; return; }
        if (j.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        int indice = buscarTotem(j);
        if (indice < 0) return;
        int ranuraPantalla = indice < 9 ? 36 + indice : indice;
        c.interactionManager.clickSlot(j.playerScreenHandler.syncId, ranuraPantalla, 40,
                SlotActionType.SWAP, j);
        espera = RETRASO;
    }
    private int buscarTotem(ClientPlayerEntity j) {
        for (int i = 0; i < 36; i++) {
            if (j.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) return i;
        }
        return -1;
    }
}