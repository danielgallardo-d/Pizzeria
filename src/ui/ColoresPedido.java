package ui;

import models.Pedido;

class ColoresPedido {

    private static final String[] TONOS = {
        "#F2A7A0", "#8FC1F5", "#F5DE6C", "#8AD3A2", "#C9A9EE",
        "#F9BD78", "#7FD8D8", "#EFA3D3", "#C5DC7A", "#CDBBA7"
    };

    private final int[] dueno = new int[TONOS.length];

    void actualizar(Pedido[] enMesa) {
        for (int i = 0; i < dueno.length; i++) {
            if (!sigueEnMesa(dueno[i], enMesa)) {
                dueno[i] = 0;
            }
        }
        for (Pedido pedido : enMesa) {
            if (tonoDe(pedido.getNumero()) < 0) {
                int libre = pedido.getNumero() % dueno.length;
                while (dueno[libre] != 0) {
                    libre = (libre + 1) % dueno.length;
                }
                dueno[libre] = pedido.getNumero();
            }
        }
    }

    String de(Pedido pedido) {
        int tono = tonoDe(pedido.getNumero());
        return tono < 0 ? "#E0E0E0" : TONOS[tono];
    }

    private int tonoDe(int numero) {
        for (int i = 0; i < dueno.length; i++) {
            if (dueno[i] == numero) {
                return i;
            }
        }
        return -1;
    }

    private boolean sigueEnMesa(int numero, Pedido[] enMesa) {
        for (Pedido pedido : enMesa) {
            if (pedido.getNumero() == numero) {
                return true;
            }
        }
        return false;
    }
}
