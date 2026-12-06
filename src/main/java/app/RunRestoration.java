package app;

import entity.RunProgress;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import use_case.load_run.LoadRunException;
import use_case.load_run.RunRestorationInterface;

/** Stages a complete fresh run before the application replaces its active gameplay surface. */
final class RunRestoration implements RunRestorationInterface {
    private final Function<RunProgress, RunConfiguration> factory;
    private RunConfiguration preparedRun;

    RunRestoration(Function<RunProgress, RunConfiguration> factory) {
        this.factory = Objects.requireNonNull(factory);
    }

    @Override
    public void prepare(RunProgress progress) throws LoadRunException {
        preparedRun = null;
        try {
            preparedRun = factory.apply(progress);
        } catch (IllegalArgumentException | IllegalStateException error) {
            throw new LoadRunException("The saved run could not be prepared: "
                    + error.getMessage(), error);
        }
    }

    Optional<RunConfiguration> getPreparedRun() {
        return Optional.ofNullable(preparedRun);
    }
}
