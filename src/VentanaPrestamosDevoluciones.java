import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class VentanaPrestamosDevoluciones extends JFrame implements ActionListener {
    private PrestamoServicio servicio;

    public VentanaPrestamosDevoluciones(PrestamoServicio servicio, ActionListener abrirPolitica) {
        this.servicio = servicio;
        setTitle("SIGEB - PrestamosDevoluciones");
        setSize(700, 450);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        JPanel botones = new JPanel(new GridLayout(5, 1, 5, 5));
        for (String texto : new String[]{"Registrar prestamo", "Registrar devolucion", "Consultar prestamos", "Penalizaciones"}) {
            JButton boton = new JButton(texto); boton.addActionListener(this); botones.add(boton);
        }
        JButton politica = new JButton("Politica de prestamos");
        politica.addActionListener(abrirPolitica); botones.add(politica);
        add(botones, BorderLayout.CENTER);
        setVisible(true);
    }

    @Override
    public void actionPerformed(ActionEvent evento) {
        String accion = evento.getActionCommand();
        if (accion.equals("Registrar prestamo")) new VentanaRegistrarPrestamo(servicio);
        else if (accion.equals("Registrar devolucion")) new VentanaRegistrarDevolucion(servicio);
        else if (accion.equals("Consultar prestamos")) new VentanaConsultarPrestamos(servicio);
        else new VentanaPenalizaciones(servicio);
    }
}
