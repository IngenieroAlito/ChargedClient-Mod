package com.chargedclient.client.mixin;
import com.chargedclient.client.controller.ControladorEntrada;
import net.minecraft.client.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Keyboard.class)
public class TecladoMixin {
    @Inject(method = "onKey", at = @At("HEAD"))
    private void alTeclear(long ventana, int tecla, int codigoEscaneo, int accion, int modificadores, CallbackInfo callback) {
        ControladorEntrada.alTeclaPresionada(tecla, accion);
    }
}