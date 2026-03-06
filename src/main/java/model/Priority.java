package model;

public enum Priority {
    LOW, MEDIUM, HIGH;

    public int getSortOrder() {
        switch (this) {
            case HIGH:   return 1;
            case MEDIUM: return 2;
            case LOW:    return 3;
            default:     return 4;
        }
    }
}
