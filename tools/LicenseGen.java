import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

/**
 * Offline license generator for AmozeshYar.
 *
 * The private key never leaves this tool / the GitHub secret.
 * Usage:
 *   java LicenseGen.java --device A1B2C3D4E5F60718 --days 365 --name "Owner" --role all
 *   java LicenseGen.java --device A1B2C3D4E5F60718 --expires 0 --role all
 *   java LicenseGen.java --gen-key --out license-private.pem
 *
 * Private key sources (in order): --key-file, env LICENSE_PRIVATE_KEY.
 */
public final class LicenseGen {
    private static final long DAY_MS = 24L * 60L * 60L * 1000L;
    private static final String PREFIX = "AMZ1";

    public static void main(String[] args) throws Exception {
        String device = null;
        long days = 365;
        Long expires = null;
        String name = "";
        String role = "all";
        String keyFile = null;
        String out = "license-private.pem";
        boolean genKey = false;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            switch (arg) {
                case "--device":
                    device = next(args, ++i, arg);
                    break;
                case "--days":
                    days = Long.parseLong(next(args, ++i, arg));
                    break;
                case "--expires":
                    expires = Long.parseLong(next(args, ++i, arg));
                    break;
                case "--name":
                    name = next(args, ++i, arg);
                    break;
                case "--role":
                    role = next(args, ++i, arg);
                    break;
                case "--key-file":
                    keyFile = next(args, ++i, arg);
                    break;
                case "--out":
                    out = next(args, ++i, arg);
                    break;
                case "--gen-key":
                    genKey = true;
                    break;
                case "--help":
                case "-h":
                    usage();
                    return;
                default:
                    fail("Unknown argument: " + arg);
            }
        }

        if (genKey) {
            generateKey(out);
            return;
        }

        if (device == null || device.isBlank()) {
            fail("--device is required. Copy it from the app's activation screen.");
        }
        String normalizedDevice = device.replace("-", "").replace(" ", "").trim().toUpperCase();
        if (!normalizedDevice.matches("[0-9A-F]{6,24}")) {
            fail("Device id must be 6-24 hex characters (dashes are allowed). Got: " + device);
        }
        if (days < 0) {
            fail("--days cannot be negative");
        }
        if (role.isBlank()) {
            role = "all";
        }

        long issuedAt = System.currentTimeMillis();
        long expiresAt = expires != null
            ? expires
            : (days == 0 ? 0L : issuedAt + days * DAY_MS);
        String id = UUID.randomUUID().toString();

        String payload = "{"
            + "\"v\":1,"
            + "\"d\":\"" + escape(normalizedDevice) + "\","
            + "\"r\":\"" + escape(role) + "\","
            + "\"n\":\"" + escape(name) + "\","
            + "\"i\":" + issuedAt + ","
            + "\"x\":" + expiresAt + ","
            + "\"k\":\"" + escape(id) + "\""
            + "}";

        String payloadB64 = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        String signed = PREFIX + "." + payloadB64;

        PrivateKey privateKey = loadPrivateKey(keyFile);
        Signature signer = Signature.getInstance("SHA256withECDSA");
        signer.initSign(privateKey);
        signer.update(signed.getBytes(StandardCharsets.UTF_8));
        byte[] signature = signer.sign();
        String signatureB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(signature);

        String license = signed + "." + signatureB64;
        System.out.println(license);
        System.err.println("Device: " + normalizedDevice);
        System.err.println("Expires: " + (expiresAt == 0L
            ? "never"
            : Instant.ofEpochMilli(expiresAt)));
        System.err.println("Name: " + (name.isBlank() ? "(none)" : name));
    }

    private static void generateKey(String outPath) throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"), new SecureRandom());
        KeyPair keyPair = generator.generateKeyPair();

        Path privatePath = Paths.get(outPath);
        Files.write(privatePath, pem("PRIVATE KEY", keyPair.getPrivate().getEncoded()).getBytes(StandardCharsets.UTF_8));
        Path publicPath = privatePath.resolveSibling("license-public.pem");
        Files.write(publicPath, pem("PUBLIC KEY", keyPair.getPublic().getEncoded()).getBytes(StandardCharsets.UTF_8));

        String publicDerB64 = Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
        System.err.println("Private key written to: " + privatePath.toAbsolutePath());
        System.err.println("Public key written to:  " + publicPath.toAbsolutePath());
        System.err.println("Embed this in LicenseCrypto.PUBLIC_KEY_B64:");
        System.out.println(publicDerB64);
    }

    private static PrivateKey loadPrivateKey(String keyFile) throws Exception {
        String pem;
        if (keyFile != null && !keyFile.isBlank()) {
            pem = Files.readString(Paths.get(keyFile), StandardCharsets.UTF_8);
        } else {
            pem = System.getenv("LICENSE_PRIVATE_KEY");
            if (pem == null || pem.isBlank()) {
                String alt = System.getenv("AMZ_LICENSE_PRIVATE_KEY");
                if (alt != null && !alt.isBlank()) pem = alt;
            }
        }
        if (pem == null || pem.isBlank()) {
            fail("Private key not found. Use --key-file or set LICENSE_PRIVATE_KEY.");
        }
        String base64 = pem
            .replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replaceAll("\\s", "");
        byte[] der = Base64.getDecoder().decode(base64);
        return KeyFactory.getInstance("EC").generatePrivate(new PKCS8EncodedKeySpec(der));
    }

    private static String pem(String label, byte[] der) {
        String base64 = Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(der);
        return "-----BEGIN " + label + "-----\n" + base64 + "\n-----END " + label + "-----\n";
    }

    private static String next(String[] args, int index, String flag) {
        if (index >= args.length) fail("Missing value for " + flag);
        return args[index];
    }

    private static String escape(String value) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\': out.append("\\\\"); break;
                case '"': out.append("\\\""); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        out.append(String.format("\\u%04X", (int) c));
                    } else {
                        out.append(c);
                    }
            }
        }
        return out.toString();
    }

    private static void usage() {
        System.err.println("AmozeshYar license generator");
        System.err.println("  java LicenseGen.java --device <6-24hex> [--days N|--expires EPOCH_MS] [--name TEXT] [--role all] [--key-file path]");
        System.err.println("  java LicenseGen.java --gen-key [--out license-private.pem]");
        System.err.println("  --days 0 means a permanent license.");
    }

    private static void fail(String message) {
        System.err.println("ERROR: " + message);
        System.exit(1);
    }
}
