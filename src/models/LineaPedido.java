package models;

/**
 * Línea de un pedido: indica el pedido, la pizza y la cantidad.
 */
public class LineaPedido {

    private final Pedido pedido;
    private final Pizza pizza;
    private final double precioUnitario;
    private int cantidad;

    public LineaPedido(Pedido pedido, Pizza pizza, int cantidad, double precioUnitario) {
        if (pedido == null) {
            throw new IllegalArgumentException("La línea debe pertenecer a un pedido.");
        }
        if (pizza == null) {
            throw new IllegalArgumentException("La línea debe indicar una pizza.");
        }
        if (precioUnitario <= 0) {
            throw new IllegalArgumentException("El precio de la línea debe ser mayor que cero.");
        }
        this.pedido = pedido;
        this.pizza = pizza;
        this.precioUnitario = precioUnitario;
        setCantidad(cantidad);
    }

    public Pedido getPedido() {
        return pedido;
    }

    public Pizza getPizza() {
        return pizza;
    }

    public int getCantidad() {
        return cantidad;
    }

    public void setCantidad(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad de pizzas debe ser mayor que cero.");
        }
        this.cantidad = cantidad;
    }

    public double getPrecioUnitario() {
        return precioUnitario;
    }

    public double getSubtotal() {
        return precioUnitario * cantidad;
    }

    @Override
    public String toString() {
        return pizza.getNombre() + " x" + cantidad;
    }
}
