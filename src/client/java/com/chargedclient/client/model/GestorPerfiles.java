package com.chargedclient.client.model;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import java.nio.file.StandardCopyOption;
import java.io.IOException;
import java.net.ConnectException;
import java.net.http.HttpTimeoutException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.stream.Stream;
public class GestorPerfiles {
    public record EntradaPerfil(String nombre, Integer idNube, boolean local) {}
    public record Listado(List<EntradaPerfil> entradas, String aviso) {}
    public record Resultado(String mensaje, boolean completo) {}
    private record Origen(Perfil perfil, String donde) {}
    private static final GestorPerfiles INSTANCIA = new GestorPerfiles();
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final Path carpeta = FabricLoader.getInstance().getConfigDir()
            .resolve("chargedclient").resolve("perfiles");
    private GestorPerfiles() {}
    public static GestorPerfiles getInstancia() { return INSTANCIA; }
    private APICliente api() { return APICliente.getInstancia(); }
    public String limpiarNombre(String nombre) {
        String limpio = (nombre == null) ? "" : nombre.trim().replaceAll("[^a-zA-Z0-9_-]", "_");
        return limpio.length() > 30 ? limpio.substring(0, 30) : limpio;
    }
    public CompletableFuture<Resultado> guardar(String nombreCrudo) {
        String nombre = limpiarNombre(nombreCrudo);
        if (nombre.isEmpty()) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("El nombre no puede estar vacío"));
        }
        Perfil perfil = capturar(nombre); 
        try {
            escribirLocal(perfil);
        } catch (IOException e) {
            return CompletableFuture.failedFuture(e);
        }
        if (!api().haySesion()) {
            return CompletableFuture.completedFuture(new Resultado(
                    "Guardado en local. Iniciá sesión para subirlo a la nube", false));
        }
        return subirANube(perfil).handle((omitidos, error) -> {
            if (error != null) {
                manejarSesion(error);
                return new Resultado("Guardado en local. Nube: " + describir(error), false);
            }
            String extra = omitidos > 0 ? " (" + omitidos + " módulo(s) no están en el catálogo)" : "";
            return new Resultado("Guardado en la nube y en local" + extra, omitidos == 0);
        });
    }
    private Perfil capturar(String nombre) {
        Perfil perfil = new Perfil(nombre);
        for (Modulo m : GestorModulos.getInstancia().getModulos()) {
            Perfil.DetalleModulo d = new Perfil.DetalleModulo();
            d.modulo = m.getNombre();
            d.estado = m.estaActivado();
            d.tecla = m.getTecla();
            d.parametros = new HashMap<>(m.getParametros());
            perfil.getDetalles().add(d);
        }
        return perfil;
    }
    private CompletableFuture<Integer> subirANube(Perfil perfil) {
        return api().pedir("GET", "/modulos", null).thenCompose(catalogo -> {
            Map<String, Integer> ids = mapearModulos(catalogo);
            JsonArray detalles = new JsonArray();
            int omitidos = 0;
            for (Perfil.DetalleModulo d : perfil.getDetalles()) {
                Integer id = ids.get(d.modulo.toLowerCase(Locale.ROOT));
                if (id == null) { omitidos++; continue; }
                JsonObject o = new JsonObject();
                o.addProperty("idModulo", id);
                o.addProperty("estado", d.estado);
                String tecla = teclaATexto(d.tecla);
                if (tecla == null) o.add("tecla", JsonNull.INSTANCE); else o.addProperty("tecla", tecla);
                o.add("parametros", gson.toJsonTree(d.parametros == null ? new HashMap<String, String>() : d.parametros));
                detalles.add(o);
            }
            if (detalles.size() == 0) {
                return CompletableFuture.<Integer>failedFuture(new IllegalStateException(
                        "ningún módulo del mod está en el catálogo de la web"));
            }
            JsonObject cuerpo = new JsonObject();
            cuerpo.addProperty("nombre", perfil.getNombre());
            cuerpo.add("detalles", detalles);
            final int sinCatalogo = omitidos;
            return api().pedir("GET", "/configs", null).thenCompose(lista -> {
                Integer idExistente = buscarIdConfig(lista, perfil.getNombre());
                CompletableFuture<JsonElement> envio = (idExistente == null)
                        ? api().pedir("POST", "/configs", cuerpo)
                        : api().pedir("PUT", "/configs/" + idExistente, cuerpo);
                return envio.thenApply(r -> sinCatalogo);
            });
        });
    }
    public CompletableFuture<Listado> listar() {
        List<String> locales = listarLocales();
        if (!api().haySesion()) {
            return CompletableFuture.completedFuture(new Listado(combinar(locales, null), ""));
        }
        return api().pedir("GET", "/configs", null)
                .thenApply(lista -> new Listado(combinar(locales, lista), ""))
                .exceptionally(error -> {
                    manejarSesion(error);
                    return new Listado(combinar(locales, null), "Nube no disponible: " + describir(error));
                });
    }
    public List<EntradaPerfil> listarSoloLocales() {
        return combinar(listarLocales(), null);
    }
    private List<EntradaPerfil> combinar(List<String> locales, JsonElement nube) {
        Map<String, EntradaPerfil> mapa = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if (nube != null && nube.isJsonArray()) {
            for (JsonElement el : nube.getAsJsonArray()) {
                JsonObject o = el.getAsJsonObject();
                String nombre = o.get("nombre").getAsString();
                mapa.put(nombre, new EntradaPerfil(nombre, o.get("id").getAsInt(), false));
            }
        }
        for (String nombre : locales) {
            EntradaPerfil existente = mapa.get(nombre);
            if (existente != null) {
                mapa.put(nombre, new EntradaPerfil(existente.nombre(), existente.idNube(), true));
            } else {
                mapa.put(nombre, new EntradaPerfil(nombre, null, true));
            }
        }
        return new ArrayList<>(mapa.values());
    }
    public CompletableFuture<Resultado> cargar(EntradaPerfil entrada) {
        boolean intentaNube = entrada.idNube() != null && api().haySesion();
        if (!intentaNube && !entrada.local()) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "iniciá sesión para cargar este perfil de la nube"));
        }
        CompletableFuture<Perfil> desdeNube = intentaNube
                ? descargar(entrada.idNube(), entrada.nombre())
                : CompletableFuture.failedFuture(new IllegalStateException("sin nube"));
        return desdeNube
                .thenApply(p -> new Origen(p, "nube"))
                .exceptionally(error -> {
                    if (!entrada.local()) {
                        manejarSesion(error);
                        throw new CompletionException(causaReal(error));
                    }
                    try {
                        return new Origen(leerLocal(entrada.nombre()), "local");
                    } catch (IOException e) {
                        throw new CompletionException(e);
                    }
                })
                .thenCompose(origen -> aplicarEnHiloDelJuego(origen.perfil()).thenApply(v -> {
                    String n = entrada.nombre();
                    if (origen.donde().equals("nube")) {
                        return new Resultado("Perfil '" + n + "' cargado desde la nube", true);
                    }
                    if (entrada.idNube() != null) {
                        String motivo = intentaNube ? "la nube no respondió" : "sin sesión";
                        return new Resultado("Perfil '" + n + "' cargado desde local (" + motivo + ")", false);
                    }
                    return new Resultado("Perfil '" + n + "' cargado", true);
                }));
    }
    private CompletableFuture<Perfil> descargar(int id, String nombre) {
        CompletableFuture<JsonElement> config = api().pedir("GET", "/configs/" + id, null);
        CompletableFuture<JsonElement> catalogo = api().pedir("GET", "/modulos", null);
        return config.thenCombine(catalogo, (c, m) -> {
            Map<Integer, String> nombres = new HashMap<>();
            for (JsonElement el : m.getAsJsonArray()) {
                JsonObject o = el.getAsJsonObject();
                nombres.put(o.get("id").getAsInt(), o.get("nombre").getAsString());
            }
            Perfil perfil = new Perfil(nombre);
            for (JsonElement el : c.getAsJsonObject().getAsJsonArray("detalles")) {
                JsonObject o = el.getAsJsonObject();
                String nombreModulo = nombres.get(o.get("idModulo").getAsInt());
                if (nombreModulo == null) continue; 
                Perfil.DetalleModulo d = new Perfil.DetalleModulo();
                d.modulo = nombreModulo;
                d.estado = o.has("estado") && !o.get("estado").isJsonNull() && o.get("estado").getAsBoolean();
                d.tecla = textoATecla(o.has("tecla") && !o.get("tecla").isJsonNull()
                        ? o.get("tecla").getAsString() : null);
                d.parametros = leerParametros(o.get("parametros"));
                perfil.getDetalles().add(d);
            }
            return perfil;
        });
    }
    private CompletableFuture<Void> aplicarEnHiloDelJuego(Perfil perfil) {
        CompletableFuture<Void> listo = new CompletableFuture<>();
        MinecraftClient.getInstance().execute(() -> {
            try {
                aplicar(perfil);
                listo.complete(null);
            } catch (Exception e) {
                listo.completeExceptionally(e);
            }
        });
        return listo;
    }
    private void aplicar(Perfil perfil) {
        for (Perfil.DetalleModulo d : perfil.getDetalles()) {
            Modulo m = GestorModulos.getInstancia().getPorNombre(d.modulo);
            if (m == null) continue;
            m.setActivado(d.estado);
            m.setTecla(d.tecla);
            m.setParametros(d.parametros);
        }
    }
    private void escribirLocal(Perfil perfil) throws IOException {
        Files.createDirectories(carpeta);
        Files.writeString(carpeta.resolve(perfil.getNombre() + ".json"), gson.toJson(perfil));
    }
        private boolean borrarLocal(String nombre) throws IOException {
        Path archivo = carpeta.resolve(limpiarNombre(nombre) + ".json");
        if (!Files.exists(archivo)) return false;
        Path papelera = carpeta.resolve("papelera");
        Files.createDirectories(papelera);
        Files.move(archivo, papelera.resolve(archivo.getFileName()), StandardCopyOption.REPLACE_EXISTING);
        return true;
    }
    public CompletableFuture<Resultado> eliminar(EntradaPerfil entrada) {
        if (entrada.local()) {
            try {
                borrarLocal(entrada.nombre());
            } catch (IOException e) {
                return CompletableFuture.failedFuture(e);
            }
        }
        if (entrada.idNube() == null) {
            return CompletableFuture.completedFuture(new Resultado(
                    "Perfil '" + entrada.nombre() + "' eliminado", true));
        }
        if (!api().haySesion()) {
            return CompletableFuture.completedFuture(new Resultado(
                    "Eliminado de local. Sigue en la nube: iniciá sesión para borrarlo de ahí", false));
        }
        return api().pedir("DELETE", "/configs/" + entrada.idNube(), null).handle((respuesta, error) -> {
            if (error != null) {
                manejarSesion(error);
                return new Resultado("Eliminado de local. Nube: " + describir(error), false);
            }
            return new Resultado("Perfil '" + entrada.nombre() + "' eliminado", true);
        });
    }
    private Perfil leerLocal(String nombre) throws IOException {
        Path archivo = carpeta.resolve(limpiarNombre(nombre) + ".json");
        if (!Files.exists(archivo)) {
            throw new IOException("No existe el perfil: " + nombre);
        }
        Perfil perfil = gson.fromJson(Files.readString(archivo), Perfil.class);
        if (perfil == null || perfil.getDetalles() == null) {
            throw new IOException("El perfil está dañado");
        }
        return perfil;
    }
    private List<String> listarLocales() {
        List<String> nombres = new ArrayList<>();
        if (!Files.isDirectory(carpeta)) return nombres;
        try (Stream<Path> archivos = Files.list(carpeta)) {
            archivos.forEach(p -> {
                String n = p.getFileName().toString();
                if (n.endsWith(".json")) nombres.add(n.substring(0, n.length() - 5));
            });
        } catch (IOException e) {
        }
        Collections.sort(nombres);
        return nombres;
    }
    private String teclaATexto(int codigo) {
        if (codigo == GLFW.GLFW_KEY_UNKNOWN) return null;
        try {
            String clave = InputUtil.fromKeyCode(codigo, -1).getTranslationKey();
            String texto = clave.startsWith("key.keyboard.")
                    ? clave.substring("key.keyboard.".length()) : clave;
            if (!texto.isEmpty() && texto.length() <= 15 && !texto.equals("unknown")) return texto;
        } catch (Exception ignorada) {
        }
        return "#" + codigo;
    }
    private int textoATecla(String texto) {
        if (texto == null || texto.isBlank()) return GLFW.GLFW_KEY_UNKNOWN;
        String t = texto.trim();
        try {
            if (t.matches("#-?\\d+")) return Integer.parseInt(t.substring(1));
            return InputUtil.fromTranslationKey("key.keyboard." + t).getCode();
        } catch (Exception e) {
            return GLFW.GLFW_KEY_UNKNOWN;
        }
    }
    private Map<String, Integer> mapearModulos(JsonElement catalogo) {
        Map<String, Integer> ids = new HashMap<>();
        for (JsonElement el : catalogo.getAsJsonArray()) {
            JsonObject o = el.getAsJsonObject();
            ids.put(o.get("nombre").getAsString().toLowerCase(Locale.ROOT), o.get("id").getAsInt());
        }
        return ids;
    }
    private Integer buscarIdConfig(JsonElement lista, String nombre) {
        if (lista == null || !lista.isJsonArray()) return null;
        for (JsonElement el : lista.getAsJsonArray()) {
            JsonObject o = el.getAsJsonObject();
            if (o.get("nombre").getAsString().equalsIgnoreCase(nombre)) return o.get("id").getAsInt();
        }
        return null;
    }
    private Map<String, String> leerParametros(JsonElement el) {
        Map<String, String> mapa = new HashMap<>();
        if (el == null || el.isJsonNull()) return mapa;
        try {
            JsonElement real = el;
            if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isString()) {
                real = JsonParser.parseString(el.getAsString());
            }
            if (real.isJsonObject()) {
                for (Map.Entry<String, JsonElement> e : real.getAsJsonObject().entrySet()) {
                    JsonElement v = e.getValue();
                    mapa.put(e.getKey(), v.isJsonPrimitive() ? v.getAsString() : v.toString());
                }
            }
        } catch (Exception ignorada) {
        }
        return mapa;
    }
    private static Throwable causaReal(Throwable e) {
        while (e instanceof CompletionException && e.getCause() != null) e = e.getCause();
        return e;
    }
    private void manejarSesion(Throwable error) {
        String m = causaReal(error).getMessage();
        if (m != null && m.startsWith("HTTP 401")) api().cerrarSesion();
    }
    public static String describir(Throwable error) {
        Throwable e = causaReal(error);
        if (e instanceof ConnectException) return "no se pudo conectar con el servidor";
        if (e instanceof HttpTimeoutException) return "el servidor tardó demasiado";
        String m = e.getMessage();
        if (m != null && m.startsWith("HTTP ")) {
            String codigo = m.substring(5).trim();
            return switch (codigo) {
                case "401" -> "la sesión venció, iniciá sesión de nuevo";
                case "403" -> "no tenés permiso para eso";
                case "400" -> "el servidor rechazó los datos";
                case "404" -> "el servidor no reconoce la solicitud";
                default -> "error del servidor (" + codigo + ")";
            };
        }
        if (e instanceof IllegalArgumentException || e instanceof IllegalStateException
                || e instanceof IOException) {
            return m != null ? m : e.getClass().getSimpleName();
        }
        return e.getClass().getSimpleName();
    }
}