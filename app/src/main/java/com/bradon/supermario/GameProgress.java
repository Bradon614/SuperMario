package com.bradon.supermario;

/**
 * The rules of a single run: which stage is loaded, and when the run is won.
 *
 * <p>This is deliberately free of any rendering or Android dependency so the whole progression
 * path — clear a stage, advance, clear the last stage, win — can be tested headlessly. The view
 * owns the visuals and simply asks this class what happens next.</p>
 */
final class GameProgress {

    /** Number of stages in a complete run. */
    static final int STAGE_COUNT = LevelSet.COUNT;

    private int stageIndex;
    private int stagesCleared;
    /** True when the flag of the current stage has already been claimed. */
    private boolean currentStageCleared;
    private boolean runComplete;

    /** Starts a fresh run at stage 1. */
    void restart() {
        stageIndex = 0;
        stagesCleared = 0;
        currentStageCleared = false;
        runComplete = false;
    }

    /** Claims the current stage's flag. Ignored if it was already claimed. */
    void reachGoal() {
        if (!currentStageCleared && !runComplete) {
            currentStageCleared = true;
        }
    }

    /** @return true when the current stage's flag has been claimed */
    boolean isCurrentStageCleared() {
        return currentStageCleared;
    }

    /** @return the zero-based index of the stage being played */
    int getStageIndex() {
        return stageIndex;
    }

    /** @return the display name of the stage being played, such as "1-2" */
    String getStageName() {
        return LevelSet.NAMES[stageIndex];
    }

    /** @return how many stages have been completed in this run */
    int getStagesCleared() {
        return stagesCleared;
    }

    /** @return true once every stage has been completed */
    boolean isRunComplete() {
        return runComplete;
    }

    /**
     * Consumes the "stage finished" moment and reports what should happen next.
     *
     * <p>Call once, after the stage-clear animation, when {@link #isCurrentStageCleared()} is
     * true. It advances to the next stage or completes the run, and then clears the flag so the
     * transition cannot fire twice.</p>
     *
     * @return the action the view should take
     */
    Action takeNextAction() {
        if (runComplete || !currentStageCleared) {
            return Action.NONE;
        }
        currentStageCleared = false;
        stagesCleared++;
        if (stagesCleared >= STAGE_COUNT) {
            runComplete = true;
            return Action.COMPLETE_RUN;
        }
        stageIndex = stagesCleared;   // stages are cleared in order, so this is the next stage
        return Action.ADVANCE_STAGE;
    }

    /** @return the index of the stage the view should load, clamped into range */
    int stageToLoad() {
        if (stageIndex < 0) {
            return 0;
        }
        return stageIndex >= STAGE_COUNT ? STAGE_COUNT - 1 : stageIndex;
    }

    /** What the view should do after a stage has been cleared. */
    enum Action {
        /** Nothing to do. */
        NONE,
        /** Load the next stage, keeping score, lives and coins. */
        ADVANCE_STAGE,
        /** Every stage is done: show the victory screen. */
        COMPLETE_RUN
    }
}
