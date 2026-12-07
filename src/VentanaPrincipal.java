import javax.swing.*;
import java.awt.*;

public class VentanaPrincipal extends JFrame {
    public VentanaPrincipal(Biblioteca biblioteca, PrestamoServicio servicio) {
        setTitle(biblioteca.getNombre() + " · MySQL");
        setSize(550, 300);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        add(new JLabel("Sistema de Gestión de Biblioteca", SwingConstants.CENTER), BorderLayout.NORTH);

        JPanel panel = new JPanel(new GridLayout(3, 1, 10, 10));
        panel.add(boton("Usuarios", () -> new VentanaUsuarios(biblioteca).setVisible(true)));
        panel.add(boton("Catálogo e inventario", () -> new VentanaCatalogo(biblioteca).setVisible(true)));
        panel.add(boton("Préstamos y devoluciones", () -> new VentanaPrestamosDevoluciones(
                servicio, evento -> ejecutar(() -> new VentanaPoliticaPrestamos(biblioteca)))));
        add(panel, BorderLayout.CENTER);
        setVisible(true);
    }

    private JButton boton(String texto, Runnable accion) {
        JButton boton = new JButton(texto);
        boton.addActionListener(evento -> ejecutar(accion));
        return boton;
    }

    private void ejecutar(Runnable accion) {
        try {
            accion.run();
        } catch (ConexionBD.ErrorBD error) {
            JOptionPane.showMessageDialog(this, "No se pudo consultar la base: " + error.getMessage(),
                    "Error de base de datos", JOptionPane.ERROR_MESSAGE);
        }
    }
}
