package com.craisinlord.antarchy.content.entity.antzilla;

public enum AntzillaCharge {
    CLAWS,
    FEET,
    JAWS;

    int bit() {
        return 1 << this.ordinal();
    }

    public boolean in(int charges) {
        return (charges & this.bit()) != 0;
    }
}
