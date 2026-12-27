package com.careerconnect.enums;

public enum Proficiency {
    BEGINNER(1),
    INTERMEDIATE(2),
    ADVANCED(3),
    EXPERT(4);

    private final int level;

    Proficiency(int level) {
        this.level = level;
    }

    public int getLevel() {
        return level;
    }

    public boolean meetsRequirement(Proficiency required) {
        if (required == null) {
            return true;
        }
        return this.level >= required.level;
    }
}
