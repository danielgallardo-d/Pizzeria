package models;

import java.time.LocalDateTime;

public class Pedido {

    public static final int MAX_PIZZAS = 10;
    private static final int MAX_LINEAS = 10;

    private int numero;
    private final Cliente cliente;
    private final LocalDateTime fechaHora;
    private EstadoPedido estado;
    private Repartidor repartidor;
    private Entrega entrega;
    private final LineaPedido[] lineas;
    private int numLineas;

    public Pedido(int numero, Cliente cliente, LocalDateTime fechaHora) {
        if (numero < 0) {
            throw new IllegalArgumentException("El número de pedido no puede ser negativo.");
        }
        if (cliente == null) {
            throw new IllegalArgumentException("El pedido debe tener un cliente.");
        }
        if (fechaHora == null) {
            throw new IllegalArgumentException("La fecha y hora del pedido son obligatorias.");
        }
        this.numero = numero;
        this.cliente = cliente;
        this.fechaHora = fechaHora;
        this.estado = EstadoPedido.PREPARACION;
        this.lineas = new LineaPedido[MAX_LINEAS];
        this.numLineas = 0;
    }

    public int getNumero() {
        return numero;
    }

    public void setNumero(int numero) {
        if (numero < 0) {
            throw new IllegalArgumentException("El número de pedido no puede ser negativo.");
        }
        this.numero = numero;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public EstadoPedido getEstado() {
        return estado;
    }

    public void setEstado(EstadoPedido estado) {
        if (estado == null) {
            throw new IllegalArgumentException("El estado del pedido es obligatorio.");
        }
        this.estado = estado;
    }

    public Repartidor getRepartidor() {
        return repartidor;
    }

    public void setRepartidor(Repartidor repartidor) {
        if (repartidor == null) {
            throw new IllegalArgumentException("El repartidor no puede ser nulo.");
        }
        this.repartidor = repartidor;
    }

    public Entrega getEntrega() {
        return entrega;
    }

    public void setEntrega(Entrega entrega) {
        if (entrega == null) {
            throw new IllegalArgumentException("La entrega no puede ser nula.");
        }
        this.entrega = entrega;
    }

    public void agregarLinea(Pizza pizza, int cantidad) {
        if (pizza == null) {
            throw new IllegalArgumentException("La línea debe indicar una pizza.");
        }
        agregarLinea(pizza, cantidad, pizza.getPrecio());
    }

    public void agregarLinea(Pizza pizza, int cantidad, double precioUnitario) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad de pizzas debe ser mayor que cero.");
        }
        if (getTotalPizzas() + cantidad > MAX_PIZZAS) {
            throw new IllegalStateException("Un pedido no puede tener más de " + MAX_PIZZAS + " pizzas.");
        }
        if (numLineas >= lineas.length) {
            throw new IllegalStateException("El pedido admite como máximo " + MAX_LINEAS + " líneas.");
        }
        lineas[numLineas] = new LineaPedido(this, pizza, cantidad, precioUnitario);
        numLineas++;
    }

    public void modificarCantidad(LineaPedido linea, int cantidad) {
        if (linea == null) {
            throw new IllegalArgumentException("La línea no puede ser nula.");
        }
        if (linea.getPedido() != this) {
            throw new IllegalArgumentException("La línea no pertenece a este pedido.");
        }
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad de pizzas debe ser mayor que cero.");
        }
        int totalSinLinea = getTotalPizzas() - linea.getCantidad();
        if (totalSinLinea + cantidad > MAX_PIZZAS) {
            throw new IllegalStateException("Un pedido no puede tener más de " + MAX_PIZZAS + " pizzas.");
        }
        linea.setCantidad(cantidad);
    }

    public void quitarLinea(LineaPedido linea) {
        int indice = 0;
        while (indice < numLineas && lineas[indice] != linea) {
            indice++;
        }
        if (indice == numLineas) {
            throw new IllegalArgumentException("La línea no pertenece a este pedido.");
        }
        numLineas--;
        System.arraycopy(lineas, indice + 1, lineas, indice, numLineas - indice);
        lineas[numLineas] = null;
    }

    public LineaPedido[] getLineas() {
        LineaPedido[] copia = new LineaPedido[numLineas];
        System.arraycopy(lineas, 0, copia, 0, numLineas);
        return copia;
    }

    public LineaPedido buscarLinea(Pizza pizza) {
        for (int i = 0; i < numLineas; i++) {
            if (lineas[i].getPizza().equals(pizza)) {
                return lineas[i];
            }
        }
        return null;
    }

    public int getTotalPizzas() {
        int total = 0;
        for (int i = 0; i < numLineas; i++) {
            total += lineas[i].getCantidad();
        }
        return total;
    }

    public double getImporte() {
        double total = 0;
        for (int i = 0; i < numLineas; i++) {
            total += lineas[i].getSubtotal();
        }
        return total;
    }

    public double getDescuento() {
        return entrega != null ? entrega.getDescuento() : 0;
    }

    public double getImporteFinal() {
        return getImporte() - getDescuento();
    }

    public long getDuracionEntregaMinutos() {
        return entrega != null ? entrega.getDuracionMinutos() : 0;
    }

    public void marcarListo() {
        if (estado == EstadoPedido.LISTO) {
            return;
        }
        if (estado != EstadoPedido.PREPARACION) {
            throw new IllegalStateException(
                    "El pedido no se puede marcar como listo desde el estado " + estado.getEtiqueta() + ".");
        }
        estado = EstadoPedido.LISTO;
    }

    public void marcarEnCamino(LocalDateTime horaSalida) {
        if (estado != EstadoPedido.LISTO) {
            throw new IllegalStateException("El pedido debe estar listo antes de salir.");
        }
        if (repartidor == null) {
            throw new IllegalStateException("Debe asignar un repartidor antes de entregar el pedido.");
        }
        this.entrega = new Entrega(this, horaSalida);
        this.estado = EstadoPedido.EN_CAMINO;
    }

    public void marcarEntregado(LocalDateTime horaEntrega) {
        if (estado != EstadoPedido.EN_CAMINO || entrega == null) {
            throw new IllegalStateException("El pedido debe estar en camino antes de registrar la entrega.");
        }
        entrega.registrarEntrega(horaEntrega);
        this.estado = EstadoPedido.ENTREGADO;
    }

    public void volverA(EstadoPedido anterior) {
        setEstado(anterior);
        if (anterior == EstadoPedido.EN_CAMINO) {
            entrega.anularLlegada();
        } else if (anterior != EstadoPedido.ENTREGADO) {
            entrega = null;
        }
    }

    @Override
    public String toString() {
        return numero + " - " + cliente.getNombre();
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof Pedido)) {
            return false;
        }
        return numero == ((Pedido) otro).numero;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(numero);
    }
}
