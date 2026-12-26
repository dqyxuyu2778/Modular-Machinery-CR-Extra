package dev.mmcrextra.integration.aura;

/** A live server-thread view. Never store the returned identity in a world cache or an async quote. */
interface AuraTap {
    AuraRequirement.Pool pool();
    Object chunk();
    float available();

    /** The backend must either take all the requested whole points or leave the balance unchanged. */
    boolean take(int amount);
    void refund(int amount);

    default int points() {
        float value = available();
        return value > 0 && Float.isFinite(value) ? (int) value : 0;
    }
}
