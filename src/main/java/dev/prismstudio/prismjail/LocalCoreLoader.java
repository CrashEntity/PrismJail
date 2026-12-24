package dev.prismstudio.prismjail;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.jar.JarEntry;
import java.util.jar.JarInputStream;

/**
 * Загрузчик защищённого core (как PrismBattlePass).
 * Если core.bin нет — dev-режим: грузит {@link PrismJailCore} из classloader плагина.
 */
final class LocalCoreLoader {
    private static volatile ClassLoader coreClassLoader;

    private LocalCoreLoader() {
    }

    static Object enable(Class<?> anchor, PrismJail plugin) {
        try {
            plugin.saveDefaultConfig();
            String coreClassName = anchor.getName() + "Core";
            ClassLoader loader = resolveLoader(anchor, plugin);
            Object core = Class.forName(coreClassName, true, loader)
                    .getConstructor(plugin.getClass())
                    .newInstance(plugin);

            Class<?> accessClass = Class.forName("dev.prismstudio.prismjail.CoreAccess", true, loader);
            accessClass.getDeclaredMethod("attachBootCore", core.getClass()).invoke(null, core);
            try {
                core.getClass().getMethod("onEnable").invoke(core);
            } finally {
                accessClass.getDeclaredMethod("detachBootCore").invoke(null);
            }
            return core;
        } catch (Exception exception) {
            throw new IllegalStateException("PrismJail local protected core failed to start", exception);
        }
    }

    private static ClassLoader resolveLoader(Class<?> anchor, PrismJail plugin) throws Exception {
        InputStream coreStream = anchor.getClassLoader().getResourceAsStream("core.bin");
        if (coreStream == null) {
            // Dev / unprotected jar: все классы уже в classloader плагина.
            return anchor.getClassLoader();
        }
        coreStream.close();
        return loadProtected(anchor, plugin);
    }

    private static synchronized ClassLoader loadProtected(Class<?> anchor, PrismJail plugin) throws Exception {
        if (coreClassLoader != null) {
            return coreClassLoader;
        }
        Properties properties = properties(anchor);
        byte[] encrypted = readResource(anchor, properties.getProperty("core-resource", "core.bin"));
        String phrase = hiddenPhrase(properties);
        String pluginId = properties.getProperty("plugin-id", plugin.getDescription().getName());
        String coreHash = properties.getProperty("core-hash", "");
        byte[] salt = decodeHex(properties.getProperty("salt", ""));
        byte[] coreJar = decrypt(encrypted, phrase, pluginId, coreHash, salt);
        String actualHash = sha256Hex(coreJar);
        if (!coreHash.equals(actualHash)) {
            throw new IllegalStateException("core.bin integrity mismatch");
        }
        coreClassLoader = new CoreClassLoader(anchor.getClassLoader(), readCoreClasses(coreJar));
        return coreClassLoader;
    }

    private static Properties properties(Class<?> anchor) throws IOException {
        Properties properties = new Properties();
        try (InputStream input = anchor.getClassLoader().getResourceAsStream("prismjail-core.properties")) {
            if (input == null) {
                throw new IllegalStateException("prismjail-core.properties not found");
            }
            properties.load(input);
        }
        return properties;
    }

    private static byte[] readResource(Class<?> anchor, String resource) throws IOException {
        try (InputStream input = anchor.getClassLoader().getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException(resource + " not found");
            }
            return readAll(input);
        }
    }

    private static byte[] decrypt(byte[] data, String phrase, String pluginId, String coreHash, byte[] salt) throws Exception {
        byte[] iv = new byte[12];
        byte[] encrypted = new byte[data.length - iv.length];
        System.arraycopy(data, 0, iv, 0, iv.length);
        System.arraycopy(data, iv.length, encrypted, 0, encrypted.length);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key(phrase, pluginId, coreHash, salt), "AES"),
                new GCMParameterSpec(128, iv));
        return cipher.doFinal(encrypted);
    }

    private static byte[] key(String phrase, String pluginId, String coreHash, byte[] salt) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        digest.update("PrismJail local core".getBytes(StandardCharsets.UTF_8));
        digest.update((phrase == null ? "" : phrase).getBytes(StandardCharsets.UTF_8));
        digest.update((pluginId == null ? "" : pluginId).getBytes(StandardCharsets.UTF_8));
        digest.update((coreHash == null ? "" : coreHash).getBytes(StandardCharsets.UTF_8));
        digest.update(salt);
        return digest.digest();
    }

    private static String hiddenPhrase(Properties properties) {
        String encoded = properties.getProperty("key-data", "");
        String salt = properties.getProperty("salt", "");
        if (encoded.isEmpty()) {
            return "";
        }
        byte[] data = decodeHex(encoded);
        byte[] mask = mask(salt);
        byte[] phrase = new byte[data.length];
        for (int i = 0; i < data.length; i++) {
            phrase[i] = (byte) (data[i] ^ mask[i % mask.length]);
        }
        return new String(phrase, StandardCharsets.UTF_8);
    }

    private static byte[] mask(String salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update("PrismJail local hidden key".getBytes(StandardCharsets.UTF_8));
            digest.update((salt == null ? "" : salt).getBytes(StandardCharsets.UTF_8));
            return digest.digest();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static Map<String, byte[]> readCoreClasses(byte[] coreJar) throws IOException {
        Map<String, byte[]> classes = new HashMap<String, byte[]>();
        try (JarInputStream jar = new JarInputStream(new ByteArrayInputStream(coreJar))) {
            JarEntry entry;
            while ((entry = jar.getNextJarEntry()) != null) {
                if (!entry.isDirectory() && entry.getName().endsWith(".class")) {
                    String name = entry.getName()
                            .substring(0, entry.getName().length() - ".class".length())
                            .replace('/', '.');
                    classes.put(name, readAll(jar));
                }
            }
        }
        return classes;
    }

    private static byte[] readAll(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = input.read(buffer)) != -1) {
            output.write(buffer, 0, read);
        }
        return output.toByteArray();
    }

    private static String sha256Hex(byte[] bytes) throws Exception {
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(bytes);
        char[] chars = new char[hash.length * 2];
        char[] alphabet = "0123456789abcdef".toCharArray();
        for (int i = 0; i < hash.length; i++) {
            int value = hash[i] & 0xff;
            chars[i * 2] = alphabet[value >>> 4];
            chars[i * 2 + 1] = alphabet[value & 0x0f];
        }
        return new String(chars);
    }

    private static byte[] decodeHex(String text) {
        int length = text.length();
        byte[] output = new byte[length / 2];
        for (int i = 0; i < length; i += 2) {
            output[i / 2] = (byte) ((Character.digit(text.charAt(i), 16) << 4)
                    + Character.digit(text.charAt(i + 1), 16));
        }
        return output;
    }

    private static final class CoreClassLoader extends ClassLoader {
        private final Map<String, byte[]> classes;

        private CoreClassLoader(ClassLoader parent, Map<String, byte[]> classes) {
            super(parent);
            this.classes = classes;
        }

        @Override
        protected Class<?> findClass(String name) throws ClassNotFoundException {
            byte[] bytes = classes.get(name);
            if (bytes == null) {
                throw new ClassNotFoundException(name);
            }
            return defineClass(name, bytes, 0, bytes.length);
        }
    }
}
