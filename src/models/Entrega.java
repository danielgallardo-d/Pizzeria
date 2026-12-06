package models;

import java.time.Duration;
import java.time.LocalDateTime;

public class Entrega {

    public static final int MINUTOS_SIN_DESCUENTO = 60;

    private final Pedido pedido;
    private final LocalDateTime horaSalida;
    private LocalDateTime horaEntrega;

    public Entrega(Pedido pedido, LocalDateTime horaSalida) {
        if (pedido == null) {
            throw new IllegalArgumentException("La entrega debe pertenecer a un pedido.");
        }
        if (pedido.getRepartidor() == null) {
            throw new IllegalArgumentException("La entrega debe tener un repartidor.");
        }
        if (horaSalida == null) {
            throw new IllegalArgumentException("La hora de salida es obligatoria.");
        }
        this.pedido = pedido;
        this.horaSalida = horaSalida;
    }

    public Pedido getPedido() {
        return pedido;
    }

    public Repartidor getRepartidor() {
        return pedido.getRepartidor();
    }

    public LocalDateTime getHoraSalida() {
        return horaSalida;
    }

    public LocalDateTime getHoraEntrega() {
        return horaEntrega;
    }

    public boolean estaEntregada() {
        return horaEntrega != null;
    }

    public void registrarEntrega(LocalDateTime horaEntrega) {
        if (horaEntrega == null) {
            throw new IllegalArgumentException("La hora de entrega es obligatoria.");
        }
        if (this.horaEntrega != null) {
            throw new IllegalStateException("La entrega ya estaba registrada.");
        }
        if (horaEntrega.isBefore(horaSalida)) {
            throw new IllegalArgumentException("La hora de entrega no puede ser anterior a la salida.");
        }
        this.horaEntrega = horaEntrega;
    }

    void anularLlegada() {
        horaEntrega = null;
    }

    public long getDuracionMinutos() {
        if (!estaEntregada()) {
            return 0;
        }
        return Duration.between(horaSalida, horaEntrega).toMinutes();
    }

    public boolean tieneDescuento() {
        return estaEntregada() && Duration.between(horaSalida, horaEntrega)
                .compareTo(Duration.ofMinutes(MINUTOS_SIN_DESCUENTO)) > 0;
    }

    public double getDescuento() {
        return tieneDescuento() ? Math.round(pedido.getImporte() * 10) / 100.0 : 0;
    }

    public double getImporteFinal() {
        return pedido.getImporte() - getDescuento();
    }
}
