package com.eventmgmt.model;

import jakarta.persistence.*;

/**
 * Key-value configuration entry stored in the database for runtime platform
 * settings (site title, open registration toggle, auto-approve flag, support email).
 */
@Entity
public class Setting {

    @Id
    @Column(name = "setting_key")
    private String key;

    @Column(name = "setting_value")
    private String value;

    public Setting() {}

    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }
    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }

    public Setting(String key, String value) { this.key = key; this.value = value; }
}
