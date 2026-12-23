package model;

public class GameSettings {
    private boolean muted;
    private int masterVolume = 80;
    private int musicVolume = 70;
    private int sfxVolume = 80;

    public GameSettings() {
    }

    public GameSettings(boolean muted, int masterVolume, int musicVolume, int sfxVolume) {
        this.muted = muted;
        this.masterVolume = clamp(masterVolume);
        this.musicVolume = clamp(musicVolume);
        this.sfxVolume = clamp(sfxVolume);
    }

    public GameSettings copy() {
        return new GameSettings(muted, masterVolume, musicVolume, sfxVolume);
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }

    public boolean isMuted() {
        return muted;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    public int getMasterVolume() {
        return masterVolume;
    }

    public void setMasterVolume(int masterVolume) {
        this.masterVolume = clamp(masterVolume);
    }

    public int getMusicVolume() {
        return musicVolume;
    }

    public void setMusicVolume(int musicVolume) {
        this.musicVolume = clamp(musicVolume);
    }

    public int getSfxVolume() {
        return sfxVolume;
    }

    public void setSfxVolume(int sfxVolume) {
        this.sfxVolume = clamp(sfxVolume);
    }
}
