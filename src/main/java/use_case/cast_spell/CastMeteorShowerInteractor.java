package use_case.cast_spell;

import entity.MeteorShower;
import entity.MeteorShowerSettings;
import entity.Spell;
import java.util.Objects;

/**
 * Accepts one fixed-position shower, leaving every impact to the scheduled updater.
 *
 * <p>Only one shower may fall at a time: a cast while one is still falling is refused, so
 * Meteor Shower stays a single big play rather than something to stack.
 */
public final class CastMeteorShowerInteractor implements CastSpellInputBoundary {
    private final CastMeteorShowerDataAccessInterface dataAccess;
    private final CastSpellOutputBoundary presenter;
    private final Spell spell;
    private final MeteorShowerSettings settings;
    private long nextId;

    /**
     * Receives the shared session, existing feedback port and immutable spell definition.
     *
     * @param dataAccess player access and shower insertion only
     * @param presenter existing casting success/failure output
     * @param spell identity registered by the existing dispatcher
     * @param settings immutable schedule and gameplay limits
     * @throws NullPointerException if a collaborator is null
     */
    public CastMeteorShowerInteractor(CastMeteorShowerDataAccessInterface dataAccess,
                                     CastSpellOutputBoundary presenter, Spell spell,
                                     MeteorShowerSettings settings) {
        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.presenter = Objects.requireNonNull(presenter);
        this.spell = Objects.requireNonNull(spell);
        this.settings = Objects.requireNonNull(settings);
    }

    /** {@inheritDoc} */
    @Override
    public void execute(CastSpellInputData inputData) {
        Objects.requireNonNull(inputData);
        if (!spell.getId().equals(inputData.getSpellId())) {
            presenter.prepareFailView("That spell is unavailable.");
            return;
        }
        double centerX = inputData.getTargetWorldX();
        double centerY = inputData.getTargetWorldY();
        if (!Double.isFinite(centerX) || !Double.isFinite(centerY)) {
            presenter.prepareFailView("Choose a finite aim point.");
            return;
        }
        if (!dataAccess.getPlayer().isAlive()) {
            presenter.prepareFailView("You cannot cast while defeated.");
            return;
        }
        if (dataAccess.hasActiveMeteorShower()) {
            presenter.prepareFailView("A meteor shower is already falling.");
            return;
        }
        dataAccess.addMeteorShower(new MeteorShower(nextId, centerX, centerY, settings));
        nextId++;
        presenter.prepareSuccessView(new CastSpellOutputData(spell.getId(), spell.getName()));
    }
}
