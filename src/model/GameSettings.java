package model;

/**
 * Player-tunable settings for gameplay, audio and HUD presentation.
 * Every setter clamps its input to a supported range so out-of-bounds values
 * from the UI sliders or a loaded save file can never reach the game loop.
 */
public class GameSettings {
    private int movementSpeedPercent = 70;
    private int mouseSensitivityPercent = 50;
    private int cameraLookAheadPercent = 60;
    private int masterVolumePercent = 80;
    private int musicVolumePercent = 55;
    private int sfxVolumePercent = 70;
    private int hudOpacityPercent = 85;
    private boolean showDamageNumbers = true;
    private boolean screenShake = true;
    private boolean muted = false;

    public int getMovementSpeedPercent() { return movementSpeedPercent; }
    public void setMovementSpeedPercent(int v) { this.movementSpeedPercent = clamp(v, 30, 120); }

    public int getMouseSensitivityPercent() { return mouseSensitivityPercent; }
    public void setMouseSensitivityPercent(int v) { this.mouseSensitivityPercent = clamp(v, 10, 100); }

    public int getCameraLookAheadPercent() { return cameraLookAheadPercent; }
    public void setCameraLookAheadPercent(int v) { this.cameraLookAheadPercent = clamp(v, 0, 100); }

    public int getMasterVolumePercent() { return masterVolumePercent; }
    public void setMasterVolumePercent(int v) { this.masterVolumePercent = clamp(v, 0, 100); }

    public int getMusicVolumePercent() { return musicVolumePercent; }
    public void setMusicVolumePercent(int v) { this.musicVolumePercent = clamp(v, 0, 100); }

    public int getSfxVolumePercent() { return sfxVolumePercent; }
    public void setSfxVolumePercent(int v) { this.sfxVolumePercent = clamp(v, 0, 100); }

    public int getHudOpacityPercent() { return hudOpacityPercent; }
    public void setHudOpacityPercent(int v) { this.hudOpacityPercent = clamp(v, 30, 100); }

    public boolean isShowDamageNumbers() { return showDamageNumbers; }
    public void setShowDamageNumbers(boolean showDamageNumbers) { this.showDamageNumbers = showDamageNumbers; }

    public boolean isScreenShake() { return screenShake; }
    public void setScreenShake(boolean screenShake) { this.screenShake = screenShake; }

    public boolean isMuted() { return muted; }
    public void setMuted(boolean muted) { this.muted = muted; }

    /**
     * Converts the stored movement-speed percentage into the multiplier applied
     * to the player's base speed: 0% maps to 0.75x and 120% to 1.29x.
     */
    public double getSpeedMultiplier() {
        return 0.75 + (movementSpeedPercent / 100.0) * 0.45;
    }

    /** Music gain is the product of master and music volumes, or zero when muted. */
    public float getEffectiveMusicGain() {
        if (muted) return 0f;
        return (masterVolumePercent / 100f) * (musicVolumePercent / 100f);
    }

    public float getEffectiveSfxGain() {
        if (muted) return 0f;
        return (masterVolumePercent / 100f) * (sfxVolumePercent / 100f);
    }

    private static int clamp(int val, int min, int max) {
        return Math.max(min, Math.min(max, val));
    }
}
