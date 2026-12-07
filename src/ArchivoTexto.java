import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Scanner;

public class ArchivoTexto {
    public static ArrayList<String[]> leer(File archivo, int columnas) {
        ArrayList<String[]> filas = new ArrayList<String[]>();
        if (!archivo.exists()) return filas;
        int numero = 0;
        try (Scanner lector = new Scanner(archivo, "UTF-8")) {
            while (lector.hasNextLine()) {
                numero++;
                String[] campos = lector.nextLine().split("\\|", -1);
                if (campos.length != columnas) {
                    throw new IllegalArgumentException(archivo.getName() + ", línea " + numero + ": columnas incorrectas.");
                }
                for (int i = 0; i < campos.length; i++) {
                    campos[i] = campos[i].replace("%7C", "|").replace("%0D", "\r").replace("%0A", "\n")
                            .replace("%85", "\u0085").replace("%2028", "\u2028").replace("%2029", "\u2029")
                            .replace("%25", "%");
                }
                filas.add(campos);
            }
            if (lector.ioException() != null) throw new IllegalArgumentException("Error al leer " + archivo.getName());
        } catch (IOException error) {
            throw new IllegalArgumentException("No se pudo leer " + archivo.getName(), error);
        }
        return filas;
    }

    public static boolean booleano(String campo) {
        if (campo.equals("true")) return true;
        if (campo.equals("false")) return false;
        throw new IllegalArgumentException("El valor lógico debe ser true o false.");
    }

    public static IllegalArgumentException errorFila(String archivo, int linea, RuntimeException error) {
        return new IllegalArgumentException(archivo + ", línea " + linea + ": " + error.getMessage(), error);
    }
}
