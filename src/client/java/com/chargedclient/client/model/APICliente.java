package com.chargedclient.client.model;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
public class APICliente {
    public static class ErrorHttp extends RuntimeException {
        private final int codigo;
        private final String mensajeServidor;
        public ErrorHttp(int codigo, String mensajeServidor) {
            super("HTTP " + codigo);
            this.codigo = codigo;
            this.mensajeServidor = mensajeServidor;
        }
        public int getCodigo() { return codigo; }
        public String getMensajeServidor() { return mensajeServidor; }
    }
    private static final APICliente INSTANCIA = new APICliente();
    private static final String BASE = "https://backendchargedclient.onrender.com/api";
    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(60)).build();
    private final Gson gson = new Gson();
    private volatile String token;
    private volatile String ultimoError = "";
    public static APICliente getInstancia() { return INSTANCIA; }
    public boolean haySesion() { return token != null; }
    public void cerrarSesion() { token = null; }
    public String getUltimoError() { return ultimoError; }
    public CompletableFuture<Boolean> iniciarSesion(String usuario, String contraseña) {
        JsonObject cuerpo = new JsonObject();
        cuerpo.addProperty("usuario", usuario);
        cuerpo.addProperty("contraseña", contraseña);
        return pedir("POST", "/autenticacion/iniciarsesion", cuerpo)
                .thenApply(json -> {
                    token = json.getAsJsonObject().get("token").getAsString();
                    ultimoError = "";
                    return true;
                })
                .exceptionally(e -> {
                    ultimoError = describirError(e);
                    System.err.println("[ChargedClient] Falló al iniciar sesión: " + e);
                    return false;
                });
    }
    public CompletableFuture<JsonElement> pedir(String metodo, String ruta, JsonElement cuerpo) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(BASE + ruta))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json");
        if (token != null) b.header("Authorization", "Bearer " + token);
        b.method(metodo, cuerpo == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(gson.toJson(cuerpo)));
        return http.sendAsync(b.build(), HttpResponse.BodyHandlers.ofString())
                .thenApply(r -> {
                    if (r.statusCode() / 100 != 2) {
                        throw new ErrorHttp(r.statusCode(), leerMensaje(r.body()));
                    }
                    return r.body().isBlank() ? JsonNull.INSTANCE : JsonParser.parseString(r.body());
                });
    }
    private String leerMensaje(String cuerpo) {
        try {
            JsonElement e = JsonParser.parseString(cuerpo);
            if (e.isJsonObject() && e.getAsJsonObject().has("error")) {
                return e.getAsJsonObject().get("error").getAsString();
            }
        } catch (Exception ignorada) {
        }
        return null;
    }
    private String describirError(Throwable error) {
        Throwable causa = error;
        if (causa instanceof CompletionException && causa.getCause() != null) {
            causa = causa.getCause();
        }
        if (causa instanceof ErrorHttp errorHttp) {
            return switch (errorHttp.getCodigo()) {
                case 401 -> "Usuario o contraseña incorrectos";
                case 400 -> errorHttp.getMensajeServidor() != null ? errorHttp.getMensajeServidor() : "Datos inválidos";
                case 404 -> "El servidor no reconoce la solicitud";
                default -> "Error del servidor (" + errorHttp.getCodigo() + ")";
            };
        }
        if (causa instanceof ConnectException) return "No se pudo conectar con el servidor";
        if (causa instanceof HttpTimeoutException) return "El servidor tardó demasiado";
        if (causa instanceof NullPointerException) return "Respuesta inesperada del servidor";
        return "Error de red: " + causa.getClass().getSimpleName();
    }
}