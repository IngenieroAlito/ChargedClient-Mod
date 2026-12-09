package com.chargedclient.client;
import com.chargedclient.client.controller.ControladorEntrada;
import com.chargedclient.client.model.GestorModulos;
import net.fabricmc.api.ClientModInitializer;
public class ChargedClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        GestorModulos.getInstancia().cargar();
        ControladorEntrada.registrar();
    }
}