public class Dinero {
    public static long leer(String texto) {
        String dato = texto.trim();
        int punto = dato.indexOf('.');
        String entero = punto < 0 ? dato : dato.substring(0, punto);
        String decimal = punto < 0 ? "" : dato.substring(punto + 1);
        if (entero.isEmpty() && decimal.isEmpty()) throw new NumberFormatException("Ingrese un monto.");
        long unidades = 0;
        for (int i = 0; i < entero.length(); i++) {
            unidades = unidades * 10 + digito(entero.charAt(i));
            if (unidades > 99_999_999_999_999L) throw new NumberFormatException("Monto fuera de rango.");
        }
        int centavos = 0;
        for (int i = 0; i < decimal.length(); i++) {
            int numero = digito(decimal.charAt(i));
            if (i == 0) centavos = numero * 10;
            else if (i == 1) centavos += numero;
            else if (numero != 0) throw new NumberFormatException("Use hasta dos decimales.");
        }
        return unidades * 100 + centavos;
    }

    public static long multiplicar(long centavos, int dias) {
        if (centavos < 0 || dias < 0 || (dias > 0 && centavos > 9_999_999_999_999_999L / dias)) {
            throw new IllegalArgumentException("El monto de la penalización supera el límite.");
        }
        return centavos * dias;
    }

    public static String mostrar(long centavos) {
        long decimal = centavos % 100;
        return centavos / 100 + "." + (decimal < 10 ? "0" : "") + decimal;
    }

    private static int digito(char letra) {
        if (letra < '0' || letra > '9') throw new NumberFormatException("Ingrese un monto válido.");
        return letra - '0';
    }
}
