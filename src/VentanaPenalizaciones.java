import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;
import java.util.ArrayList;

public class VentanaPenalizaciones extends JFrame implements ActionListener {
    private PrestamoServicio servicio;
    private JComboBox<String> opciones = new JComboBox<>();
    private ArrayList<Integer> ids = new ArrayList<>();

    public VentanaPenalizaciones(PrestamoServicio servicio) {
        this.servicio = servicio;
        setTitle("SIGEB - Penalizaciones");
        setSize(700, 450);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        add(opciones, BorderLayout.CENTER);
        JPanel botones = new JPanel(new FlowLayout());
        JButton actualizar = new JButton("Actualizar"); actualizar.addActionListener(this); botones.add(actualizar);
        JButton resolver = new JButton("Resolver"); resolver.addActionListener(this); botones.add(resolver);
        add(botones, BorderLayout.SOUTH); mostrar();
        setVisible(true);
    }

    @Override
    public void actionPerformed(ActionEvent evento) {
        if (evento.getActionCommand().equals("Resolver") && opciones.getSelectedIndex() >= 0) {
            try {
                servicio.resolverPenalizacion(ids.get(opciones.getSelectedIndex()));
            } catch (SQLException error) {
                JOptionPane.showMessageDialog(this, error.getMessage());
            }
        }
        mostrar(); // vuelve a leer la base
    }

    // Cada fila: {id, id préstamo, lector, código, días, monto, resuelta}
    private void mostrar() {
        opciones.removeAllItems(); ids.clear();
        try {
            for (Object[] fila : servicio.penalizaciones()) {
                ids.add((Integer) fila[0]);
                opciones.addItem("Prestamo " + fila[1] + " - " + fila[2] + " - S/ " + fila[5]
                        + " - " + ((Boolean) fila[6] ? "Resuelta" : "Pendiente"));
            }
        } catch (SQLException error) {
            JOptionPane.showMessageDialog(this, error.getMessage());
        }
    }
}
