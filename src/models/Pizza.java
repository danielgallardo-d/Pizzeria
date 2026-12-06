package models;

public class Pizza {

    private final int codigo;
    private String nombre;
    private TamanoPizza tamano;
    private double precio;

    public Pizza(int codigo, String nombre, TamanoPizza tamano, double precio) {
        if (codigo <= 0) {
            throw new IllegalArgumentException("El código de la pizza debe ser mayor que cero.");
        }
        this.codigo = codigo;
        setNombre(nombre);
        setTamano(tamano);
        setPrecio(precio);
    }

    public int getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre de la pizza es obligatorio.");
        }
        this.nombre = nombre.trim();
    }

    public TamanoPizza getTamano() {
        return tamano;
    }

    public void setTamano(TamanoPizza tamano) {
        if (tamano == null) {
            throw new IllegalArgumentException("El tamaño de la pizza es obligatorio.");
        }
        this.tamano = tamano;
    }

    public double getPrecio() {
        return precio;
    }

    public void setPrecio(double precio) {
        if (precio <= 0) {
            throw new IllegalArgumentException("El precio de la pizza debe ser mayor que cero.");
        }
        this.precio = precio;
    }

    @Override
    public String toString() {
        return codigo + " - " + nombre + " (" + tamano.getEtiqueta() + ")";
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof Pizza)) {
            return false;
        }
        return codigo == ((Pizza) otro).codigo;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(codigo);
    }
}
