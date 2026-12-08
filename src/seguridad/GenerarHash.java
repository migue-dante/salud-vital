package seguridad;

/**
 * Imprime el hash de las contraseñas de los usuarios de prueba.
 * Miguel le pasa esos textos a Kevin para sus datos de prueba (columna usuario.contrasena_hash).
 * Uso: correr sin argumentos (claves de prueba) o con una clave como argumento.
 */
public class GenerarHash {
    public static void main(String[] args) {
        if (args.length > 0) {
            System.out.println(PasswordUtil.hash(args[0].toCharArray()));
            return;
        }
        String[][] usuarios = {
                {"recepcion", "Recep2026*"},
                {"admin", "Admin2026*"},
                {"director", "Direc2026*"}
        };
        for (String[] u : usuarios) {
            System.out.println(u[0] + " | " + u[1] + " | " + PasswordUtil.hash(u[1].toCharArray()));
        }
    }
}
