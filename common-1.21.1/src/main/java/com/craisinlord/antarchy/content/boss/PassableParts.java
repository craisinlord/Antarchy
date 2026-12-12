package com.craisinlord.antarchy.content.boss;

public interface PassableParts {
    static boolean passable(Object owner) {
        return owner instanceof PassableParts;
    }
}
