package com.feudalrealms.territory;

/** A planned settlement site. Pure data: position, type and a seed for its layout. */
public record Settlement(Kind kind, int x, int z, int rank, long hash) {
    public enum Kind {
        VILLAGE("Village"), TOWN("Town"), CASTLE("Castle"), CASTLE_TOWN("Castle town");

        public final String label;

        Kind(String label) {
            this.label = label;
        }
    }
}
