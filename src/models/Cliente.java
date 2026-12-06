package models;

public class Cliente {

    private int codigo;
    private String nombre;
    private String telefono;
    private String direccion;

    public Cliente(int codigo, String nombre, String telefono, String direccion) {
        if (codigo < 0) {
            throw new IllegalArgumentException("El código del cliente no puede ser negativo.");
        }
        this.codigo = codigo;
        setNombre(nombre);
        setTelefono(telefono);
        setDireccion(direccion);
    }

    public int getCodigo() {
        return codigo;
    }

    public void setCodigo(int codigo) {
        if (codigo <= 0) {
            throw new IllegalArgumentException("El código del cliente debe ser mayor que cero.");
        }
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = Validacion.nombrePersona(nombre, "cliente");
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = Validacion.telefono(telefono, "cliente");
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = Validacion.direccion(direccion);
    }

    @Override
    public String toString() {
        return codigo + " - " + nombre;
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof Cliente)) {
            return false;
        }
        return codigo == ((Cliente) otro).codigo;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(codigo);
    }
}
