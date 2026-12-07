import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;
import java.util.ArrayList;

public class VentanaRegistrarPrestamo extends JFrame implements ActionListener {
    private PrestamoServicio servicio;
    private JComboBox<String> lectores = new JComboBox<>();
    private JComboBox<String> administradores = new JComboBox<>();
    private JComboBox<String> ejemplares = new JComboBox<>();
    private ArrayList<Integer> idsLectores = new ArrayList<>();
    private ArrayList<Integer> idsAdministradores = new ArrayList<>();
    private ArrayList<Integer> idsEjemplares = new ArrayList<>();
    private ArrayList<Integer> seleccionados = new ArrayList<>();
    private JTextArea listado = new JTextArea();

    public VentanaRegistrarPrestamo(PrestamoServicio servicio) {
        this.servicio = servicio;
        setTitle("SIGEB - RegistrarPrestamo");
        setSize(700, 450);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        JPanel formulario = new JPanel(new GridLayout(3, 2, 5, 5));
        formulario.add(new JLabel("Lector:")); formulario.add(lectores);
        formulario.add(new JLabel("Administrador:")); formulario.add(administradores);
        formulario.add(new JLabel("Ejemplar:")); formulario.add(ejemplares);
        add(formulario, BorderLayout.NORTH);
        listado.setEditable(false); add(listado, BorderLayout.CENTER);
        JPanel botones = new JPanel(new FlowLayout());
        for (String texto : new String[]{"Agregar ejemplar", "Limpiar", "Registrar"}) {
            JButton boton = new JButton(texto); boton.addActionListener(this); botones.add(boton);
        }
        add(botones, BorderLayout.SOUTH);
        cargarListas();
        setVisible(true);
    }

    // Lee de la base los usuarios activos y los ejemplares disponibles
    private void cargarListas() {
        try {
            llenar(lectores, idsLectores, servicio.lectoresActivos());
            llenar(administradores, idsAdministradores, servicio.administradoresActivos());
            llenar(ejemplares, idsEjemplares, servicio.ejemplaresDisponibles());
        } catch (SQLException error) {
            JOptionPane.showMessageDialog(this, error.getMessage());
        }
    }

    // Cada fila trae {id, texto}
    private void llenar(JComboBox<String> combo, ArrayList<Integer> ids, ArrayList<Object[]> filas) {
        combo.removeAllItems();
        ids.clear();
        for (Object[] fila : filas) {
            ids.add((Integer) fila[0]);
            combo.addItem((String) fila[1]);
        }
    }

    @Override
    public void actionPerformed(ActionEvent evento) {
        String accion = evento.getActionCommand();
        if (accion.equals("Limpiar")) { seleccionados.clear(); listado.setText(""); return; }
        if (accion.equals("Agregar ejemplar")) {
            if (ejemplares.getSelectedIndex() < 0) return;
            int idEjemplar = idsEjemplares.get(ejemplares.getSelectedIndex());
            if (seleccionados.contains(idEjemplar)) {
                JOptionPane.showMessageDialog(this, "Ejemplar ya seleccionado"); return;
            }
            seleccionados.add(idEjemplar);
            listado.append(ejemplares.getSelectedItem() + "\n");
            return;
        }
        if (lectores.getSelectedIndex() < 0 || administradores.getSelectedIndex() < 0) {
            JOptionPane.showMessageDialog(this, "Registre un lector y un administrador activos"); return;
        }
        try {
            int idPrestamo = servicio.registrarPrestamo(idsLectores.get(lectores.getSelectedIndex()),
                    idsAdministradores.get(administradores.getSelectedIndex()), seleccionados);
            JOptionPane.showMessageDialog(this, "Prestamo registrado: " + idPrestamo);
            dispose();
        } catch (SQLException error) {
            JOptionPane.showMessageDialog(this, "No se registro: " + error.getMessage());
            cargarListas(); // muestra lo que realmente quedó guardado
        }
    }
}
