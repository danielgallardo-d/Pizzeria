package models;

public class Repartidor {

    private final int codigo;
    private String nombre;
    private String telefono;
    private Transporte transporte;

    public Repartidor(int codigo, String nombre, String telefono, Transporte transporte) {
        if (codigo <= 0) {
            throw new IllegalArgumentException("El código del repartidor debe ser mayor que cero.");
        }
        this.codigo = codigo;
        setNombre(nombre);
        setTelefono(telefono);
        setTransporte(transporte);
    }

    public int getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = Validacion.nombrePersona(nombre, "repartidor");
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = Validacion.telefono(telefono, "repartidor");
    }

    public Transporte getTransporte() {
        return transporte;
    }

    public void setTransporte(Transporte transporte) {
        if (transporte == null) {
            throw new IllegalArgumentException("El medio de transporte es obligatorio.");
        }
        this.transporte = transporte;
    }

    public void comprobarCarga(int cajas) {
        int maximo = transporte.getCapacidadMaxima();
        if (cajas > maximo) {
            throw new IllegalStateException(nombre + " va en " + transporte.getEtiqueta().toLowerCase()
                    + " y puede llevar como máximo " + maximo + " cajas. Con este pedido llevaría " + cajas + ".");
        }
    }

    @Override
    public String toString() {
        return codigo + " - " + nombre + " (" + transporte.getEtiqueta() + ")";
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof Repartidor)) {
            return false;
        }
        return codigo == ((Repartidor) otro).codigo;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(codigo);
    }
}
