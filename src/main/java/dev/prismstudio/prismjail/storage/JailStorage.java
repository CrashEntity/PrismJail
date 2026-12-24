package dev.prismstudio.prismjail.storage;

import dev.prismstudio.prismjail.jail.JailEntry;

import java.util.List;
import java.util.UUID;

public interface JailStorage {
    void open();

    void close();

    void save(JailEntry entry);

    void delete(UUID uuid);

    JailEntry get(UUID uuid);

    JailEntry getByName(String name);

    List<JailEntry> all();
}
