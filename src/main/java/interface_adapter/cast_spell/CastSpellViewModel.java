package interface_adapter.cast_spell;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;

/**
 * Stores flight snapshots, casting feedback, and unconsumed impact and path events.
 * The game-loop thread publishes; one rendering consumer per event family drains its queue.
 */
public final class CastSpellViewModel {
    /** Property name used for snapshot notifications. */
    public static final String STATE_PROPERTY = "state";

    private final PropertyChangeSupport changeSupport = new PropertyChangeSupport(this);
    private final List<ProjectileImpactDisplayData> pendingImpacts = new ArrayList<>();
    private final List<SpellPathDisplayData> pendingPaths = new ArrayList<>();
    private final List<MeteorImpactDisplayData> pendingMeteorImpacts = new ArrayList<>();
    private CastSpellState state = CastSpellState.empty();

    /**
     * Returns the latest immutable snapshot without consuming any impacts.
     *
     * @return the latest snapshot
     */
    public synchronized CastSpellState getState() {
        return state;
    }

    /**
     * Replaces feedback while preserving flight state and queued impacts. The message is
     * stamped with the current projectile tick, so the view can fade it out after a while.
     * Call only on the game-loop thread.
     *
     * @param message the new player-facing message, or an empty string to clear it
     * @throws NullPointerException if message is null
     */
    public void setStatusMessage(String message) {
        presentCast(message, List.of());
    }

    /**
     * Atomically appends new paths and publishes feedback without losing projectile state.
     * The message is stamped with the current projectile tick, as in
     * {@link #setStatusMessage(String)}.
     *
     * @param message casting feedback, or an empty string for none
     * @param paths new path events from this cast only
     * @throws NullPointerException if a value or list element is null
     */
    public void presentCast(String message, List<SpellPathDisplayData> paths) {
        List<SpellPathDisplayData> newPaths = List.copyOf(paths);
        CastSpellState before;
        CastSpellState after;
        synchronized (this) {
            before = state;
            after = new CastSpellState(
                    before.getAnimationTick(), message, before.getProjectiles(),
                    before.getMeteorAnimationTick(), before.getMeteorShowers(),
                    before.getAnimationTick());
            pendingPaths.addAll(newPaths);
            state = after;
        }
        changeSupport.firePropertyChange(STATE_PROPERTY, before, after);
    }

    /**
     * Publishes flight state and appends this tick's new impacts, preserving feedback.
     * Call only on the game-loop thread, once for each simulation output.
     *
     * @param tick the completed projectile simulation tick
     * @param projectiles current projectile display values
     * @param impacts new impacts from this tick only
     * @throws NullPointerException if either list or one of its elements is null
     */
    public void updateProjectiles(long tick, List<ProjectileDisplayData> projectiles,
                                  List<ProjectileImpactDisplayData> impacts) {
        List<ProjectileImpactDisplayData> newImpacts = List.copyOf(impacts);
        CastSpellState before;
        CastSpellState after;
        synchronized (this) {
            before = state;
            after = new CastSpellState(tick, before.getStatusMessage(), projectiles,
                    before.getMeteorAnimationTick(), before.getMeteorShowers(),
                    before.getMessageTick());
            pendingImpacts.addAll(newImpacts);
            state = after;
        }
        changeSupport.firePropertyChange(STATE_PROPERTY, before, after);
    }

    /**
     * Atomically takes all queued impacts in presentation order and clears the queue.
     * Call from one rendering consumer, which retains each event for its animation.
     * Later calls return only impacts published since the previous drain.
     * Draining before reading flight state ensures that state is at least as recent
     * as the consumed impacts. Draining does not fire a change notification.
     *
     * @return an unmodifiable list of newly consumed impact events
     */
    public synchronized List<ProjectileImpactDisplayData> drainImpacts() {
        List<ProjectileImpactDisplayData> result = List.copyOf(pendingImpacts);
        pendingImpacts.clear();
        return result;
    }

    /**
     * Consumes pending paths once, independently of projectile impact events.
     * Drain before reading state; retain returned events on the single rendering thread.
     *
     * @return an immutable list in cast order, empty after a previous drain
     */
    public synchronized List<SpellPathDisplayData> drainPaths() {
        List<SpellPathDisplayData> result = List.copyOf(pendingPaths);
        pendingPaths.clear();
        return result;
    }

    /**
     * Publishes meteor state and appends new impacts without altering paths or projectiles.
     * Call once per meteor update on the game-loop thread.
     *
     * @param tick independent nonnegative meteor simulation tick
     * @param showers immutable-value snapshots of active showers
     * @param impacts newly resolved ground impacts only
     * @throws NullPointerException if a list or element is null
     * @throws IllegalArgumentException if tick is negative
     */
    public void updateMeteorShowers(long tick, List<MeteorShowerDisplayData> showers,
                                   List<MeteorImpactDisplayData> impacts) {
        List<MeteorImpactDisplayData> newImpacts = List.copyOf(impacts);
        CastSpellState before;
        CastSpellState after;
        synchronized (this) {
            before = state;
            after = new CastSpellState(before.getAnimationTick(), before.getStatusMessage(),
                    before.getProjectiles(), tick, showers, before.getMessageTick());
            pendingMeteorImpacts.addAll(newImpacts);
            state = after;
        }
        changeSupport.firePropertyChange(STATE_PROPERTY, before, after);
    }

    /**
     * Consumes only new meteor impacts, independently of projectile impacts and Chain paths.
     * Drain before reading state and retain the values in the single meteor renderer.
     *
     * @return immutable meteor impact events in publication order
     */
    public synchronized List<MeteorImpactDisplayData> drainMeteorImpacts() {
        List<MeteorImpactDisplayData> result = List.copyOf(pendingMeteorImpacts);
        pendingMeteorImpacts.clear();
        return result;
    }

    /**
     * Registers a listener notified on the publishing game-loop thread.
     * A Swing listener must perform thread-safe work, such as requesting repaint.
     *
     * @param listener the observer to register
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        changeSupport.addPropertyChangeListener(listener);
    }

    /**
     * Unregisters a listener when its view is no longer in use.
     *
     * @param listener the observer to remove
     */
    public void removePropertyChangeListener(PropertyChangeListener listener) {
        changeSupport.removePropertyChangeListener(listener);
    }
}