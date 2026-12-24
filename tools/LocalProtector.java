package tools;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipEntry;

/**
 * Упаковка PrismJail в protected-jar (как PrismBattlePass).
 *
 * Usage:
 * java tools.LocalProtector --input PrismJail.jar --output PrismJail-protected.jar --seed-phrase "phrase"
 */
public final class LocalProtector {
    private static final String MAIN_CLASS = "dev/prismstudio/prismjail/PrismJail.class";
    private static final String LOADER_CLASS = "dev/prismstudio/prismjail/LocalCoreLoader.class";
    private static final String LOADER_INNER_CLASS = "dev/prismstudio/prismjail/LocalCoreLoader$CoreClassLoader.class";

    private LocalProtector() {
    }

    public static void main(String[] args) throws Exception {
        Path input = null;
        Path output = null;
        String phrase = null;
        for (int i = 0; i < args.length; i++) {
            if ("--input".equals(args[i]) && i + 1 < args.length) {
                input = Path.of(args[++i]);
            } else if ("--output".equals(args[i]) && i + 1 < args.length) {
                output = Path.of(args[++i]);
            } else if ("--seed-phrase".equals(args[i]) && i + 1 < args.length) {
                phrase = args[++i];
            }
        }
        if (input == null || output == null || phrase == null || phrase.trim().isEmpty()) {
            System.out.println("Usage: java tools.LocalProtector --input PrismJail.jar --output PrismJail-protected.jar --seed-phrase \"phrase\"");
            return;
        }
        new LocalProtector().protect(input, output, phrase);
    }

    private void protect(Path input, Path output, String phrase) throws Exception {
        Map<String, byte[]> inputEntries = readEntries(input);
        Map<String, byte[]> outputEntries = new LinkedHashMap<>();
        Map<String, byte[]> coreEntries = new LinkedHashMap<>();

        for (Map.Entry<String, byte[]> entry : inputEntries.entrySet()) {
            String name = entry.getKey();
            if (name.endsWith(".class")
                    && !MAIN_CLASS.equals(name)
                    && !LOADER_CLASS.equals(name)
                    && !LOADER_INNER_CLASS.equals(name)) {
                coreEntries.put(name, entry.getValue());
            } else {
                outputEntries.put(name, entry.getValue());
            }
        }

        byte[] coreJar = createJar(coreEntries);
        String coreHash = sha256Hex(coreJar);
        byte[] salt = randomBytes(16);
        outputEntries.put("core.bin", encrypt(coreJar, phrase, "PrismJail", coreHash, salt));
        outputEntries.put("prismjail-core.properties", properties(coreHash, salt, phrase));
        writeJar(output, outputEntries);
        System.out.println("PrismJail local protection finished");
        System.out.println("Input: " + input);
        System.out.println("Output: " + output);
        System.out.println("Core classes encrypted: " + coreEntries.size());
        System.out.println("Core size: " + coreJar.length + " bytes");
    }

    private Map<String, byte[]> readEntries(Path input) throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        try (JarFile jar = new JarFile(input.toFile())) {
            Enumeration<JarEntry> enumeration = jar.entries();
            while (enumeration.hasMoreElements()) {
                JarEntry entry = enumeration.nextElement();
                if (!entry.isDirectory()) {
                    try (InputStream stream = jar.getInputStream(entry)) {
                        entries.put(entry.getName(), readAll(stream));
                    }
                }
            }
        }
        return entries;
    }

    private byte[] properties(String coreHash, byte[] salt, String phrase) throws IOException {
        Properties properties = new Properties();
        String saltHex = hex(salt);
        properties.setProperty("plugin-id", "PrismJail");
        properties.setProperty("core-class", "dev.prismstudio.prismjail.PrismJailCore");
        properties.setProperty("core-resource", "core.bin");
        properties.setProperty("core-hash", coreHash);
        properties.setProperty("salt", saltHex);
        properties.setProperty("key-data", hiddenPhrase(phrase, saltHex));
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        properties.store(output, "PrismJail local core");
        return output.toByteArray();
    }

    private byte[] createJar(Map<String, byte[]> entries) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (JarOutputStream jar = new JarOutputStream(output)) {
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                ZipEntry zipEntry = new ZipEntry(entry.getKey());
                zipEntry.setTime(0L);
                jar.putNextEntry(zipEntry);
                jar.write(entry.getValue());
                jar.closeEntry();
            }
        }
        return output.toByteArray();
    }

    private byte[] encrypt(byte[] data, String phrase, String pluginId, String coreHash, byte[] salt) throws Exception {
        byte[] iv = randomBytes(12);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key(phrase, pluginId, coreHash, salt), "AES"),
                new GCMParameterSpec(128, iv));
        byte[] encrypted = cipher.doFinal(data);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        output.write(iv);
        output.write(encrypted);
        return output.toByteArray();
    }

    private byte[] key(String phrase, String pluginId, String coreHash, byte[] salt) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        digest.update("PrismJail local core".getBytes(StandardCharsets.UTF_8));
        digest.update(phrase.getBytes(StandardCharsets.UTF_8));
        digest.update(pluginId.getBytes(StandardCharsets.UTF_8));
        digest.update(coreHash.getBytes(StandardCharsets.UTF_8));
        digest.update(salt);
        return digest.digest();
    }

    private String hiddenPhrase(String phrase, String salt) {
        byte[] data = phrase.getBytes(StandardCharsets.UTF_8);
        byte[] mask = mask(salt);
        byte[] encoded = new byte[data.length];
        for (int i = 0; i < data.length; i++) {
            encoded[i] = (byte) (data[i] ^ mask[i % mask.length]);
        }
        return hex(encoded);
    }

    private byte[] mask(String salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update("PrismJail local hidden key".getBytes(StandardCharsets.UTF_8));
            digest.update((salt == null ? "" : salt).getBytes(StandardCharsets.UTF_8));
            return digest.digest();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private byte[] randomBytes(int length) {
        byte[] bytes = new byte[length];
        new SecureRandom().nextBytes(bytes);
        return bytes;
    }

    private byte[] readAll(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = input.read(buffer)) != -1) {
            output.write(buffer, 0, read);
        }
        return output.toByteArray();
    }

    private String sha256Hex(byte[] bytes) throws Exception {
        return hex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private String hex(byte[] bytes) {
        char[] chars = new char[bytes.length * 2];
        char[] alphabet = "0123456789abcdef".toCharArray();
        for (int i = 0; i < bytes.length; i++) {
            int value = bytes[i] & 0xff;
            chars[i * 2] = alphabet[value >>> 4];
            chars[i * 2 + 1] = alphabet[value & 0x0f];
        }
        return new String(chars);
    }

    private void writeJar(Path output, Map<String, byte[]> entries) throws IOException {
        Path parent = output.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (JarOutputStream jar = new JarOutputStream(Files.newOutputStream(output))) {
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                ZipEntry zipEntry = new ZipEntry(entry.getKey());
                zipEntry.setTime(0L);
                jar.putNextEntry(zipEntry);
                jar.write(entry.getValue());
                jar.closeEntry();
            }
        }
    }
}
