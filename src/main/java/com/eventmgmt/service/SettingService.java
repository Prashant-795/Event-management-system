package com.eventmgmt.service;

import com.eventmgmt.model.Setting;
import com.eventmgmt.repository.SettingRepository;
import org.springframework.stereotype.Service;

/**
 * Manages persisted application settings backed by {@link SettingRepository}.
 */
@Service
public class SettingService {

    private final SettingRepository repo;

    public SettingService(SettingRepository repo) {
        this.repo = repo;
    }

    /** Retrieves a string setting or returns {@code fallback} when unset. */
    public String get(String key, String fallback) {
        return repo.findById(key).map(Setting::getValue).orElse(fallback);
    }

    /** Retrieves a boolean setting parsed from persisted string configuration. */
    public boolean getBoolean(String key, boolean fallback) {
        return Boolean.parseBoolean(get(key, String.valueOf(fallback)));
    }

    /** Saves or updates a setting value. */
    public void set(String key, String value) {
        repo.save(new Setting(key, value));
    }

    /** Inserts a default setting only if no entry exists for {@code key}. */
    public void setDefault(String key, String value) {
        if (!repo.existsById(key)) {
            repo.save(new Setting(key, value));
        }
    }
}
