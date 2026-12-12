package com.bradon.supermario;

/** Verifies the whole run progression path, which cannot be reached on a device easily. */
public class ProgressTest {
    private static int pass, fail;
    static void check(String n, boolean ok, String d){
        if (ok){ pass++; System.out.println("  PASS  "+n); }
        else { fail++; System.out.println("  FAIL  "+n+" -> "+d); }
    }
    public static void main(String[] a){
        System.out.println("=== run progression ===");
        GameProgress p = new GameProgress();
        p.restart();
        check("starts on stage 1", p.getStageIndex()==0 && "1-1".equals(p.getStageName()),
                p.getStageIndex()+" / "+p.getStageName());
        check("no stages cleared yet", p.getStagesCleared()==0, ""+p.getStagesCleared());
        check("run not complete at the start", !p.isRunComplete(), "complete");
        check("nothing happens before the flag", p.takeNextAction()==GameProgress.Action.NONE,
                "unexpected action");

        // Stage 1 -> 2
        p.reachGoal();
        check("flag claims the stage", p.isCurrentStageCleared(), "not cleared");
        check("first clear advances", p.takeNextAction()==GameProgress.Action.ADVANCE_STAGE, "wrong");
        check("now on stage 2", p.getStageIndex()==1 && "1-2".equals(p.getStageName()),
                p.getStageName());
        check("the claim is consumed once",
                p.takeNextAction()==GameProgress.Action.NONE, "fired twice");
        check("run still not complete", !p.isRunComplete(), "complete early");

        // Stage 2 -> 3
        p.reachGoal();
        check("second clear advances", p.takeNextAction()==GameProgress.Action.ADVANCE_STAGE, "wrong");
        check("now on stage 3", p.getStageIndex()==2 && "1-3".equals(p.getStageName()),
                p.getStageName());

        // Stage 3 -> victory
        p.reachGoal();
        check("final clear completes the run",
                p.takeNextAction()==GameProgress.Action.COMPLETE_RUN, "wrong");
        check("run reported complete", p.isRunComplete(), "not complete");
        check("all three stages counted", p.getStagesCleared()==3, ""+p.getStagesCleared());
        check("victory cannot fire twice",
                p.takeNextAction()==GameProgress.Action.NONE, "double victory");

        // Reaching the goal twice in one stage must not skip a stage.
        GameProgress q = new GameProgress();
        q.restart();
        q.reachGoal();
        q.reachGoal();
        q.takeNextAction();
        check("a double flag claim does not skip a stage",
                q.getStagesCleared()==1 && q.getStageIndex()==1, ""+q.getStageIndex());

        // A restart wipes the run.
        q.restart();
        check("restart returns to stage 1",
                q.getStageIndex()==0 && q.getStagesCleared()==0 && !q.isRunComplete()
                        && !q.isCurrentStageCleared(), "not reset");

        check("stage index is clamped for loading", q.stageToLoad()==0, ""+q.stageToLoad());

        System.out.println("\npassed="+pass+" failed="+fail);
        if (fail>0) throw new IllegalStateException("progression checks failed");
        System.out.println("PROGRESSION CHECKS PASSED");
    }
}
