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

    /** Camera viewport height, in logical pixels. */
    private static final int CAMERA_HEIGHT = Level.ROWS * Level.TILE_SIZE;
    private static final float GROUND_SURFACE_Y = Level.GROUND_ROW * Level.TILE_SIZE;
    private static final int STARTING_TIME = 300;

    // ------------------------------------------------------------------ colors --

    private static final int COLOR_SKY = Color.rgb(107, 140, 255);
    private static final int COLOR_GROUND = Color.rgb(196, 122, 60);
    private static final int COLOR_GROUND_TOP = Color.rgb(96, 200, 96);
    private static final int COLOR_GROUND_EDGE = Color.rgb(140, 82, 36);
    private static final int COLOR_BRICK = Color.rgb(190, 86, 44);
    private static final int COLOR_BRICK_LINE = Color.rgb(120, 50, 24);
    private static final int COLOR_QUESTION = Color.rgb(240, 186, 42);
    private static final int COLOR_QUESTION_DARK = Color.rgb(168, 112, 16);
    private static final int COLOR_USED = Color.rgb(150, 104, 60);
    private static final int COLOR_PIPE = Color.rgb(56, 176, 72);
    private static final int COLOR_PIPE_DARK = Color.rgb(28, 112, 44);
    private static final int COLOR_FLAG = Color.rgb(228, 228, 228);
    private static final int COLOR_COIN = Color.rgb(255, 208, 48);
    private static final int COLOR_COIN_DARK = Color.rgb(196, 140, 16);
    private static final int COLOR_GOOMBA = Color.rgb(146, 78, 36);
    private static final int COLOR_GOOMBA_DARK = Color.rgb(92, 44, 18);
    private static final int COLOR_OVERLAY = Color.argb(170, 0, 0, 0);
    private static final int COLOR_HUD_TEXT = Color.rgb(255, 255, 255);
    private static final int COLOR_HUD_SHADOW = Color.argb(160, 0, 0, 0);
    private static final int COLOR_BUTTON = Color.argb(72, 255, 255, 255);
    private static final int COLOR_BUTTON_BORDER = Color.argb(150, 255, 255, 255);
    private static final int COLOR_BUTTON_ACTIVE = Color.argb(120, 255, 255, 255);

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
    /** How many stages have been completed in the current run. */
    private int levelsCleared;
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

    GameView(Context context) {
        super(context);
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
        shadowPaint.setColor(COLOR_HUD_SHADOW);

        buttonPaint.setStyle(Paint.Style.FILL);
        buttonPaint.setColor(COLOR_BUTTON);
        buttonPaint.setAntiAlias(true);

        buttonBorderPaint.setStyle(Paint.Style.STROKE);
        buttonBorderPaint.setStrokeWidth(2f);
        buttonBorderPaint.setColor(COLOR_BUTTON_BORDER);
        buttonBorderPaint.setAntiAlias(true);

        overlayPaint.setColor(COLOR_OVERLAY);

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
        camera.reset();
    }

    /** Starts a brand new run at level 1, resetting score, lives and coins. */
    private void startNewGame() {
        levelsCleared = 0;
        loadLevel(0);
        player.reset();
        resetLevelState();
    }

    /** Advances to the next level, keeping score, lives and coins. */
    private void advanceLevel() {
        loadLevel(levelIndex + 1);
        player.respawn();
        resetLevelState();
    }

    /** Restarts the current level, keeping score, lives and coins. */
    private void restartCurrentLevel() {
        loadLevel(levelIndex);
        player.respawn();
        resetLevelState();
    }

    /** Re-arms the timer, inputs and state machine after a level (re)load. */
    private void resetLevelState() {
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

    private int zoneFor(float x, float y) {
        float logicalX = toLogicalX(x);
        float logicalY = toLogicalY(y);

        // The pause button wins over everything else so it is always reachable.
        if (isPauseButtonHit(logicalX, logicalY)) {
            return ZONE_PAUSE;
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
            startNewGame();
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
        if (gameState == STATE_PAUSED) {
            return; // Taps on the overlay are ignored; the pause button resumes the game.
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
                stateTimer += deltaSeconds;
                return;
            case STATE_LEVEL_CLEAR:
                stateTimer += deltaSeconds;
                player.addScore((int) (deltaSeconds * 250f));
                if (stateTimer > 2.5f) {
                    levelsCleared++;
                    if (levelsCleared >= LevelSet.COUNT) {
                        // Every stage finished: this is a completed run.
                        commitScore();
                        gameState = STATE_VICTORY;
                        stateTimer = 0f;
                    } else {
                        advanceLevel();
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
            }
        } else {
            jumpReleased = true;
            player.releaseJump();
        }

        player.update(deltaSeconds, inputLeft, inputRight, inputJump);

        // The player respawns at the start of the stage on death, so the camera must snap
        // back with them instead of being left behind.
        if (player.getDeathCount() != lastDeathCount) {
            lastDeathCount = player.getDeathCount();
            camera.reset();
        }

        if (player.getLives() <= 0) {
            commitScore();
            gameState = STATE_GAME_OVER;
            stateTimer = 0f;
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
            commitScore();
            gameState = STATE_GAME_OVER;
            stateTimer = 0f;
        }
    }

    private void updateCoins(float deltaSeconds) {
        Iterator<Coin> iterator = coins.iterator();
        while (iterator.hasNext()) {
            Coin coin = iterator.next();
            coin.update(deltaSeconds, player);
            if (coin.isCollected()) {
                floatingTexts.add(new FloatingText("+200", coin.getX() - 4f, coin.getY() - 4f));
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
                    gameState = STATE_LEVEL_CLEAR;
                    stateTimer = 0f;
                    player.addScore(1000 + timeLeft * 10);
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

        drawSky(canvas);
        drawTiles(canvas);
        drawCoins(canvas);
        drawEnemies(canvas);
        drawPlayer(canvas);
        drawFloatingTexts(canvas);
        drawHud(canvas);
        drawControls(canvas);
        drawStateOverlay(canvas);

        canvas.restore();
    }

    private void drawSky(Canvas canvas) {
        fillPaint.setColor(COLOR_SKY);
        canvas.drawRect(0f, 0f, VIEW_WIDTH, CAMERA_HEIGHT, fillPaint);
    }

    private void drawTiles(Canvas canvas) {
        int cameraX = (int) camera.getX();
        int firstCol = cameraX / Level.TILE_SIZE;
        int lastCol = firstCol + VIEW_WIDTH / Level.TILE_SIZE + 2;

        for (int col = firstCol; col <= lastCol; col++) {
            for (int row = 0; row < Level.ROWS; row++) {
                int tile = Level.tileAt(col, row);
                if (tile == Level.T_EMPTY) {
                    continue;
                }
                float x = col * Level.TILE_SIZE - cameraX;
                float y = row * Level.TILE_SIZE;
                drawTile(canvas, tile, x, y);
            }
        }
    }

    private void drawTile(Canvas canvas, int tile, float x, float y) {
        float size = Level.TILE_SIZE;
        switch (tile) {
            case Level.T_GROUND:
                fillPaint.setColor(COLOR_GROUND);
                canvas.drawRect(x, y, x + size, y + size, fillPaint);
                fillPaint.setColor(COLOR_GROUND_TOP);
                canvas.drawRect(x, y, x + size, y + 5f, fillPaint);
                fillPaint.setColor(COLOR_GROUND_EDGE);
                canvas.drawRect(x + 2f, y + 7f, x + 5f, y + 10f, fillPaint);
                canvas.drawRect(x + 9f, y + 11f, x + 12f, y + 14f, fillPaint);
                break;
            case Level.T_BRICK:
                fillPaint.setColor(COLOR_BRICK);
                canvas.drawRect(x, y, x + size, y + size, fillPaint);
                fillPaint.setColor(COLOR_BRICK_LINE);
                canvas.drawRect(x, y + 7f, x + size, y + 8f, fillPaint);
                canvas.drawRect(x + 7f, y, x + 8f, y + 7f, fillPaint);
                canvas.drawRect(x + 3f, y + 8f, x + 4f, y + size, fillPaint);
                canvas.drawRect(x + 12f, y + 8f, x + 13f, y + size, fillPaint);
                break;
            case Level.T_QUESTION:
            case Level.T_USED:
                fillPaint.setColor(tile == Level.T_QUESTION ? COLOR_QUESTION : COLOR_USED);
                canvas.drawRect(x, y, x + size, y + size, fillPaint);
                fillPaint.setColor(tile == Level.T_QUESTION ? COLOR_QUESTION_DARK : COLOR_GROUND_EDGE);
                canvas.drawRect(x, y, x + size, y + 2f, fillPaint);
                canvas.drawRect(x, y + size - 2f, x + size, y + size, fillPaint);
                canvas.drawRect(x, y, x + 2f, y + size, fillPaint);
                canvas.drawRect(x + size - 2f, y, x + size, y + size, fillPaint);
                if (tile == Level.T_QUESTION) {
                    fillPaint.setColor(COLOR_BRICK_LINE);
                    canvas.drawRect(x + 6f, y + 5f, x + 10f, y + 7f, fillPaint);
                    canvas.drawRect(x + 9f, y + 7f, x + 11f, y + 9f, fillPaint);
                    canvas.drawRect(x + 7f, y + 9f, x + 10f, y + 11f, fillPaint);
                    canvas.drawRect(x + 7f, y + 13f, x + 9f, y + 14f, fillPaint);
                }
                break;
            case Level.T_PIPE:
                fillPaint.setColor(COLOR_PIPE);
                canvas.drawRect(x, y, x + size, y + size, fillPaint);
                fillPaint.setColor(COLOR_PIPE_DARK);
                canvas.drawRect(x, y, x + size, y + 3f, fillPaint);
                canvas.drawRect(x, y, x + 3f, y + size, fillPaint);
                break;
            case Level.T_FLAG:
                fillPaint.setColor(COLOR_FLAG);
                canvas.drawRect(x + 6f, y, x + 9f, y + size, fillPaint);
                fillPaint.setColor(Color.rgb(232, 60, 60));
                canvas.drawRect(x + 9f, y + 2f, x + 15f, y + 8f, fillPaint);
                break;
            case Level.T_COIN:
                // A static coin standing on the ground, drawn like the spinning ones.
                fillPaint.setColor(COLOR_COIN);
                canvas.drawRect(x + 4f, y + 3f, x + 12f, y + 13f, fillPaint);
                fillPaint.setColor(COLOR_COIN_DARK);
                canvas.drawRect(x + 7f, y + 5f, x + 9f, y + 11f, fillPaint);
                break;
            default:
                break;
        }
    }

    private void drawCoins(Canvas canvas) {
        float cameraX = camera.getX();
        for (Coin coin : coins) {
            float x = coin.getX() - cameraX;
            float y = coin.getY();
            if (x < -20f || x > VIEW_WIDTH + 20f) {
                continue;
            }
            // Spin effect: the coin width oscillates with the animation phase.
            float wobble = Math.abs((float) Math.cos(coin.getPhase()));
            float halfWidth = Math.max(1.5f, Coin.SIZE / 2f * wobble);
            float centerX = x + Coin.SIZE / 2f;
            fillPaint.setColor(COLOR_COIN);
            canvas.drawRect(centerX - halfWidth, y, centerX + halfWidth, y + Coin.SIZE, fillPaint);
            fillPaint.setColor(COLOR_COIN_DARK);
            canvas.drawRect(centerX - halfWidth, y + Coin.SIZE - 2f, centerX + halfWidth, y + Coin.SIZE, fillPaint);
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
                fillPaint.setColor(COLOR_GOOMBA_DARK);
                canvas.drawRect(x, goomba.getY() + Goomba.height() - 5f,
                        x + Goomba.width(), goomba.getY() + Goomba.height(), fillPaint);
                continue;
            }
            drawGoomba(canvas, x, goomba.getY(), goomba.getAnimTimer());
        }
    }

    private void drawGoomba(Canvas canvas, float x, float y, float animTimer) {
        float w = Goomba.width();
        float h = Goomba.height();

        fillPaint.setColor(COLOR_GOOMBA);
        canvas.drawRect(x, y + 2f, x + w, y + h - 3f, fillPaint);
        canvas.drawRect(x + 2f, y, x + w - 2f, y + 3f, fillPaint);

        // Eyes.
        fillPaint.setColor(Color.WHITE);
        canvas.drawRect(x + 3f, y + 4f, x + 5f, y + 7f, fillPaint);
        canvas.drawRect(x + 9f, y + 4f, x + 11f, y + 7f, fillPaint);
        fillPaint.setColor(Color.BLACK);
        canvas.drawRect(x + 3f, y + 5f, x + 4f, y + 7f, fillPaint);
        canvas.drawRect(x + 10f, y + 5f, x + 11f, y + 7f, fillPaint);

        // Feet alternate to suggest walking.
        boolean leftForward = ((int) (animTimer * 6f)) % 2 == 0;
        fillPaint.setColor(COLOR_GOOMBA_DARK);
        float footY = y + h - 3f;
        canvas.drawRect(leftForward ? x : x - 1f, footY, x + 6f, y + h, fillPaint);
        canvas.drawRect(leftForward ? x + w - 6f : x + w, footY, x + w + 1f, y + h, fillPaint);
    }

    private void drawPlayer(Canvas canvas) {
        // Blink while invulnerable so the state is visible.
        if (player.isInvulnerable() && ((int) (player.getAnimTimer() * 12f)) % 2 == 0) {
            return;
        }

        float x = player.getX() - camera.getX();
        float y = player.getY();

        float bodyY = y;
        float bodyH = Player.HEIGHT;
        boolean walking = player.isMoving();
        boolean airborne = !player.isOnGround();
        boolean stepFlip = walking && ((int) player.getRunAnimTimer() % 2 == 0);

        // Legs.
        fillPaint.setColor(Color.rgb(40, 60, 200));
        if (airborne) {
            canvas.drawRect(x + 1f, bodyY + bodyH - 5f, x + 5f, bodyY + bodyH - 1f, fillPaint);
            canvas.drawRect(x + Player.WIDTH - 5f, bodyY + bodyH - 6f, x + Player.WIDTH - 1f, bodyY + bodyH - 2f, fillPaint);
        } else if (stepFlip) {
            canvas.drawRect(x + 1f, bodyY + bodyH - 4f, x + 5f, bodyY + bodyH, fillPaint);
            canvas.drawRect(x + Player.WIDTH - 5f, bodyY + bodyH - 3f, x + Player.WIDTH - 1f, bodyY + bodyH, fillPaint);
        } else {
            canvas.drawRect(x + 2f, bodyY + bodyH - 4f, x + 6f, bodyY + bodyH, fillPaint);
            canvas.drawRect(x + Player.WIDTH - 6f, bodyY + bodyH - 4f, x + Player.WIDTH - 2f, bodyY + bodyH, fillPaint);
        }

        // Overalls / torso.
        fillPaint.setColor(Color.rgb(228, 46, 38));
        canvas.drawRect(x, bodyY + 5f, x + Player.WIDTH, bodyY + bodyH - 4f, fillPaint);

        // Arms.
        fillPaint.setColor(Color.rgb(228, 46, 38));
        if (airborne) {
            canvas.drawRect(x - 1f, bodyY + 3f, x + 2f, bodyY + 7f, fillPaint);
            canvas.drawRect(x + Player.WIDTH - 2f, bodyY + 3f, x + Player.WIDTH + 1f, bodyY + 7f, fillPaint);
        } else {
            canvas.drawRect(x - 1f, bodyY + 6f, x + 2f, bodyY + 10f, fillPaint);
            canvas.drawRect(x + Player.WIDTH - 2f, bodyY + 6f, x + Player.WIDTH + 1f, bodyY + 10f, fillPaint);
        }

        // Head and cap, always facing the walking direction.
        float headY = bodyY;
        fillPaint.setColor(Color.rgb(255, 205, 154));
        canvas.drawRect(x, headY, x + Player.WIDTH, headY + 6f, fillPaint);
        fillPaint.setColor(Color.rgb(228, 46, 38));
        canvas.drawRect(x, headY - 1f, x + Player.WIDTH, headY + 2f, fillPaint);
        canvas.drawRect(player.isFacingRight() ? x + Player.WIDTH - 5f : x, headY + 1f,
                player.isFacingRight() ? x + Player.WIDTH : x + 5f, headY + 3f, fillPaint);

        // Eye.
        fillPaint.setColor(Color.rgb(30, 30, 40));
        float eyeX = player.isFacingRight() ? x + Player.WIDTH - 5f : x + 3f;
        canvas.drawRect(eyeX, headY + 3f, eyeX + 2f, headY + 5f, fillPaint);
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
        textPaint.setColor(COLOR_HUD_TEXT);
        textPaint.setAlpha(255);
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setTextSize(9f);

        // The shadow is drawn at a whole logical pixel offset with anti-aliasing off. A
        // half-pixel offset with anti-aliasing made the glyphs look doubled at this font size.
        shadowPaint.setTextSize(9f);
        shadowPaint.setTextAlign(Paint.Align.LEFT);
        shadowPaint.setAlpha(255);

        String score = "SCORE " + player.getScore();
        String coins = "COINS " + player.getCoins();
        String lives = "LIVES " + Math.max(0, player.getLives());
        String time = "TIME " + timeLeft;
        String level = LevelSet.NAMES[levelIndex];

        // LIVES sits left of centre and TIME right-aligned short of the pause button, so the
        // three HUD groups never collide with each other or with the pause control.
        drawTextShadowed(canvas, score, 12f, 12f, Paint.Align.LEFT);

        drawTextShadowed(canvas, coins, 12f, 24f, Paint.Align.LEFT);

        // Current stage, e.g. "1-2", tucked under the timer.
        textPaint.setTextSize(8f);
        shadowPaint.setTextSize(8f);
        drawTextShadowed(canvas, level, VIEW_WIDTH - PAUSE_BTN_SIZE - PAUSE_BTN_MARGIN * 3f, 24f,
                Paint.Align.RIGHT);
        textPaint.setTextSize(9f);
        shadowPaint.setTextSize(9f);

        drawTextShadowed(canvas, lives, VIEW_WIDTH * 0.45f, 12f, Paint.Align.CENTER);

        drawTextShadowed(canvas, time, VIEW_WIDTH - PAUSE_BTN_SIZE - PAUSE_BTN_MARGIN * 3f, 12f,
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
        buttonPaint.setColor(jumpActive ? COLOR_BUTTON_ACTIVE : COLOR_BUTTON);
        canvas.drawCircle(jumpCx, jumpCy, 26f, buttonPaint);
        canvas.drawCircle(jumpCx, jumpCy, 26f, buttonBorderPaint);

        textPaint.setColor(COLOR_HUD_TEXT);
        textPaint.setTextSize(11f);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("<", 29f, VIEW_HEIGHT - 16f, textPaint);
        canvas.drawText(">", 67f, VIEW_HEIGHT - 16f, textPaint);
        canvas.drawText("JUMP", jumpCx, jumpCy + 3.5f, textPaint);

        // Pause button.
        float pauseX = VIEW_WIDTH - PAUSE_BTN_MARGIN - PAUSE_BTN_SIZE;
        float pauseY = PAUSE_BTN_MARGIN;
        drawButtonRect(canvas, pauseX, pauseY, PAUSE_BTN_SIZE, PAUSE_BTN_SIZE, userPaused);
        fillPaint.setColor(COLOR_HUD_TEXT);
        canvas.drawRect(pauseX + 6f, pauseY + 5f, pauseX + 8f, pauseY + 15f, fillPaint);
        canvas.drawRect(pauseX + 12f, pauseY + 5f, pauseX + 14f, pauseY + 15f, fillPaint);

        textPaint.setTextAlign(Paint.Align.LEFT);
    }

    private void drawButtonRect(Canvas canvas, float x, float y, float w, float h, boolean active) {
        buttonPaint.setColor(active ? COLOR_BUTTON_ACTIVE : COLOR_BUTTON);
        canvas.drawRoundRect(new RectF(x, y, x + w, y + h), 6f, 6f, buttonPaint);
        canvas.drawRoundRect(new RectF(x, y, x + w, y + h), 6f, 6f, buttonBorderPaint);
    }

    private void drawStateOverlay(Canvas canvas) {
        if (gameState == STATE_PLAYING) {
            return;
        }

        canvas.drawRect(0f, 0f, VIEW_WIDTH, VIEW_HEIGHT, overlayPaint);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setColor(COLOR_HUD_TEXT);

        switch (gameState) {
            case STATE_MENU:
                overlayTitle(canvas, "SUPER MARIO", 80f, 26f);

                textPaint.setTextSize(11f);
                canvas.drawText("A Canvas + SurfaceView platformer", VIEW_WIDTH / 2f, 102f, textPaint);
                canvas.drawText("Tap anywhere to start", VIEW_WIDTH / 2f, 128f, textPaint);

                textPaint.setTextSize(9f);
                canvas.drawText("Left side: < > to walk    Right side: JUMP", VIEW_WIDTH / 2f, 152f, textPaint);
                canvas.drawText("Stomp enemies, grab coins, reach the flag", VIEW_WIDTH / 2f, 168f, textPaint);
                if (bestScore > 0) {
                    canvas.drawText("Best score " + bestScore, VIEW_WIDTH / 2f, 190f, textPaint);
                }
                break;
            case STATE_PAUSED:
                overlayTitle(canvas, "PAUSED", 104f, 24f);
                textPaint.setTextSize(11f);
                canvas.drawText("Tap the pause button to resume", VIEW_WIDTH / 2f, 130f, textPaint);
                canvas.drawText("Hold BACK to leave the game", VIEW_WIDTH / 2f, 146f, textPaint);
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
