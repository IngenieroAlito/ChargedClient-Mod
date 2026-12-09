package com.chargedclient.client.model;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;
import java.util.HashMap;
import java.util.Map;
public abstract class Modulo {
    private final String nombre;
    private final Categoria categoria;
    private boolean activado;
    private int tecla = GLFW.GLFW_KEY_UNKNOWN;
    private Map<String, String> parametros = new HashMap<>();
    protected Modulo(String nombre, Categoria categoria) {
        this.nombre = nombre;
        this.categoria = categoria;
    }
    public void alternar() {
        setActivado(!activado);
    }
protected boolean puedeActivarse() { return true; }
 public void setActivado(boolean activado) {
        if (this.activado == activado) return;
        if (activado && !puedeActivarse()) return;
        this.activado = activado;
        if (activado) alActivar(); else alDesactivar();
        guardarCambios();
    }
    public String getNombre() { return nombre; }
    public Categoria getCategoria() { return categoria; }
    public boolean estaActivado() { return activado; }
    public int getTecla() { return tecla; }
    public void setTecla(int tecla) { this.tecla = tecla; guardarCambios(); }
    public Map<String, String> getParametros() { return parametros; }
    public void setParametros(Map<String, String> nuevos) {
        parametros = (nuevos == null) ? new HashMap<>() : new HashMap<>(nuevos);
        guardarCambios();
    }
    protected void alActivar() {}
    protected void alDesactivar() {}
    public void alTick(MinecraftClient cliente) {}
    public String obtenerTextoAyuda() {
        return "Si este texto se muestra es porque esta fallando la funcion obtenerTextoAyuda en algunos de los modulos";
    }
    private void guardarCambios() {
    GestorModulos.getInstancia().guardar();
    }
}