package com.chargedclient.client.model;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
public class Perfil {
    private String nombre;
    private String fechaCreacion;
    private List<DetalleModulo> detalles = new ArrayList<>();
    public Perfil(String nombre) {
        this.nombre = nombre;
        this.fechaCreacion = LocalDateTime.now().toString();
    }
    public String getNombre() { return nombre; }
    public String getFechaCreacion() { return fechaCreacion; }
    public List<DetalleModulo> getDetalles() { return detalles; }
    public static class DetalleModulo {
        public String modulo;
        public boolean estado;
        public int tecla;
        public Map<String, String> parametros;
    }
}