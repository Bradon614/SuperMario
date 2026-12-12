package com.bradon.supermario;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The game surface: owns the render/update thread, the level entities and all drawing.
 *
 * <p>Everything is drawn procedurally with {@link Canvas} primitives in a fixed logical
 * coordinate space of {@link #VIEW_WIDTH} x {@link #VIEW_HEIGHT} pixels. Surfaces of any
 * physical size are letterboxed into that space, which keeps the pixel-art look and the
 * gameplay framing identical on every device.</p>
 */
final class GameView extends SurfaceView implements SurfaceHolder.Callback {

    // ------------------------------------------------------------ game states --

    static final int STATE_MENU = 0;
    static final int STATE_PLAYING = 1;
    static final int STATE_GAME_OVER = 2;
    static final int STATE_LEVEL_CLEAR = 3;
    static final int STATE_PAUSED = 4;
    static final int STATE_VICTORY = 5;
    static final int STATE_CREDITS = 6;

    /** Highest score seen on this device, persisted across launches. */
    private static final String PREFS_NAME = "supermario";
    private static final String PREF_BEST_SCORE = "bestScore";

    /** Fixed simulation step. Physics constants are tuned for exactly this step. */
    private static final float FIXED_STEP = 1f / 60f;
    /** Guards against a long stall turning into a burst of catch-up updates. */
    private static final int MAX_STEPS_PER_FRAME = 5;

    // Logical viewport. The world is intentionally wider than it is tall.
    static final int VIEW_WIDTH = 320;
    static final int VIEW_HEIGHT = 240;

    /** Grid row the flag cloth hangs from, so it is drawn once per pole. */
    private static final int FIRST_FLAG_ROW = Level.FIRST_ROW;

    /** Camera viewport height, in logical pixels. */
    private static final int CAMERA_HEIGHT = Level.ROWS * Level.TILE_SIZE;
    private static final float GROUND_SURFACE_Y = Level.GROUND_ROW * Level.TILE_SIZE;
    private static final int STARTING_TIME = 300;


    // ------------------------------------------------------------------ paints --

    private final Paint fillPaint = new Paint();
    private final Paint textPaint = new Paint();
    private final Paint shadowPaint = new Paint();
    private final Paint buttonPaint = new Paint();
    private final Paint buttonBorderPaint = new Paint();
    private final Paint overlayPaint = new Paint();

    // ------------------------------------------------------------------- state --

    private GameThread thread;
    private final Matrix canvasMatrix = new Matrix();
    private final RectF hudPanelRect = new RectF();
    private final RectF uiRect = new RectF();
    private final ParticlePool particles = new ParticlePool();
    /** Remaining camera shake time and magnitude, in logical pixels. */
    private float shakeTimer;
    private float shakeMagnitude;
    private float shakeOffsetX;

    private int gameState = STATE_MENU;
    /** True while the activity is not visible; freezes the loop without showing a menu. */
    private boolean paused;
    /** True when the player explicitly paused, which draws the pause menu. */
    private boolean userPaused;
    private float stateTimer;
    private int timeLeft = STARTING_TIME;
    private float timeAccumulator;
    private long lastFrameNanos;
    private float stepAccumulator;

    private int bestScore;
    private boolean newBestScore;
    /** Index of the level currently loaded, into {@link LevelSet}. */
    private int levelIndex;
    /** Owns the run's progression rules so they can be tested without Android. */
    private final GameProgress progress = new GameProgress();
    /** Deaths seen so far, used to snap the camera back when the player respawns. */
    private int lastDeathCount;

    private Player player;
    private Camera camera;
    private final List<Goomba> goombas = new ArrayList<>();
    private final List<Coin> coins = new ArrayList<>();
    private final List<FloatingText> floatingTexts = new ArrayList<>();

    private boolean inputLeft;
    private boolean inputRight;
    private boolean inputJump;
    private boolean jumpReleased = true;
    private boolean restartRequested;

    private final Audio audio;

    GameView(Context context, Audio audio) {
        super(context);
        this.audio = audio;
        getHolder().addCallback(this);
        setFocusable(true);

        player = new Player(Player.startX(), Player.startY());
        camera = new Camera(VIEW_WIDTH);

        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setAntiAlias(false);

        textPaint.setAntiAlias(true);
        textPaint.setFakeBoldText(true);

        shadowPaint.setAntiAlias(false);
        shadowPaint.setFakeBoldText(true);
        shadowPaint.setColor(Palette.HUD_SHADOW);

        buttonPaint.setStyle(Paint.Style.FILL);
        buttonPaint.setColor(Palette.BUTTON);
        buttonPaint.setAntiAlias(true);

        buttonBorderPaint.setStyle(Paint.Style.STROKE);
        buttonBorderPaint.setStrokeWidth(2f);
        buttonBorderPaint.setColor(Palette.BUTTON_BORDER);
        buttonBorderPaint.setAntiAlias(true);

        overlayPaint.setColor(Palette.OVERLAY);

        bestScore = loadBestScore();
        // Load level 1 so the title screen shows a real level behind the menu.
        Level.bootstrap(LevelSet.create(0));
        buildEntities();
    }

    // ---------------------------------------------------------- persistence --

    private int loadBestScore() {
        try {
            return getContext()
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .getInt(PREF_BEST_SCORE, 0);
        } catch (RuntimeException e) {
            // Never let a storage problem stop the game from starting.
            return 0;
        }
    }

    private void persistBestScore() {
        try {
            getContext()
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putInt(PREF_BEST_SCORE, bestScore)
                    .apply();
        } catch (RuntimeException e) {
            // Ignore: an unwritable preference is not worth interrupting play for.
        }
    }

    /** Records the finished run against the persisted best score. */
    private void commitScore() {
        if (player.getScore() > bestScore) {
            bestScore = player.getScore();
            newBestScore = true;
            persistBestScore();
        }
    }

    // -------------------------------------------------------------- level setup --


    private void addGoomba(float tileX) {
        goombas.add(new Goomba(tileX * Level.TILE_SIZE, GROUND_SURFACE_Y));
    }

    private void addCoin(float tileX, float y) {
        coins.add(new Coin(tileX * Level.TILE_SIZE, y));
    }

    /** Rebuilds the entities of the active level from the authored layout. */
    private void buildEntities() {
        goombas.clear();
        coins.clear();
        floatingTexts.clear();

        for (int col : LevelSet.enemies(levelIndex)) {
            addGoomba(col);
        }

        // Coins are authored as (row, col) pairs in the layout.
        int[] placements = LevelSet.coins(levelIndex);
        for (int i = 0; i + 1 < placements.length; i += 2) {
            int row = placements[i];
            int col = placements[i + 1];
            addCoin(col + 0.3f, row * Level.TILE_SIZE + 3f);
        }
    }


    /** Loads a level by index and rebuilds its entities. Does not reset the player's score. */
    private void loadLevel(int index) {
        levelIndex = ((index % LevelSet.COUNT) + LevelSet.COUNT) % LevelSet.COUNT;
        Level.bootstrap(LevelSet.create(levelIndex));
        buildEntities();
        particles.clear();
        camera.reset();
    }

    /** Starts a brand new run at level 1, resetting score, lives and coins. */
    private void startNewGame() {
        progress.restart();
        loadLevel(progress.stageToLoad());
        player.reset();
        resetLevelState();
    }

    /** Advances to the next stage, keeping score, lives and coins. */
    private void advanceStage() {
        loadLevel(progress.stageToLoad());
        player.respawn();
        resetLevelState();
    }

    /** Re-arms the timer, inputs and state machine after a level (re)load. */
    private void resetLevelState() {
        audio.startMusic();
        timeLeft = STARTING_TIME;
        timeAccumulator = 0f;
        stateTimer = 0f;
        inputLeft = false;
        inputRight = false;
        inputJump = false;
        jumpReleased = true;
        lastDeathCount = player.getDeathCount();
        gameState = STATE_PLAYING;
    }

    // --------------------------------------------------------- lifecycle hooks --

    void pauseGame() {
        paused = true;
    }

    void resumeGame() {
        paused = false;
        lastFrameNanos = 0L;
        synchronized (this) {
            notifyAll();
        }
    }

    // ------------------------------------------------------------ surface glue --

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        thread = new GameThread(holder);
        thread.setRunning(true);
        thread.start();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        // Layout is handled per frame, so nothing to do here.
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        stopThread();
    }

    private void stopThread() {
        GameThread local = thread;
        if (local == null) {
            return;
        }
        local.setRunning(false);
        // Wake the thread if it is parked in the pause wait, so the join cannot block.
        synchronized (this) {
            notifyAll();
        }
        boolean retry = true;
        while (retry) {
            try {
                local.join();
                retry = false;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                retry = false;
            }
        }
        thread = null;
    }

    // ------------------------------------------------------------------ input --

    /** Geometry of the pause button, in logical pixels. */
    private static final float PAUSE_BTN_SIZE = 20f;
    private static final float PAUSE_BTN_MARGIN = 6f;

    /** Geometry of the mute button, sitting immediately left of the pause button. */
    private static float muteButtonX() {
        return VIEW_WIDTH - PAUSE_BTN_SIZE * 2f - PAUSE_BTN_MARGIN * 4f;
    }

    private boolean isMuteButtonHit(float logicalX, float logicalY) {
        float x = muteButtonX();
        return logicalX >= x && logicalX <= x + PAUSE_BTN_SIZE
                && logicalY >= PAUSE_BTN_MARGIN
                && logicalY <= PAUSE_BTN_MARGIN + PAUSE_BTN_SIZE;
    }

    /** @return true when the given logical point is inside the pause button */
    private boolean isPauseButtonHit(float logicalX, float logicalY) {
        return logicalX >= VIEW_WIDTH - PAUSE_BTN_SIZE - PAUSE_BTN_MARGIN
                && logicalX <= VIEW_WIDTH - PAUSE_BTN_MARGIN
                && logicalY >= PAUSE_BTN_MARGIN
                && logicalY <= PAUSE_BTN_MARGIN + PAUSE_BTN_SIZE;
    }

    /** Toggles the pause menu, only while a game is actually in progress or paused. */
    private void togglePause() {
        if (gameState == STATE_PLAYING) {
            gameState = STATE_PAUSED;
            userPaused = true;
            inputLeft = false;
            inputRight = false;
            inputJump = false;
            jumpReleased = true;
        } else if (gameState == STATE_PAUSED) {
            gameState = STATE_PLAYING;
            userPaused = false;
            stateTimer = 0f;
            lastFrameNanos = 0L;
            stepAccumulator = 0f;
        }
    }

    /**
     * Handles the hardware BACK button.
     *
     * @return true when the press was consumed by pausing or leaving the pause menu
     */
    boolean handleBackPressed() {
        if (gameState == STATE_PLAYING) {
            togglePause();
            return true;
        }
        if (gameState == STATE_PAUSED) {
            togglePause();
            return true;
        }
        if (gameState == STATE_CREDITS) {
            gameState = STATE_MENU;
            return true;
        }
        if (gameState == STATE_LEVEL_CLEAR) {
            return true; // Swallow stray presses during the clear animation.
        }
        return false; // Menu, game over and victory fall through and exit the activity.
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            int index = event.getActionIndex();
            handleTouchDown(event.getX(index), event.getY(index));
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            recomputeHeldZones(event);
            return true;
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) {
            if (action == MotionEvent.ACTION_UP) {
                inputLeft = false;
                inputRight = false;
                inputJump = false;
            } else {
                recomputeHeldZones(event);
            }
            return true;
        }
        if (action == MotionEvent.ACTION_CANCEL) {
            inputLeft = false;
            inputRight = false;
            inputJump = false;
            return true;
        }
        return super.onTouchEvent(event);
    }

    private void recomputeHeldZones(MotionEvent event) {
        boolean left = false;
        boolean right = false;
        boolean jump = false;
        for (int i = 0; i < event.getPointerCount(); i++) {
            float x = event.getX(i);
            float y = event.getY(i);
            int zone = zoneFor(x, y);
            if (zone == ZONE_LEFT) {
                left = true;
            } else if (zone == ZONE_RIGHT) {
                right = true;
            } else if (zone == ZONE_JUMP) {
                jump = true;
            }
        }
        inputLeft = left;
        inputRight = right;
        inputJump = jump;
    }

    private static final int ZONE_NONE = -1;
    private static final int ZONE_LEFT = 0;
    private static final int ZONE_RIGHT = 1;
    private static final int ZONE_JUMP = 2;
    private static final int ZONE_PAUSE = 3;
    private static final int ZONE_MUTE = 4;

    private int zoneFor(float x, float y) {
        float logicalX = toLogicalX(x);
        float logicalY = toLogicalY(y);

        // The HUD buttons win over everything else so they stay reachable.
        if (isPauseButtonHit(logicalX, logicalY)) {
            return ZONE_PAUSE;
        }
        if (isMuteButtonHit(logicalX, logicalY)) {
            return ZONE_MUTE;
        }

        // Jump button: a circle in the lower right corner.
        float jumpCx = VIEW_WIDTH - 42f;
        float jumpCy = VIEW_HEIGHT - 46f;
        float dx = logicalX - jumpCx;
        float dy = logicalY - jumpCy;
        if (dx * dx + dy * dy <= 30f * 30f) {
            return ZONE_JUMP;
        }

        if (logicalX < VIEW_WIDTH * 0.42f) {
            // Left half is split into a D-pad style pair.
            return logicalY > VIEW_HEIGHT * 0.35f ? (logicalX < VIEW_WIDTH * 0.21f ? ZONE_LEFT : ZONE_RIGHT) : ZONE_NONE;
        }
        if (logicalX > VIEW_WIDTH * 0.55f) {
            return ZONE_JUMP;
        }
        return ZONE_NONE;
    }

    private void handleTouchDown(float x, float y) {
        int zone = zoneFor(x, y);

        if (gameState == STATE_MENU) {
            // The lower band of the title screen opens the controls / credits panel.
            if (toLogicalY(y) > VIEW_HEIGHT * 0.72f) {
                gameState = STATE_CREDITS;
                stateTimer = 0f;
            } else {
                startNewGame();
            }
            return;
        }
        if (gameState == STATE_CREDITS) {
            gameState = STATE_MENU;
            stateTimer = 0f;
            return;
        }
        if (gameState == STATE_GAME_OVER || gameState == STATE_VICTORY) {
            if (stateTimer > 0.4f) {
                restartRequested = true;
            }
            return;
        }

        // Pause / resume button, and tapping the pause overlay to dismiss it.
        if (zone == ZONE_PAUSE) {
            togglePause();
            return;
        }
        if (zone == ZONE_MUTE) {
            audio.toggleMute();
            return;
        }
        if (gameState == STATE_PAUSED) {
            // Lower half of the pause overlay opens the controls / credits panel.
            if (toLogicalY(y) > VIEW_HEIGHT * 0.62f) {
                gameState = STATE_CREDITS;
                stateTimer = 0f;
            }
            return;
        }
        if (gameState != STATE_PLAYING) {
            return;
        }

        if (zone == ZONE_LEFT) {
            inputLeft = true;
            inputRight = false;
        } else if (zone == ZONE_RIGHT) {
            inputRight = true;
            inputLeft = false;
        } else if (zone == ZONE_JUMP) {
            inputJump = true;
        }
    }

    /**
     * Converts device pixels to the logical coordinate space, undoing the letterbox transform.
     */
    private float toLogicalX(float deviceX) {
        float scale = currentScale();
        return (deviceX - currentOffsetX()) / scale;
    }

    private float toLogicalY(float deviceY) {
        float scale = currentScale();
        return (deviceY - currentOffsetY()) / scale;
    }

    private float currentScale() {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return 1f;
        }
        return Math.min(width / (float) VIEW_WIDTH, height / (float) VIEW_HEIGHT);
    }

    private float currentOffsetX() {
        return (getWidth() - VIEW_WIDTH * currentScale()) / 2f;
    }

    private float currentOffsetY() {
        return (getHeight() - VIEW_HEIGHT * currentScale()) / 2f;
    }

    // ----------------------------------------------------------------- update --

    /**
     * Advances the simulation with a fixed timestep.
     *
     * <p>Physics is integrated in fixed 1/60 s steps rather than by the raw frame delta, so the
     * feel of the game is identical on 60 Hz and 120 Hz displays. Rendering still happens once
     * per frame.</p>
     */
    private void stepSimulation(float frameDeltaSeconds) {
        if (restartRequested) {
            restartRequested = false;
            startNewGame();
            return;
        }

        float delta = frameDeltaSeconds;
        if (delta > MAX_STEPS_PER_FRAME * FIXED_STEP) {
            // After a long stall (debugger, GC pause) drop the backlog instead of fast-forwarding.
            delta = MAX_STEPS_PER_FRAME * FIXED_STEP;
        }
        stepAccumulator += delta;

        int steps = 0;
        while (stepAccumulator >= FIXED_STEP && steps < MAX_STEPS_PER_FRAME) {
            stepAccumulator -= FIXED_STEP;
            steps++;
            updateWorld(FIXED_STEP);
        }
        if (steps == MAX_STEPS_PER_FRAME) {
            stepAccumulator = 0f;
        }
    }

    private void updateWorld(float deltaSeconds) {
        switch (gameState) {
            case STATE_MENU:
            case STATE_GAME_OVER:
            case STATE_VICTORY:
            case STATE_PAUSED:
            case STATE_CREDITS:
                stateTimer += deltaSeconds;
                return;
            case STATE_LEVEL_CLEAR:
                stateTimer += deltaSeconds;
                player.addScore((int) (deltaSeconds * 250f));
                if (stateTimer > 2.5f) {
                    switch (progress.takeNextAction()) {
                        case ADVANCE_STAGE:
                            advanceStage();
                            break;
                        case COMPLETE_RUN:
                            commitScore();
                            gameState = STATE_VICTORY;
                            stateTimer = 0f;
                            audio.stopMusic();
                            audio.play(Audio.VICTORY);
                            break;
                        case NONE:
                        default:
                            break;
                    }
                }
                return;
            default:
                break;
        }

        // -------------------------------------------------------- playing --
        // Jump uses an edge trigger: it fires only on the transition from released to held,
        // and the released edge is the only thing that re-arms it.
        if (inputJump) {
            if (jumpReleased && player.tryJump()) {
                jumpReleased = false;
                audio.play(Audio.JUMP);
            }
        } else {
            jumpReleased = true;
            player.releaseJump();
        }

        boolean wasAirborne = !player.isOnGround();
        float fallSpeed = player.getVelocityY();
        player.update(deltaSeconds, inputLeft, inputRight, inputJump);
        if (wasAirborne && player.isOnGround() && fallSpeed > 4f) {
            particles.landDust(player.getCenterX(), player.getBottom());
        }

        // The player respawns at the start of the stage on death, so the camera must snap
        // back with them instead of being left behind.
        if (player.getDeathCount() != lastDeathCount) {
            lastDeathCount = player.getDeathCount();
            camera.reset();
        }

        if (player.getLives() <= 0) {
            onGameOver();
            return;
        }

        checkBlockHits();
        updateEnemies(deltaSeconds);
        updateCoins(deltaSeconds);
        checkFlag();
        updateTimer(deltaSeconds);
        camera.follow(player.getCenterX());
    }

    private void updateTimer(float deltaSeconds) {
        timeAccumulator += deltaSeconds;
        while (timeAccumulator >= 1f) {
            timeAccumulator -= 1f;
            timeLeft--;
            if (timeLeft <= 0) {
                timeLeft = 0;
                // Running out of time costs a life and restarts the stage timer.
                player.loseLife();
                lastDeathCount = player.getDeathCount();
                player.teleport(Player.startX(), Player.startY());
                camera.reset();
                timeLeft = STARTING_TIME;
                if (player.getLives() <= 0) {
                    commitScore();
                    gameState = STATE_GAME_OVER;
                    stateTimer = 0f;
                }
                return;
            }
        }
    }

    /** Awards a coin when the player head-butts a question block from below. */
    private void checkBlockHits() {
        if (player.getVelocityY() >= 0f) {
            return; // Only trigger while rising into the block.
        }

        float top = player.getY();
        float left = player.getX();
        float right = left + Player.WIDTH;

        int row = (int) Math.floor((top - 1f) / Level.TILE_SIZE);
        int c0 = (int) Math.floor(left / Level.TILE_SIZE);
        int c1 = (int) Math.floor((right - 0.01f) / Level.TILE_SIZE);

        for (int col = c0; col <= c1; col++) {
            if (Level.tileAt(col, row) == Level.T_QUESTION) {
                Level.setTile(col, row, Level.T_USED);
                player.collectCoin();
                particles.blockBurst(col * Level.TILE_SIZE + 8f, row * Level.TILE_SIZE + 14f);
                addShake(0.14f, 1.2f);
                audio.play(Audio.BUMP);
                floatingTexts.add(new FloatingText(
                        "+200", col * Level.TILE_SIZE + 2f, row * Level.TILE_SIZE - 6f));
            }
        }
    }

    private void updateEnemies(float deltaSeconds) {
        Iterator<Goomba> iterator = goombas.iterator();
        while (iterator.hasNext()) {
            Goomba goomba = iterator.next();
            goomba.update(deltaSeconds, player);
            if (goomba.consumeStomped()) {
                particles.stompBurst(goomba.getX() + 7f, goomba.getY() + 12f);
                addShake(0.12f, 1.6f);
                audio.play(Audio.STOMP);
            }
            if (player.consumeHurt()) {
                particles.hurtBurst(player.getCenterX(), player.getY() + 6f);
                addShake(0.30f, 3.0f);
                audio.play(Audio.HURT);
            }
            if (goomba.isAlive() && goomba.getX() < camera.getX() - 64f) {
                // Enemies far behind the camera are removed to keep the loop cheap.
                iterator.remove();
                continue;
            }
            if (!goomba.isAlive()) {
                iterator.remove();
            }
        }

        if (player.getLives() <= 0) {
            onGameOver();
        }
    }

    /** Ends the run: records the score, stops the music and plays the game over jingle. */
    private void onGameOver() {
        commitScore();
        gameState = STATE_GAME_OVER;
        stateTimer = 0f;
        audio.stopMusic();
        audio.play(Audio.GAME_OVER);
    }

    private void updateCoins(float deltaSeconds) {
        Iterator<Coin> iterator = coins.iterator();
        while (iterator.hasNext()) {
            Coin coin = iterator.next();
            coin.update(deltaSeconds, player);
            if (coin.isCollected()) {
                floatingTexts.add(new FloatingText("+200", coin.getX() - 4f, coin.getY() - 4f));
                particles.coinBurst(coin.getX() + 6f, coin.getY() + 6f);
                audio.play(Audio.COIN);
                iterator.remove();
            }
        }
    }

    private void checkFlag() {
        float left = player.getX();
        float right = left + Player.WIDTH;
        float top = player.getY();
        float bottom = top + Player.HEIGHT;

        int c0 = (int) Math.floor(left / Level.TILE_SIZE);
        int c1 = (int) Math.floor((right - 0.01f) / Level.TILE_SIZE);
        int r0 = (int) Math.floor(top / Level.TILE_SIZE);
        int r1 = (int) Math.floor((bottom - 0.01f) / Level.TILE_SIZE);

        for (int r = r0; r <= r1; r++) {
            for (int c = c0; c <= c1; c++) {
                if (Level.tileAt(c, r) == Level.T_FLAG) {
                    progress.reachGoal();
                    gameState = STATE_LEVEL_CLEAR;
                    stateTimer = 0f;
                    player.addScore(1000 + timeLeft * 10);
                    particles.victoryBurst(player.getCenterX(), player.getY() + 4f);
                    audio.stopMusic();
                    audio.play(Audio.LEVEL_CLEAR);
                    return;
                }
            }
        }
    }

    private void updateFloatingTexts(float deltaSeconds) {
        Iterator<FloatingText> iterator = floatingTexts.iterator();
        while (iterator.hasNext()) {
            FloatingText text = iterator.next();
            text.update(deltaSeconds);
            if (!text.isAlive()) {
                iterator.remove();
            }
        }
    }

    // ------------------------------------------------------------- feedback --

    /** Requests a short camera shake; the strongest request wins. */
    private void addShake(float seconds, float magnitude) {
        if (magnitude >= shakeMagnitude || shakeTimer <= 0f) {
            shakeMagnitude = magnitude;
        }
        shakeTimer = Math.max(shakeTimer, seconds);
    }

    private void updateShake(float deltaSeconds) {
        if (shakeTimer <= 0f) {
            shakeTimer = 0f;
            shakeMagnitude = 0f;
            shakeOffsetX = 0f;
            return;
        }
        shakeTimer -= deltaSeconds;
        // Alternating offset so the shake reads as a jolt rather than a drift.
        shakeOffsetX = (shakeTimer > 0f && ((int) (shakeTimer * 60f) % 2 == 0))
                ? shakeMagnitude : -shakeMagnitude;
        if (shakeTimer <= 0f) {
            shakeOffsetX = 0f;
        }
    }

    /** Shifts the world left/right for the shake, without moving the HUD. */
    private void beginShakenWorld(Canvas canvas) {
        canvas.save();
        canvas.translate(shakeOffsetX, 0f);
    }

    private void endShakenWorld(Canvas canvas) {
        canvas.restore();
    }

    // ------------------------------------------------------------------- draw --

    private void drawFrame(Canvas canvas) {
        // Letterbox the fixed logical viewport into the physical surface.
        int width = canvas.getWidth();
        int height = canvas.getHeight();
        float scale = Math.min(width / (float) VIEW_WIDTH, height / (float) VIEW_HEIGHT);
        float offsetX = (width - VIEW_WIDTH * scale) / 2f;
        float offsetY = (height - VIEW_HEIGHT * scale) / 2f;

        canvas.drawColor(Color.BLACK);

        canvasMatrix.reset();
        canvasMatrix.setScale(scale, scale);
        canvasMatrix.postTranslate(offsetX, offsetY);
        canvas.save();
        canvas.setMatrix(canvasMatrix);

        beginShakenWorld(canvas);
        drawSky(canvas);
        drawTiles(canvas);
        drawCoins(canvas);
        particles.draw(canvas, fillPaint, camera.getX());
        drawEnemies(canvas);
        drawPlayer(canvas);
        drawFloatingTexts(canvas);
        endShakenWorld(canvas);
        drawHud(canvas);
        drawControls(canvas);
        drawStateOverlay(canvas);

        canvas.restore();
    }

    /** Sky gradient plus the parallax scenery layers, drawn furthest first. */
    private void drawSky(Canvas canvas) {
        float horizon = CAMERA_HEIGHT;
        fillPaint.setColor(Palette.SKY_TOP);
        canvas.drawRect(0f, 0f, VIEW_WIDTH, horizon * 0.45f, fillPaint);
        fillPaint.setColor(Palette.SKY_MID);
        canvas.drawRect(0f, horizon * 0.45f, VIEW_WIDTH, horizon * 0.75f, fillPaint);
        fillPaint.setColor(Palette.SKY_LOW);
        canvas.drawRect(0f, horizon * 0.75f, VIEW_WIDTH, horizon, fillPaint);

        drawCloudLayer(canvas);
        drawHillLayer(canvas);
    }

    /** Far parallax layer: clouds scrolling at a quarter of the camera speed. */
    private void drawCloudLayer(Canvas canvas) {
        float offset = camera.getX() * 0.25f;
        float span = Math.max(Level.widthPx(), VIEW_WIDTH) + VIEW_WIDTH;
        for (int i = 0; i < 7; i++) {
            float x = (i * 260f + 60f - offset) % span;
            if (x < -60f) {
                x += span;
            }
            float y = 16f + (i % 3) * 22f;
            float scale = 0.8f + (i % 3) * 0.25f;
            GameArt.drawCloud(canvas, fillPaint, x, y, scale);
        }
    }

    /** Mid parallax layer: hills sitting on the horizon at half camera speed. */
    private void drawHillLayer(Canvas canvas) {
        float offset = camera.getX() * 0.5f;
        float baseY = CAMERA_HEIGHT;
        float span = Math.max(Level.widthPx(), VIEW_WIDTH) + 200f;
        for (int i = 0; i < 9; i++) {
            float x = (i * 210f + 40f - offset) % span;
            if (x < -140f) {
                x += span;
            }
            boolean near = (i % 2) == 0;
            GameArt.drawHill(canvas, fillPaint, x, baseY, 120f, near ? 58f : 40f,
                    near ? Palette.HILL_NEAR : Palette.HILL_FAR);
        }
    }

    private void drawTiles(Canvas canvas) {
        int cameraX = (int) camera.getX();
        int firstCol = cameraX / Level.TILE_SIZE;
        int lastCol = firstCol + VIEW_WIDTH / Level.TILE_SIZE + 2;
        int cols = Level.cols();

        for (int col = firstCol; col <= lastCol; col++) {
            if (col < 0 || col >= cols) {
                continue;
            }
            for (int row = 0; row < Level.ROWS; row++) {
                int tile = Level.tileAt(col, row);
                if (tile == Level.T_EMPTY) {
                    continue;
                }
                float x = col * Level.TILE_SIZE - cameraX;
                float y = row * Level.TILE_SIZE;
                GameArt.drawTile(canvas, fillPaint, tile, x, y);
                if (tile == Level.T_FLAG && row == FIRST_FLAG_ROW) {
                    GameArt.drawFlagCloth(canvas, fillPaint, x + 4f, y + 1f);
                }
            }
        }
    }

    private void drawCoins(Canvas canvas) {
        float cameraX = camera.getX();
        for (Coin coin : coins) {
            float x = coin.getX() - cameraX;
            float y = coin.getY();
            if (x < -24f || x > VIEW_WIDTH + 24f) {
                continue;
            }
            // The spin is a horizontal squash driven by the coin's own phase.
            float scaleX = Math.abs((float) Math.cos(coin.getPhase()));
            GameArt.drawCoin(canvas, fillPaint, x, y, scaleX);
        }
    }

    private void drawEnemies(Canvas canvas) {
        float cameraX = camera.getX();
        for (Goomba goomba : goombas) {
            float x = goomba.getX() - cameraX;
            if (x < -32f || x > VIEW_WIDTH + 32f) {
                continue;
            }
            if (goomba.isSquashed()) {
                GameArt.drawGoombaSquashed(canvas, fillPaint, x, goomba.getY());
            } else {
                boolean footPhase = ((int) (goomba.getAnimTimer() * 6f)) % 2 == 0;
                GameArt.drawGoomba(canvas, fillPaint, x, goomba.getY(), footPhase);
            }
        }
    }

    private void drawPlayer(Canvas canvas) {
        // Blink while invulnerable so the state is readable at a glance.
        if (player.isInvulnerable() && ((int) (player.getAnimTimer() * 12f)) % 2 == 0) {
            return;
        }

        boolean walking = player.isMoving();
        // The run animation advances with distance travelled, so it automatically slows with
        // the player and cannot drift. Stepping it every 8 units of travel yields four clear
        // poses: contact, pass, contact, pass.
        int step = player.getRunStep();
        boolean frameA = walking && (step == 1 || step == 3);
        boolean frameB = walking && (step >= 2);

        GameArt.drawPlayer(canvas, fillPaint, player.getX() - camera.getX(), player.getY(),
                frameA, frameB, player.isFacingRight(), !player.isOnGround(), player.isSkidding());
    }

    private void drawFloatingTexts(Canvas canvas) {
        float cameraX = camera.getX();
        textPaint.setTextSize(8f);
        textPaint.setTextAlign(Paint.Align.LEFT);
        for (FloatingText text : floatingTexts) {
            int alpha = (int) (255 * text.getAlpha());
            if (alpha <= 0) {
                continue;
            }
            textPaint.setColor(Color.rgb(255, 240, 160));
            textPaint.setAlpha(alpha);
            canvas.drawText(text.getText(), text.getX() - cameraX, text.getY(), textPaint);
        }
        textPaint.setAlpha(255);
    }

    private void drawHud(Canvas canvas) {
        textPaint.setColor(Palette.HUD_TEXT);
        textPaint.setAlpha(255);
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setTextSize(9f);

        // The shadow is drawn at a whole logical pixel offset with anti-aliasing off. A
        // half-pixel offset with anti-aliasing made the glyphs look doubled at this font size.
        shadowPaint.setTextSize(9f);
        shadowPaint.setTextAlign(Paint.Align.LEFT);
        shadowPaint.setAlpha(255);

        // Legibility panel behind the HUD so text stays readable against bright sky.
        hudPanelRect.set(4f, 3f, VIEW_WIDTH - 4f, 28f);
        GameArt.drawPanel(canvas, fillPaint, hudPanelRect, 0x33000000, 0x22FFFFFF);

        String score = "SCORE " + player.getScore();
        String coins = "COINS " + player.getCoins();
        String lives = "LIVES " + Math.max(0, player.getLives());
        String time = "TIME " + timeLeft;
        String level = progress.getStageName();

        // LIVES sits left of centre and TIME right-aligned short of the pause button, so the
        // three HUD groups never collide with each other or with the pause control.
        drawTextShadowed(canvas, score, 12f, 12f, Paint.Align.LEFT);

        drawTextShadowed(canvas, coins, 12f, 24f, Paint.Align.LEFT);

        // Current stage, e.g. "1-2", tucked under the timer.
        textPaint.setTextSize(8f);
        shadowPaint.setTextSize(8f);
        drawTextShadowed(canvas, level, muteButtonX() - PAUSE_BTN_MARGIN, 24f,
                Paint.Align.RIGHT);
        textPaint.setTextSize(9f);
        shadowPaint.setTextSize(9f);

        drawTextShadowed(canvas, lives, VIEW_WIDTH * 0.45f, 12f, Paint.Align.CENTER);

        drawTextShadowed(canvas, time, muteButtonX() - PAUSE_BTN_MARGIN, 12f,
                Paint.Align.RIGHT);

        textPaint.setTextAlign(Paint.Align.LEFT);
    }

    /** Draws a HUD string with its drop shadow at a one pixel offset. */
    private void drawTextShadowed(Canvas canvas, String text, float x, float y, Paint.Align align) {
        textPaint.setTextAlign(align);
        shadowPaint.setTextAlign(align);
        canvas.drawText(text, x + 1f, y + 1f, shadowPaint);
        canvas.drawText(text, x, y, textPaint);
    }

    /** Draws the on-screen control hints so the touch mapping is discoverable. */
    private void drawControls(Canvas canvas) {
        boolean leftActive = inputLeft;
        boolean rightActive = inputRight;
        boolean jumpActive = inputJump;

        // Left / right pseudo D-pad.
        drawButtonRect(canvas, 14f, VIEW_HEIGHT - 34f, 30f, 26f, leftActive);
        drawButtonRect(canvas, 52f, VIEW_HEIGHT - 34f, 30f, 26f, rightActive);

        // Jump button.
        float jumpCx = VIEW_WIDTH - 42f;
        float jumpCy = VIEW_HEIGHT - 46f;
        buttonPaint.setColor(jumpActive ? Palette.BUTTON_ACTIVE : Palette.BUTTON);
        canvas.drawCircle(jumpCx, jumpCy, 26f, buttonPaint);
        canvas.drawCircle(jumpCx, jumpCy, 26f, buttonBorderPaint);

        textPaint.setColor(Palette.HUD_TEXT);
        textPaint.setTextSize(11f);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("<", 29f, VIEW_HEIGHT - 16f, textPaint);
        canvas.drawText(">", 67f, VIEW_HEIGHT - 16f, textPaint);
        canvas.drawText("JUMP", jumpCx, jumpCy + 3.5f, textPaint);

        // Pause button.
        float pauseX = VIEW_WIDTH - PAUSE_BTN_MARGIN - PAUSE_BTN_SIZE;
        float pauseY = PAUSE_BTN_MARGIN;
        drawButtonRect(canvas, pauseX, pauseY, PAUSE_BTN_SIZE, PAUSE_BTN_SIZE, userPaused);
        fillPaint.setColor(Palette.HUD_TEXT);
        canvas.drawRect(pauseX + 6f, pauseY + 5f, pauseX + 8f, pauseY + 15f, fillPaint);
        canvas.drawRect(pauseX + 12f, pauseY + 5f, pauseX + 14f, pauseY + 15f, fillPaint);

        // Mute button: a small speaker, crossed out while muted.
        float muteX = muteButtonX();
        drawButtonRect(canvas, muteX, pauseY, PAUSE_BTN_SIZE, PAUSE_BTN_SIZE, audio.isMuted());
        fillPaint.setColor(Palette.HUD_TEXT);
        canvas.drawRect(muteX + 5f, pauseY + 8f, muteX + 8f, pauseY + 13f, fillPaint);
        canvas.drawRect(muteX + 8f, pauseY + 6f, muteX + 11f, pauseY + 15f, fillPaint);
        if (audio.isMuted()) {
            fillPaint.setColor(Palette.RED);
            canvas.drawRect(muteX + 4f, pauseY + 6f, muteX + 16f, pauseY + 8f, fillPaint);
            canvas.drawRect(muteX + 6f, pauseY + 10f, muteX + 14f, pauseY + 12f, fillPaint);
            canvas.drawRect(muteX + 4f, pauseY + 14f, muteX + 16f, pauseY + 16f, fillPaint);
        } else {
            canvas.drawRect(muteX + 13f, pauseY + 8f, muteX + 15f, pauseY + 13f, fillPaint);
        }

        textPaint.setTextAlign(Paint.Align.LEFT);
    }

    private void drawButtonRect(Canvas canvas, float x, float y, float w, float h, boolean active) {
        buttonPaint.setColor(active ? Palette.BUTTON_ACTIVE : Palette.BUTTON);
        canvas.drawRoundRect(new RectF(x, y, x + w, y + h), 6f, 6f, buttonPaint);
        canvas.drawRoundRect(new RectF(x, y, x + w, y + h), 6f, 6f, buttonBorderPaint);
    }

    private void drawStateOverlay(Canvas canvas) {
        if (gameState == STATE_PLAYING) {
            return;
        }

        canvas.drawRect(0f, 0f, VIEW_WIDTH, VIEW_HEIGHT, overlayPaint);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setColor(Palette.HUD_TEXT);

        switch (gameState) {
            case STATE_MENU:
                drawTitleScreen(canvas);
                break;
            case STATE_CREDITS:
                drawCreditsPanel(canvas);
                break;
            case STATE_PAUSED:
                overlayTitle(canvas, "PAUSED", 96f, 24f);
                textPaint.setTextSize(10f);
                canvas.drawText("Stage " + progress.getStageName()
                        + "   Score " + player.getScore(), VIEW_WIDTH / 2f, 116f, textPaint);
                canvas.drawText("Lives " + Math.max(0, player.getLives())
                        + "   Coins " + player.getCoins(), VIEW_WIDTH / 2f, 130f, textPaint);
                textPaint.setTextSize(9f);
                canvas.drawText("Pause button or BACK to resume", VIEW_WIDTH / 2f, 152f, textPaint);
                canvas.drawText("Tap lower half for controls and credits", VIEW_WIDTH / 2f, 166f, textPaint);
                break;
            case STATE_GAME_OVER:
                overlayTitle(canvas, "GAME OVER", 100f, 24f);
                textPaint.setTextSize(11f);
                canvas.drawText("Score " + player.getScore() + "    Coins " + player.getCoins(),
                        VIEW_WIDTH / 2f, 126f, textPaint);
                if (newBestScore) {
                    canvas.drawText("NEW BEST SCORE!", VIEW_WIDTH / 2f, 142f, textPaint);
                } else if (bestScore > 0) {
                    canvas.drawText("Best " + bestScore, VIEW_WIDTH / 2f, 142f, textPaint);
                }
                if (stateTimer > 0.4f) {
                    canvas.drawText("Tap to play again", VIEW_WIDTH / 2f, 162f, textPaint);
                }
                break;
            case STATE_LEVEL_CLEAR:
                overlayTitle(canvas, "LEVEL CLEAR!", 100f, 24f);
                textPaint.setTextSize(12f);
                canvas.drawText("Final score " + player.getScore(), VIEW_WIDTH / 2f, 128f, textPaint);
                break;
            case STATE_VICTORY:
                overlayTitle(canvas, "YOU WIN!", 96f, 26f);
                textPaint.setTextSize(12f);
                canvas.drawText("Final score " + player.getScore(), VIEW_WIDTH / 2f, 124f, textPaint);
                canvas.drawText("Coins collected " + player.getCoins(), VIEW_WIDTH / 2f, 140f, textPaint);
                if (newBestScore) {
                    canvas.drawText("NEW BEST SCORE!", VIEW_WIDTH / 2f, 158f, textPaint);
                } else if (bestScore > 0) {
                    canvas.drawText("Best " + bestScore, VIEW_WIDTH / 2f, 158f, textPaint);
                }
                if (stateTimer > 0.4f) {
                    canvas.drawText("Tap to play again", VIEW_WIDTH / 2f, 178f, textPaint);
                }
                break;
            default:
                break;
        }

        textPaint.setTextAlign(Paint.Align.LEFT);
    }

    /** The title screen: logo, tagline, call to action, best score and the credits affordance. */
    private void drawTitleScreen(Canvas canvas) {
        float cx = VIEW_WIDTH / 2f;
        float bob = (float) Math.sin(stateTimer * 2.2f) * 1.5f;

        // A soft band behind the logo so the text reads over the parallax sky.
        uiRect.set(0f, 44f, VIEW_WIDTH, 116f);
        GameArt.drawPanel(canvas, fillPaint, uiRect, 0x59000000, 0x33FFFFFF);

        overlayTitle(canvas, "SUPER MARIO", 86f + bob, 30f);

        textPaint.setTextSize(10f);
        canvas.drawText("A Canvas + SurfaceView platformer", cx, 108f, textPaint);

        // Selection prompt with a small animated marker.
        textPaint.setTextSize(12f);
        canvas.drawText("TAP  TO  START", cx, 140f, textPaint);
        float arrowY = 155f + bob;
        fillPaint.setColor(Palette.HUD_ACCENT);
        canvas.drawRect(cx - 3f, arrowY, cx + 3f, arrowY + 4f, fillPaint);

        textPaint.setTextSize(9f);
        if (bestScore > 0) {
            textPaint.setColor(Palette.HUD_ACCENT);
            canvas.drawText("BEST SCORE  " + bestScore, cx, 176f, textPaint);
            textPaint.setColor(Palette.HUD_TEXT);
        } else {
            canvas.drawText("Three stages   Stomp   Collect   Reach the flag", cx, 176f, textPaint);
        }

        // The lower band opens the controls and credits panel.
        uiRect.set(70f, VIEW_HEIGHT * 0.74f, VIEW_WIDTH - 70f, VIEW_HEIGHT * 0.74f + 18f);
        GameArt.drawPanel(canvas, fillPaint, uiRect, 0x3AFFFFFF, 0x66FFFFFF);
        textPaint.setTextSize(9f);
        canvas.drawText("CONTROLS & CREDITS", cx, VIEW_HEIGHT * 0.74f + 12f, textPaint);
    }

    /** The controls and credits panel, reachable from the title and the pause menu. */
    private void drawCreditsPanel(Canvas canvas) {
        float cx = VIEW_WIDTH / 2f;

        // Card that holds the information.
        uiRect.set(24f, 18f, VIEW_WIDTH - 24f, VIEW_HEIGHT - 26f);
        GameArt.drawPanel(canvas, fillPaint, uiRect, 0xE6101830, 0x88FFFFFF);

        textPaint.setTextSize(16f);
        shadowPaint.setTextSize(16f);
        canvas.drawText("CONTROLS", cx, 40f, textPaint);

        textPaint.setTextSize(9f);
        // Control rows as label / description pairs.
        String[][] rows = {
                {"<  >", "walk left and right"},
                {"JUMP", "tap for a hop, hold for height"},
                {"II", "pause or resume"},
                {"speaker", "mute or unmute the audio"},
                {"BACK", "pause, then leave the game"},
        };
        float y = 58f;
        for (String[] row : rows) {
            textPaint.setTextAlign(Paint.Align.LEFT);
            canvas.drawText(row[0], 40f, y, textPaint);
            textPaint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(row[1], VIEW_WIDTH - 40f, y, textPaint);
            y += 13f;
        }

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(16f);
        shadowPaint.setTextSize(16f);
        canvas.drawText("CREDITS", cx, y + 16f, textPaint);

        textPaint.setTextSize(9f);
        String[] credits = {
                "Design, code and pixel art: original work",
                "Every sprite drawn in code with Canvas",
                "Music and effects synthesised at runtime",
                "Inspired by classic 2D platformers",
                "No Nintendo assets, audio or code used",
        };
        float cy = y + 32f;
        for (String line : credits) {
            canvas.drawText(line, cx, cy, textPaint);
            cy += 12f;
        }

        textPaint.setTextSize(9f);
        textPaint.setColor(Palette.HUD_ACCENT);
        canvas.drawText("Tap anywhere to go back", cx, VIEW_HEIGHT - 32f, textPaint);
        textPaint.setColor(Palette.HUD_TEXT);
    }

    /** Draws a large centred banner title with a drop shadow. */
    private void overlayTitle(Canvas canvas, String title, float y, float size) {
        textPaint.setTextSize(size);
        shadowPaint.setTextSize(size);
        textPaint.setTextAlign(Paint.Align.CENTER);
        shadowPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(title, VIEW_WIDTH / 2f + 1f, y + 1f, shadowPaint);
        canvas.drawText(title, VIEW_WIDTH / 2f, y, textPaint);
        textPaint.setTextSize(11f);
    }

    // ----------------------------------------------------------------- thread --

    /**
     * Dedicated render/update thread driving the surface at the display refresh rate.
     */
    private final class GameThread extends Thread {

        private final SurfaceHolder holder;
        private volatile boolean running;

        GameThread(SurfaceHolder holder) {
            super("SuperMario-Render");
            this.holder = holder;
        }

        void setRunning(boolean value) {
            running = value;
        }

        @Override
        public void run() {
            while (running) {
                if (paused) {
                    synchronized (GameView.this) {
                        while (paused && running) {
                            try {
                                GameView.this.wait();
                            } catch (InterruptedException e) {
                                Thread.currentThread().interrupt();
                                return;
                            }
                        }
                    }
                    continue;
                }

                long now = System.nanoTime();
                float deltaSeconds = lastFrameNanos == 0L
                        ? FIXED_STEP
                        : (now - lastFrameNanos) / 1_000_000_000f;
                lastFrameNanos = now;

                // Fixed timestep: physics advances in constant 1/60 s slices regardless of the
                // display refresh rate, so 120 Hz panels play at the same speed as 60 Hz ones.
                stepSimulation(deltaSeconds);
                updateFloatingTexts(deltaSeconds);
                particles.update(deltaSeconds);
                updateShake(deltaSeconds);

                Canvas canvas = null;
                try {
                    canvas = holder.lockCanvas();
                    if (canvas != null) {
                        drawFrame(canvas);
                    }
                } finally {
                    if (canvas != null) {
                        holder.unlockCanvasAndPost(canvas);
                    }
                }

                // Light frame pacing: aim for roughly 60 fps.
                long frameTime = System.nanoTime() - now;
                long sleepNanos = (1_000_000_000L / 60L) - frameTime;
                if (sleepNanos > 0L) {
                    try {
                        Thread.sleep(sleepNanos / 1_000_000L, (int) (sleepNanos % 1_000_000L));
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
        }
    }

}
