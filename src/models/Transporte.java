package models;

public enum Transporte {
    MOTO("Moto", 6),
    CARRO("Carro", 10);

    private final String etiqueta;
    private final int capacidadMaxima;

    Transporte(String etiqueta, int capacidadMaxima) {
        this.etiqueta = etiqueta;
        this.capacidadMaxima = capacidadMaxima;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public int getCapacidadMaxima() {
        return capacidadMaxima;
    }
}
