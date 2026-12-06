package models;

import java.time.Duration;
import java.time.LocalDateTime;

public class Caja {

    private final int codigo;
    private final Pedido pedido;
    private final Pizza pizza;
    private final LocalDateTime horaColocada;
    private EstadoCaja estado;

    public Caja(int codigo, Pedido pedido, Pizza pizza, LocalDateTime horaColocada) {
        if (codigo <= 0) {
            throw new IllegalArgumentException("El código de la caja debe ser mayor que cero.");
        }
        if (pedido == null) {
            throw new IllegalArgumentException("La caja debe pertenecer a un pedido.");
        }
        if (pizza == null) {
            throw new IllegalArgumentException("La caja debe contener una pizza.");
        }
        if (horaColocada == null) {
            throw new IllegalArgumentException("La hora en que se colocó la caja es obligatoria.");
        }
        this.codigo = codigo;
        this.pedido = pedido;
        this.pizza = pizza;
        this.horaColocada = horaColocada;
        this.estado = EstadoCaja.EN_MESA;
    }

    public int getCodigo() {
        return codigo;
    }

    public Pedido getPedido() {
        return pedido;
    }

    public Pizza getPizza() {
        return pizza;
    }

    public LocalDateTime getHoraColocada() {
        return horaColocada;
    }

    public EstadoCaja getEstado() {
        return estado;
    }

    public void setEstado(EstadoCaja estado) {
        if (estado == null) {
            throw new IllegalArgumentException("El estado de la caja es obligatorio.");
        }
        this.estado = estado;
    }

    public long getMinutosEspera(LocalDateTime ahora) {
        if (ahora == null) {
            throw new IllegalArgumentException("La hora actual es obligatoria.");
        }
        long minutos = Duration.between(horaColocada, ahora).toMinutes();
        return Math.max(0, minutos);
    }

    public boolean esperaMasDe(int minutos, LocalDateTime ahora) {
        return Duration.between(horaColocada, ahora).compareTo(Duration.ofMinutes(minutos)) > 0;
    }

    @Override
    public String toString() {
        return "Caja " + codigo + " (pedido " + pedido.getNumero() + ")";
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof Caja)) {
            return false;
        }
        return codigo == ((Caja) otro).codigo;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(codigo);
    }
}
