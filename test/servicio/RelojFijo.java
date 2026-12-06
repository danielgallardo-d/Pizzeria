package servicio;

import java.time.LocalDateTime;

class RelojFijo extends Reloj {

    private LocalDateTime ahora;

    RelojFijo(LocalDateTime ahora) {
        this.ahora = ahora;
    }

    @Override
    public LocalDateTime ahora() {
        return ahora;
    }

    void avanzarMinutos(long minutos) {
        ahora = ahora.plusMinutes(minutos);
    }

    void avanzarSegundos(long segundos) {
        ahora = ahora.plusSeconds(segundos);
    }
}
