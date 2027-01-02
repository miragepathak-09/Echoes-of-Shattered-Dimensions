package controller;

import dao.HybridPersistenceRepository;
import dao.PersistenceRepository;
import model.GameSettings;
import model.LevelDefinition;
import model.PlayerProgress;
import model.UserAccount;
import view.EndingPanel;
import view.GameArenaPanel;
import view.LevelSelectPanel;
import view.LobbyPanel;
import view.LoginPanel;
import view.MainFrame;
import view.ProfileLeaderboardPanel;
import view.RegisterRecoveryPanel;
import view.SettingsPanel;

/**
 * Application-wide coordinator for US-07 (Main Menu and Lobby).
 * Owns the shared services (persistence, auth, progression, audio) and every
 * screen instance, wiring each screen's listener to navigation callbacks and
 * switching the visible card on {@link MainFrame}.
 */
public class ScreenController {
    private static final String CARD_LOGIN = "LOGIN";
    private static final String CARD_REGISTER = "REGISTER";
    private static final String CARD_LOBBY = "LOBBY";
    private static final String CARD_LEVEL_SELECT = "LEVEL_SELECT";
    private static final String CARD_GAME = "GAME";
    private static final String CARD_SETTINGS = "SETTINGS";
    private static final String CARD_PROFILE = "PROFILE";
    private static final String CARD_ENDING = "ENDING";

    private final PersistenceRepository repository;
    private final AuthController authController;
    private final ProgressionController progressionController;
    private final AudioController audioController;

    private final MainFrame mainFrame;
    private final LoginPanel loginPanel;
    private final RegisterRecoveryPanel registerRecoveryPanel;
    private final LobbyPanel lobbyPanel;
    private final LevelSelectPanel levelSelectPanel;
    private final GameArenaPanel gameArenaPanel;
    private final SettingsPanel settingsPanel;
    private final ProfileLeaderboardPanel profileLeaderboardPanel;
    private final EndingPanel endingPanel;

    private PlayerProgress currentProgress;
    private GameSettings currentSettings = new GameSettings();
    private String settingsReturnCard = CARD_LOBBY;

    public ScreenController() {
        this.repository = new HybridPersistenceRepository();
        this.authController = new AuthController(repository);
        this.progressionController = new ProgressionController(repository);
        this.audioController = new AudioController();
        this.mainFrame = new MainFrame();

        this.loginPanel = new LoginPanel(authController, new LoginPanel.Listener() {
            @Override
            public void onLoginSuccess() {
                audioController.playSfx(AudioController.Sfx.UI_CLICK);
                loadSessionDataAndOpenLobby();
            }

            @Override
            public void onOpenRegisterRecovery(boolean focusRecovery) {
                audioController.playSfx(AudioController.Sfx.UI_CLICK);
                registerRecoveryPanel.resetForms(focusRecovery);
                mainFrame.showScreen(CARD_REGISTER);
            }
        });

        this.registerRecoveryPanel = new RegisterRecoveryPanel(authController, () -> {
            audioController.playSfx(AudioController.Sfx.UI_CLICK);
            loginPanel.refreshRememberedUser();
            mainFrame.showScreen(CARD_LOGIN);
        });

        this.lobbyPanel = new LobbyPanel(new LobbyPanel.Listener() {
            @Override
            public void onContinueDescent() {
                audioController.playSfx(AudioController.Sfx.UI_CLICK);
                String nextId = progressionController.getRecommendedNextLevelId(currentProgress);
                launchLevel(progressionController.getLevel(nextId));
            }

            @Override
            public void onNewGame() {
                audioController.playSfx(AudioController.Sfx.UI_CLICK);
                launchLevel(progressionController.getLevel("LEVEL_1"));
            }

            @Override
            public void onOpenLevelSelect() {
                audioController.playSfx(AudioController.Sfx.UI_CLICK);
                levelSelectPanel.refreshLevels(currentProgress);
                mainFrame.showScreen(CARD_LEVEL_SELECT);
            }

            @Override
            public void onOpenProfileLeaderboard() {
                audioController.playSfx(AudioController.Sfx.UI_CLICK);
                profileLeaderboardPanel.refreshData();
                mainFrame.showScreen(CARD_PROFILE);
            }

            @Override
            public void onOpenSettings() {
                audioController.playSfx(AudioController.Sfx.UI_CLICK);
                settingsReturnCard = CARD_LOBBY;
                settingsPanel.loadSettings(currentSettings);
                mainFrame.showScreen(CARD_SETTINGS);
            }

            @Override
            public void onOpenCredits() {
                audioController.playSfx(AudioController.Sfx.UI_CLICK);
                endingPanel.showEnding(false, 0, 0);
                mainFrame.showScreen(CARD_ENDING);
            }

            @Override
            public void onToggleMute() {
                currentSettings.setMuted(!currentSettings.isMuted());
                audioController.applySettings(currentSettings);
                progressionController.saveSettings(authController.getCurrentUser(), currentSettings);
                refreshLobby();
            }

            @Override
            public void onLogout() {
                audioController.playSfx(AudioController.Sfx.UI_CLICK);
                audioController.stopAmbient();
                authController.logout();
                currentProgress = null;
                loginPanel.refreshRememberedUser();
                mainFrame.showScreen(CARD_LOGIN);
            }

            @Override
            public void onQuit() {
                audioController.stopAmbient();
                System.exit(0);
            }
        });

        this.levelSelectPanel = new LevelSelectPanel(progressionController, new LevelSelectPanel.Listener() {
            @Override
            public void onBackToLobby() {
                audioController.playSfx(AudioController.Sfx.UI_CLICK);
                refreshLobby();
                mainFrame.showScreen(CARD_LOBBY);
            }

            @Override
            public void onEnterLevel(LevelDefinition level) {
                audioController.playSfx(AudioController.Sfx.UI_CLICK);
                launchLevel(level);
            }
        });

        this.gameArenaPanel = new GameArenaPanel(audioController, new GameArenaPanel.Listener() {
            @Override
            public void onLevelVictory(LevelDefinition level, int score, double elapsedSeconds) {
                UserAccount user = authController.getCurrentUser();
                progressionController.recordRunVictory(user, currentProgress, level, score, elapsedSeconds, 0);
                if ("LEVEL_3".equals(level.getLevelId())) {
                    audioController.stopAmbient();
                    endingPanel.showEnding(true, score, elapsedSeconds);
                    mainFrame.showScreen(CARD_ENDING);
                }
            }

            @Override
            public void onPlayerDefeated(LevelDefinition level, double elapsedSeconds) {
                UserAccount user = authController.getCurrentUser();
                progressionController.recordRunFailure(user, currentProgress, level.getLevelId(), elapsedSeconds);
            }

            @Override
            public void onProceedNextLevel(LevelDefinition completedLevel) {
                // Fixed campaign ordering; the final level routes back to the ending.
                String nextId = switch (completedLevel.getLevelId()) {
                    case "LEVEL_1" -> "LEVEL_2";
                    case "LEVEL_2" -> "LEVEL_4";
                    case "LEVEL_4" -> "LEVEL_3";
                    default -> "LEVEL_3";
                };
                launchLevel(progressionController.getLevel(nextId));
            }

            @Override
            public void onOpenSettingsFromPause() {
                settingsReturnCard = CARD_GAME;
                settingsPanel.loadSettings(currentSettings);
                mainFrame.showScreen(CARD_SETTINGS);
            }

            @Override
            public void onExitToLobby() {
                audioController.stopAmbient();
                refreshLobby();
                mainFrame.showScreen(CARD_LOBBY);
            }
        });

        this.settingsPanel = new SettingsPanel(new SettingsPanel.Listener() {
            @Override
            public void onSaveSettings(GameSettings updated) {
                currentSettings = updated;
                audioController.applySettings(currentSettings);
                gameArenaPanel.applySettings(currentSettings);
                progressionController.saveSettings(authController.getCurrentUser(), currentSettings);
            }

            @Override
            public void onCloseSettings() {
                audioController.playSfx(AudioController.Sfx.UI_CLICK);
                if (CARD_GAME.equals(settingsReturnCard)) {
                    mainFrame.showScreen(CARD_GAME);
                } else {
                    refreshLobby();
                    mainFrame.showScreen(CARD_LOBBY);
                }
            }
        });

        this.profileLeaderboardPanel = new ProfileLeaderboardPanel(
                authController,
                progressionController,
                new ProfileLeaderboardPanel.Listener() {
                    @Override
                    public void onBackToLobby() {
                        audioController.playSfx(AudioController.Sfx.UI_CLICK);
                        refreshLobby();
                        mainFrame.showScreen(CARD_LOBBY);
                    }

                    @Override
                    public void onAccountLoggedOutOrDeleted() {
                        audioController.stopAmbient();
                        currentProgress = null;
                        loginPanel.refreshRememberedUser();
                        mainFrame.showScreen(CARD_LOGIN);
                    }
                });

        this.endingPanel = new EndingPanel(new EndingPanel.Listener() {
            @Override
            public void onReturnToLobby() {
                audioController.playSfx(AudioController.Sfx.UI_CLICK);
                refreshLobby();
                mainFrame.showScreen(CARD_LOBBY);
            }

            @Override
            public void onExitGame() {
                audioController.stopAmbient();
                System.exit(0);
            }
        });

        mainFrame.addScreen(CARD_LOGIN, loginPanel);
        mainFrame.addScreen(CARD_REGISTER, registerRecoveryPanel);
        mainFrame.addScreen(CARD_LOBBY, lobbyPanel);
        mainFrame.addScreen(CARD_LEVEL_SELECT, levelSelectPanel);
        mainFrame.addScreen(CARD_GAME, gameArenaPanel);
        mainFrame.addScreen(CARD_SETTINGS, settingsPanel);
        mainFrame.addScreen(CARD_PROFILE, profileLeaderboardPanel);
        mainFrame.addScreen(CARD_ENDING, endingPanel);
    }

    public void start() {
        mainFrame.showScreen(CARD_LOGIN);
        mainFrame.setVisible(true);
    }

    private void loadSessionDataAndOpenLobby() {
        UserAccount user = authController.getCurrentUser();
        currentProgress = progressionController.loadProgress(user);
        currentSettings = progressionController.loadSettings(user);
        audioController.applySettings(currentSettings);
        refreshLobby();
        mainFrame.showScreen(CARD_LOBBY);
    }

    private void refreshLobby() {
        lobbyPanel.refreshData(authController.getCurrentUser(), currentProgress, currentSettings, progressionController);
    }

    /** Switches to the game card and starts the given level with current settings. */
    private void launchLevel(LevelDefinition level) {
        if (level == null) return;
        mainFrame.showScreen(CARD_GAME);
        gameArenaPanel.startLevel(level, currentSettings);
    }
}
