package com.chargedclient.client.model.modulos;
import com.chargedclient.client.model.Categoria;
import com.chargedclient.client.model.Modulo;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.Vec3d;
public class Flight extends Modulo {
    private double velocidad = 0.5; 
    public Flight() {
        super("Flight", Categoria.MOVIMIENTO);
    }
    @Override
    public String obtenerTextoAyuda() {
        return "Este modulo al activarse permite volar en 8 direcciones, volar prologandamente debido a los anticheats de los servidores provocara que te kickee de la modalidad. Sinergiza bien con AutoWalk";
    }
    public void alTick(MinecraftClient cliente) {
        ClientPlayerEntity jugador = cliente.player;
        if (jugador == null || cliente.getNetworkHandler() == null) return;
        jugador.setVelocity(Vec3d.ZERO);
        jugador.velocityModified = true;
        double x = 0;
        double y = 0;
        double z = 0;
        Vec3d adelante = Vec3d.fromPolar(0, jugador.getYaw());
        Vec3d lado = Vec3d.fromPolar(0, jugador.getYaw() + 90);
        if (cliente.options.forwardKey.isPressed()) {
            x += adelante.x * velocidad;
            z += adelante.z * velocidad;
        }
        if (cliente.options.backKey.isPressed()) {
            x -= adelante.x * velocidad;
            z -= adelante.z * velocidad;
        }
        if (cliente.options.leftKey.isPressed()) {
            x += lado.x * velocidad;
            z += lado.z * velocidad;
        }
        if (cliente.options.rightKey.isPressed()) {
            x -= lado.x * velocidad;
            z -= lado.z * velocidad;
        }
        if (cliente.options.jumpKey.isPressed()) {
            y += velocidad;
        }
        if (cliente.options.sneakKey.isPressed()) {
            y -= velocidad;
        }
        double nuevoX = jugador.getX() + x;
        double nuevoY = jugador.getY() + y;
        double nuevoZ = jugador.getZ() + z;
        cliente.getNetworkHandler().sendPacket(
                new PlayerMoveC2SPacket.Full(
                        nuevoX, nuevoY, nuevoZ,
                        jugador.getYaw(),
                        jugador.getPitch(),
                        false 
                )
        );
        jugador.setPosition(nuevoX, nuevoY, nuevoZ);
    }
    @Override
    protected void alDesactivar() {
        ClientPlayerEntity jugador = MinecraftClient.getInstance().player;
        if (jugador == null) return;
        jugador.setVelocity(Vec3d.ZERO);
    }
}