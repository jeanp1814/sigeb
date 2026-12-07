import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;
import java.util.ArrayList;

public class VentanaConsultarPrestamos extends JFrame implements ActionListener {
    private PrestamoServicio servicio;
    private JComboBox<String> filtro = new JComboBox<>(new String[]{"Historial", "Pendientes", "Vencidos"});
    private JTextArea listado = new JTextArea();

    public VentanaConsultarPrestamos(PrestamoServicio servicio) {
        this.servicio = servicio;
        setTitle("SIGEB - ConsultarPrestamos");
        setSize(700, 450);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        add(filtro, BorderLayout.NORTH); filtro.addActionListener(this);
        listado.setEditable(false); add(new JScrollPane(listado), BorderLayout.CENTER);
        JButton actualizar = new JButton("Actualizar"); actualizar.addActionListener(this);
        add(actualizar, BorderLayout.SOUTH); mostrar();
        setVisible(true);
    }

    @Override
    public void actionPerformed(ActionEvent evento) {
        mostrar();
    }

    // Cada fila de la base es un ejemplar prestado (columnas descritas en PrestamoDAO)
    private void mostrar() {
        listado.setText("");
        try {
            ArrayList<Object[]> filas;
            if (filtro.getSelectedIndex() == 1) filas = servicio.pendientes();
            else if (filtro.getSelectedIndex() == 2) filas = servicio.vencidos();
            else filas = servicio.historial();
            for (Object[] fila : filas) {
                listado.append("Prestamo: " + fila[0] + " | Lector: " + fila[3] + " | Ejemplar: " + fila[6]
                        + " | Limite: " + fila[8] + " | Devolucion: " + (fila[9] == null ? "pendiente" : fila[9]) + "\n");
            }
        } catch (SQLException error) {
            JOptionPane.showMessageDialog(this, error.getMessage());
        }
    }
}
