package com.craisinlord.antarchy.config;

public final class AntarchyConfigCatalog {
    public enum Section {
        MOBS,
        TOOLS,
        MISC
    }

    public enum ValueType {
        BOOLEAN,
        INTEGER,
        DOUBLE,
        FLOAT,
        STRING
    }

    private AntarchyConfigCatalog() {
    }
}
