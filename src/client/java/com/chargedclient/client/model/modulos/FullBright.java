package com.chargedclient.client.model.modulos;
import com.chargedclient.client.model.Categoria;
import com.chargedclient.client.model.Modulo;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
public class FullBright extends Modulo {
    private boolean aplicado = false; 
    public FullBright() {
        super("FullBright", Categoria.RENDER);
    }
    @Override
    public String obtenerTextoAyuda() {
        return "Al activarlo te da el efecto de Vision Nocturna en un ciclo infinito, al desactivarse ese efecto desaparece";
    }
    public void alTick(MinecraftClient cliente) {
        ClientPlayerEntity jugador = cliente.player;
        if (jugador == null) return;
        StatusEffectInstance actual = jugador.getStatusEffect(StatusEffects.NIGHT_VISION);
        if (actual == null || (aplicado && actual.getDuration() < 300)) {
            jugador.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.NIGHT_VISION, 1200, 0, false, false, false));
            aplicado = true;
        }
    }
    @Override
    protected void alDesactivar() {
        ClientPlayerEntity jugador = MinecraftClient.getInstance().player;
        if (jugador != null && aplicado) {
            jugador.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
        aplicado = false;
    }
}