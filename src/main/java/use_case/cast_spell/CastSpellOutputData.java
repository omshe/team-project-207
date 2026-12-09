package use_case.cast_spell;

import java.util.List;

/**
 * An immutable accepted cast, with optional immediate world-path events.
 */
public final class CastSpellOutputData {
    private final String spellId;
    private final String spellName;
    private final List<SpellPathOutputData> paths;

    /**
     * Creates a successful launch result.
     *
     * @param spellId the launched spell's identifier
     * @param spellName the launched spell's display name
     */
    public CastSpellOutputData(String spellId, String spellName) {
        this(spellId, spellName, List.of());
    }

    /**
     * Describes an accepted cast without retaining gameplay entities.
     *
     * @param spellId the accepted spell's identity
     * @param spellName the display name
     * @param paths new path events produced by this cast only
     * @throws NullPointerException if the path list or an element is null
     */
    public CastSpellOutputData(String spellId, String spellName,
                               List<SpellPathOutputData> paths) {
        this.spellId = spellId;
        this.spellName = spellName;
        this.paths = List.copyOf(paths);
    }

    /**
     * Returns the launched spell's identifier.
     *
     * @return the spell's identifier
     */
    public String getSpellId() {
        return spellId;
    }

    /**
     * Returns the launched spell's display name.
     *
     * @return the spell's display name
     */
    public String getSpellName() {
        return spellName;
    }

    /**
     * Returns new immediate path events, empty for an ordinary projectile launch.
     *
     * @return the immutable events to publish once
     */
    public List<SpellPathOutputData> getPaths() {
        return paths;
    }
}
