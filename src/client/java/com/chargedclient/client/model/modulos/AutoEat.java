package com.chargedclient.client.model.modulos;
import com.chargedclient.client.model.Categoria;
import com.chargedclient.client.model.Modulo;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
public class AutoEat extends Modulo {
    private static final int LIMITE_TICKS = 300;
    private boolean comiendo = false;
    private int ranuraOriginal = -1;
    private int ticksComiendo = 0;
    private int pausa = 0;
    public AutoEat() {
        super("AutoEat", Categoria.UTILIDAD);
    }
    @Override
    public String obtenerTextoAyuda() {
        return "El funcionamiento de AutoEat es simple, consiste en que cuando esta activado detectara si se te baja medio muslito de la barra de hambre, si eso pasa frenara cualquier accion que estepasando, eligira un alimento en la barra principal, lo comera y luego volvera a la ranura principal donde habia quedado";
    }
    public void alTick(MinecraftClient c) {
        ClientPlayerEntity j = c.player;
        if (j == null || c.interactionManager == null || c.currentScreen != null
                || j.getAbilities().creativeMode) {
            if (comiendo) terminar(c);
            return;
        }
        if (!comiendo) {
            if (j.getHungerManager().getFoodLevel() > getUmbral()) return;
            int ranura = mejorComidaEnBarra(j);
            if (ranura < 0) return;
            ranuraOriginal = j.getInventory().selectedSlot;
            ticksComiendo = 0;
            empezar(c, j, ranura);
            return;
        }
        if (++ticksComiendo > LIMITE_TICKS) { terminar(c); return; }
        if (j.isUsingItem()) { pausa = 4; return; } 
        c.options.useKey.setPressed(false);
        if (pausa > 0) { pausa--; return; }
        if (j.getHungerManager().getFoodLevel() <= getUmbral()) {
            int ranura = mejorComidaEnBarra(j);
            if (ranura >= 0) { empezar(c, j, ranura); return; }
        }
        terminar(c);
    }
    @Override
    protected void alDesactivar() {
        terminar(MinecraftClient.getInstance());
    }
    private void empezar(MinecraftClient c, ClientPlayerEntity j, int ranura) {
        j.getInventory().selectedSlot = ranura;
        c.interactionManager.interactItem(j, Hand.MAIN_HAND);
        c.options.useKey.setPressed(true);
        comiendo = true;
        pausa = 4;
    }
    private void terminar(MinecraftClient c) {
        if (comiendo) {
            c.options.useKey.setPressed(false);
            if (c.player != null && ranuraOriginal >= 0) {
                c.player.getInventory().selectedSlot = ranuraOriginal;
            }
        }
        comiendo = false;
        ranuraOriginal = -1;
    }
    private int mejorComidaEnBarra(ClientPlayerEntity j) {
        int mejor = -1;
        int mejorHambre = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack s = j.getInventory().getStack(i);
            if (!esComidaSegura(s)) continue;
            int hambre = s.getItem().getFoodComponent().getHunger();
            if (hambre > mejorHambre) { mejorHambre = hambre; mejor = i; }
        }
        return mejor;
    }
    private boolean esComidaSegura(ItemStack s) {
        if (s.isEmpty() || !s.isFood()) return false;
        Item item = s.getItem();
        if (item == Items.GOLDEN_APPLE || item == Items.ENCHANTED_GOLDEN_APPLE
                || item == Items.CHORUS_FRUIT || item == Items.SUSPICIOUS_STEW) return false;
        FoodComponent comida = item.getFoodComponent();
        if (comida == null) return false;
        for (var par : comida.getStatusEffects()) {
            if (par.getFirst().getEffectType().getCategory() == StatusEffectCategory.HARMFUL) return false;
        }
        return true;
    }
    private int getUmbral() {
        try {
            int v = Integer.parseInt(getParametros().getOrDefault("hambre", "19"));
            return Math.max(1, Math.min(v, 19));
        } catch (NumberFormatException e) {
            return 19;
        }
    }
}