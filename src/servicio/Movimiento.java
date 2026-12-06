package servicio;

import models.Caja;

public record Movimiento(Caja caja, Lugar origen, Lugar destino) {

    public enum Lugar {
        MESA,
        AUXILIAR,
        MANO,
        FUERA
    }
}
