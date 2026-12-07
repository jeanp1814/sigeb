import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;

public class VentanaRegistrarDevolucion extends JFrame implements ActionListener {
    private PrestamoServicio servicio;
    private JComboBox<String> pendientes = new JComboBox<>();
    private JComboBox<String> administradores = new JComboBox<>();
    private ArrayList<Integer> idsDetalles = new ArrayList<>();
    private ArrayList<Integer> idsAdministradores = new ArrayList<>();
    private JTextField fecha = new JTextField(LocalDate.now().toString());

    public VentanaRegistrarDevolucion(PrestamoServicio servicio) {
        this.servicio = servicio;
        setTitle("SIGEB - RegistrarDevolucion");
        setSize(700, 450);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        JPanel datos = new JPanel(new GridLayout(3, 2, 5, 5));
        datos.add(new JLabel("Ejemplar pendiente:")); datos.add(pendientes);
        datos.add(new JLabel("Administrador:")); datos.add(administradores);
        datos.add(new JLabel("Fecha AAAA-MM-DD:")); datos.add(fecha);
        add(datos, BorderLayout.NORTH);
        JButton registrar = new JButton("Registrar devolucion");
        registrar.addActionListener(this); add(registrar, BorderLayout.SOUTH);
        cargarListas();
        setVisible(true);
    }

    // Lee de la base los ejemplares pendientes y los administradores activos
    private void cargarListas() {
        pendientes.removeAllItems(); idsDetalles.clear();
        administradores.removeAllItems(); idsAdministradores.clear();
        try {
            for (Object[] fila : servicio.pendientes()) {
                idsDetalles.add((Integer) fila[4]);
                pendientes.addItem("Prestamo " + fila[0] + " - " + fila[6] + " - limite: " + fila[8]);
            }
            for (Object[] fila : servicio.administradoresActivos()) {
                idsAdministradores.add((Integer) fila[0]);
                administradores.addItem((String) fila[1]);
            }
        } catch (SQLException error) {
            JOptionPane.showMessageDialog(this, error.getMessage());
        }
    }

    @Override
    public void actionPerformed(ActionEvent evento) {
        if (pendientes.getSelectedIndex() < 0 || administradores.getSelectedIndex() < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione un detalle y un administrador"); return;
        }
        LocalDate devolucion;
        try { devolucion = LocalDate.parse(fecha.getText().trim()); }
        catch (java.time.format.DateTimeParseException error) {
            JOptionPane.showMessageDialog(this, "Fecha incorrecta: use AAAA-MM-DD"); return;
        }
        try {
            BigDecimal monto = servicio.registrarDevolucion(idsDetalles.get(pendientes.getSelectedIndex()), devolucion,
                    idsAdministradores.get(administradores.getSelectedIndex()), "Devolucion registrada");
            String mensaje = "Devolucion registrada";
            if (monto.signum() > 0) mensaje += " - Penalizacion: S/ " + monto;
            JOptionPane.showMessageDialog(this, mensaje); dispose();
        } catch (SQLException error) {
            JOptionPane.showMessageDialog(this, "No se registro: " + error.getMessage());
            cargarListas(); // muestra lo que realmente quedó guardado
        }
    }
}
