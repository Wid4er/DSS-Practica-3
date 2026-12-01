package es.ugr.dss.dssshop.util;
public final class Errors {
    private Errors() { }
    public static String http(int status) {
        switch (status) {
            case 400: return "Revisa los datos introducidos.";
            case 401: return "Inicia sesión de nuevo: credenciales ausentes o incorrectas.";
            case 403: return "Tu usuario no tiene permiso para esta acción.";
            case 404: return "El recurso ya no está disponible. Actualiza el catálogo.";
            case 409: return "Hay un conflicto con la solicitud. Consulta el pedido pendiente.";
            default: return status >= 500 ? "El servidor no pudo completar la operación." : "Respuesta HTTP " + status;
        }
    }
    public static String network() { return "No se pudo completar la conexión. Comprueba el servidor y vuelve a intentarlo."; }
    public static String failure(Throwable error) {
        return error instanceof java.net.ProtocolException || error instanceof com.google.gson.JsonParseException
                ? "El servidor devolvió una respuesta no válida." : network();
    }
}
