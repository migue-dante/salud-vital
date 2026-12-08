package seguridad;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

/** Hash de contraseñas con PBKDF2 (viene en Java, no hay que instalar nada). Se guarda iteraciones:sal:hash. */
public final class PasswordUtil {
    private static final int ITERACIONES = 210_000;
    private static final int BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil() { }

    public static String hash(char[] clave) {
        byte[] sal = new byte[16];
        RANDOM.nextBytes(sal);
        byte[] h = pbkdf2(clave, sal, ITERACIONES);
        Base64.Encoder b64 = Base64.getEncoder();
        return ITERACIONES + ":" + b64.encodeToString(sal) + ":" + b64.encodeToString(h);
    }

    public static boolean verificar(char[] clave, String guardado) {
        if (guardado == null) {
            return false;
        }
        String[] partes = guardado.split(":");
        if (partes.length != 3) {
            return false;
        }
        int iter = Integer.parseInt(partes[0]);
        byte[] sal = Base64.getDecoder().decode(partes[1]);
        byte[] esperado = Base64.getDecoder().decode(partes[2]);
        return MessageDigest.isEqual(esperado, pbkdf2(clave, sal, iter));
    }

    private static byte[] pbkdf2(char[] clave, byte[] sal, int iter) {
        PBEKeySpec spec = new PBEKeySpec(clave, sal, iter, BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("No se pudo calcular el hash", e);
        } finally {
            spec.clearPassword();
        }
    }
}
