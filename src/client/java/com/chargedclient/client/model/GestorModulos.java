package com.chargedclient.client.model;
import com.chargedclient.client.model.modulos.AutoEat;
import com.chargedclient.client.model.modulos.AutoTotem;
import com.chargedclient.client.model.modulos.AutoWalk;
import com.chargedclient.client.model.modulos.Flight;
import com.chargedclient.client.model.modulos.FullBright;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
public class GestorModulos {
    public static class DatosModulo {
        public boolean activado = false;
        public int tecla = GLFW.GLFW_KEY_UNKNOWN;
        public Map<String, String> parametros = new HashMap<>();
    }
    private static final GestorModulos INSTANCIA = new GestorModulos();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type TIPO = new TypeToken<Map<String, DatosModulo>>() {}.getType();
    private final List<Modulo> modulos = new ArrayList<>();
    private final Map<String, Boolean> pendientes = new HashMap<>();
    private boolean cargando = false;
    private GestorModulos() {
        registrar(new AutoWalk());
        registrar(new Flight());
        registrar(new FullBright());
        registrar(new AutoEat());
        registrar(new AutoTotem());
    }
    public static GestorModulos getInstancia() { return INSTANCIA; }
    public void registrar(Modulo modulo) { modulos.add(modulo); }
    public List<Modulo> getModulos() { return modulos; }
    public List<Modulo> getPorCategoria(Categoria categoria) {
        List<Modulo> resultado = new ArrayList<>();
        for (Modulo m : modulos) {
            if (m.getCategoria() == categoria) resultado.add(m);
        }
        return resultado;
    }
    public Modulo getPorNombre(String nombre) {
        for (Modulo m : modulos) {
            if (m.getNombre().equalsIgnoreCase(nombre)) return m;
        }
        return null;
    }
    public void alTick(MinecraftClient cliente) {
        if (!pendientes.isEmpty() && cliente.player != null) aplicarPendientes();
        for (Modulo m : modulos) {
            if (m.estaActivado()) m.alTick(cliente);
        }
    }
    private Path archivo() {
        return FabricLoader.getInstance().getConfigDir().resolve("chargedclient_modulos.json");
    }
    public void cargar() {
        Path ruta = archivo();
        if (!Files.exists(ruta)) return;
        try (Reader lector = Files.newBufferedReader(ruta, StandardCharsets.UTF_8)) {
            Map<String, DatosModulo> datos = GSON.fromJson(lector, TIPO);
            if (datos == null) return;
            cargando = true;
            for (Map.Entry<String, DatosModulo> entrada : datos.entrySet()) {
                Modulo m = getPorNombre(entrada.getKey());
                if (m == null || entrada.getValue() == null) continue;
                m.setTecla(entrada.getValue().tecla);
                m.setParametros(entrada.getValue().parametros);
                if (entrada.getValue().activado) pendientes.put(m.getNombre(), true);
            }
        } catch (Exception error) {
            System.err.println("[ChargedClient] No se pudo cargar los módulos: " + error);
        } finally {
            cargando = false;
        }
    }
    private void aplicarPendientes() {
        cargando = true;
        try {
            for (Map.Entry<String, Boolean> entrada : pendientes.entrySet()) {
                Modulo m = getPorNombre(entrada.getKey());
                if (m != null) m.setActivado(entrada.getValue());
            }
        } catch (Exception error) {
            System.err.println("[ChargedClient] No se pudo activar un módulo guardado: " + error);
        } finally {
            pendientes.clear();
            cargando = false;
        }
    }
    public synchronized void guardar() {
        if (cargando) return;
        Map<String, DatosModulo> datos = new LinkedHashMap<>();
        for (Modulo m : modulos) {
            DatosModulo d = new DatosModulo();
            d.activado = pendientes.containsKey(m.getNombre()) ? pendientes.get(m.getNombre()) : m.estaActivado();
            d.tecla = m.getTecla();
            d.parametros = m.getParametros();
            datos.put(m.getNombre(), d);
        }
        try {
            Path ruta = archivo();
            Files.createDirectories(ruta.getParent());
            Path temporal = ruta.resolveSibling(ruta.getFileName() + ".tmp");
            try (Writer escritor = Files.newBufferedWriter(temporal, StandardCharsets.UTF_8)) {
                GSON.toJson(datos, TIPO, escritor);
            }
            Files.move(temporal, ruta, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException error) {
            System.err.println("[ChargedClient] No se pudo guardar los módulos: " + error);
        }
    }
}