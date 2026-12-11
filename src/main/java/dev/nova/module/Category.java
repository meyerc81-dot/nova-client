package dev.nova.module;

public enum Category {
    VISUALS("Visuals"), HUD("HUD"), PLAYER("Player"), WORLD("World");
    public final String label;
    Category(String l) { label = l; }
}
