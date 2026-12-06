package models;

public enum EstadoCaja {
    EN_MESA("En mesa"),
    DESPACHADA("Despachada"),
    FRIA("Fría / rehacer");

    private final String etiqueta;

    EstadoCaja(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
