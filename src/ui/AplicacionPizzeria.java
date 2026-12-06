package ui;

import java.sql.SQLException;

import dao.ErrorBD;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;
import servicio.Reloj;
import servicio.Repositorio;

public class AplicacionPizzeria extends Application {

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        try {
            Repositorio repositorio = new Repositorio(new Reloj());
            repositorio.cargar();

            PanelMesa panelMesa = new PanelMesa(repositorio);
            PanelPedidos panelPedidos = new PanelPedidos(repositorio);
            PanelEntregas panelEntregas = new PanelEntregas(repositorio);
            PanelCatalogo panelCatalogo = new PanelCatalogo(repositorio);

            TabPane pestanas = new TabPane();
            pestanas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
            pestanas.getTabs().addAll(
                    new Tab("Mesa de despacho", panelMesa),
                    new Tab("Pedidos", panelPedidos),
                    new Tab("Entregas", panelEntregas),
                    new Tab("Catálogo", panelCatalogo));

            pestanas.getSelectionModel().selectedItemProperty().addListener((obs, anterior, actual) -> {
                if (actual == null) {
                    return;
                }
                Object contenido = actual.getContent();
                if (contenido instanceof PanelMesa panel) {
                    panel.refrescar();
                } else if (contenido instanceof PanelPedidos panel) {
                    panel.refrescar();
                } else if (contenido instanceof PanelEntregas panel) {
                    panel.refrescar();
                } else if (contenido instanceof PanelCatalogo panel) {
                    panel.refrescar();
                }
            });

            Scene escena = new Scene(pestanas, 1280, 860);
            stage.setTitle("Pizzería - Mesa de despacho");
            stage.setMinWidth(1100);
            stage.setMinHeight(750);
            stage.setScene(escena);
            stage.show();
        } catch (SQLException e) {
            Utilidades.error("No se pudo cargar la información de la pizzería.\n\n" + ErrorBD.explicar(e));
            Platform.exit();
        } catch (Exception e) {
            Utilidades.error("No se pudo iniciar la aplicación.\n\n" + Utilidades.explicar(e));
            Platform.exit();
        }
    }
}
