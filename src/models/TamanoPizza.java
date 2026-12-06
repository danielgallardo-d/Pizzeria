package models;

public enum TamanoPizza {
    GRANDE("Grande"),
    MEDIANA("Mediana"),
    PEQUENA("Pequeña");

    private final String etiqueta;

    TamanoPizza(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}
