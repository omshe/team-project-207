package interface_adapter.run;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import org.junit.jupiter.api.Test;

/** Checks admission, exit coalescing, and defeat events with a deterministic serial executor. */
class RunTaskQueueTest {
    private final Queue<Runnable> scheduled = new ArrayDeque<>();
    private final List<String> events = new ArrayList<>();
    private final List<Boolean> activity = new ArrayList<>();
    private final RunTaskQueue tasks = new RunTaskQueue(command -> scheduled.add(command),
            busy -> activity.add(busy));

    @Test
    void duplicateMenuClicksDoNotQueueAnotherStart() {
        tasks.submitMenu(() -> events.add("start"));
        tasks.submitMenu(() -> events.add("duplicate"));
        scheduled.remove().run();

        assertEquals(List.of("start"), events);
        assertEquals(List.of(true, false), activity);
    }

    @Test
    void exitWaitsForCurrentWorkAndRepeatedCloseEventsShareTheAttempt() {
        tasks.submitMenu(() -> events.add("load"));
        tasks.submitExit(() -> events.add("exit"));
        tasks.submitExit(() -> events.add("duplicate exit"));
        scheduled.remove().run();
        scheduled.remove().run();

        assertEquals(List.of("load", "exit"), events);
        assertEquals(List.of(true, true, true, false), activity);
        tasks.submitExit(() -> events.add("retry"));
        scheduled.remove().run();
        assertEquals(List.of("load", "exit", "retry"), events);
    }

    @Test
    void defeatDuringActivationIsNotDroppedAndFinishesBeforeQueuedExit() {
        tasks.submitMenu(() -> {
            events.add("start");
            tasks.submitEvent(() -> events.add("defeat"));
        });
        scheduled.remove().run();
        tasks.submitExit(() -> events.add("exit"));
        scheduled.remove().run();
        scheduled.remove().run();

        assertEquals(List.of("start", "defeat", "exit"), events);
        assertEquals(Boolean.FALSE, activity.get(activity.size() - 1));
    }
}
