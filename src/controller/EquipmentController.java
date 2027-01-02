package controller;

// Applies equipment selections to the player loadout.

import dao.PersistenceRepository;
import model.EquipmentItem;
import model.EquipmentLoadout;
import model.PlayerProgress;
import model.WeaponStyle;

import java.util.ArrayList;
import java.util.List;

public final class EquipmentController {
    private static PersistenceRepository activeRepository;
    private static PlayerProgress activeProgress;
    private static EquipmentLoadout activeLoadout = new EquipmentLoadout();

    private final PersistenceRepository repository;
    private final PlayerProgress progress;
    private final EquipmentLoadout loadout;

    public EquipmentController(PersistenceRepository repository, PlayerProgress progress) {
        this.repository = repository;
        this.progress = progress;
        this.loadout = progress != null && progress.getLoadout() != null ? progress.getLoadout() : new EquipmentLoadout();
    }

    public static synchronized void bindSession(PersistenceRepository repository, PlayerProgress progress) {
        activeRepository = repository;
        activeProgress = progress;
        if (progress != null && progress.getLoadout() != null) {
            activeLoadout = progress.getLoadout();
        } else {
            activeLoadout = new EquipmentLoadout();
        }
    }

    public static synchronized void clearSession() {
        activeRepository = null;
        activeProgress = null;
        activeLoadout = new EquipmentLoadout();
    }

    public static synchronized EquipmentLoadout getActiveLoadout() {
        return activeLoadout;
    }

    public static synchronized PlayerProgress getActiveProgress() {
        return activeProgress;
    }

    public static synchronized void rewardActiveKill(int xp, String achievementId) {
        if (activeProgress == null) return;
        activeProgress.addXp(xp);
        if (achievementId != null) activeProgress.grantAchievement(achievementId);
        if (activeRepository != null) activeRepository.saveProgress(activeProgress);
    }

    public static synchronized boolean upgradeActiveSkill(int skillIndex) {
        if (activeProgress == null) return false;
        boolean ok = activeProgress.upgradeSkill(skillIndex);
        if (ok && activeRepository != null) activeRepository.saveProgress(activeProgress);
        return ok;
    }

    public static synchronized void saveActiveSession() {
        if (activeRepository != null && activeProgress != null) {
            activeProgress.setLoadout(activeLoadout);
            activeRepository.saveProgress(activeProgress);
        }
    }

    public EquipmentLoadout getLoadout() {
        return loadout;
    }

    public List<WeaponStyle> listWeapons() {
        return List.of(WeaponStyle.values());
    }

    public List<EquipmentItem> listGearForSlot(EquipmentItem.Slot slot) {
        List<EquipmentItem> out = new ArrayList<>();
        for (EquipmentItem item : EquipmentItem.values()) {
            if (item.getSlot() == slot) {
                out.add(item);
            }
        }
        return out;
    }

    public boolean equipWeapon(WeaponStyle weapon, boolean unlockIfLocked) {
        if (weapon == null) return false;
        if (!loadout.isWeaponUnlocked(weapon) && !unlockIfLocked) {
            return false;
        }
        loadout.setWeapon(weapon);
        save();
        return true;
    }

    public boolean equipItem(EquipmentItem item, boolean unlockIfLocked) {
        if (item == null) return false;
        if (!loadout.isGearUnlocked(item) && !unlockIfLocked) {
            return false;
        }
        loadout.equipItem(item);
        save();
        return true;
    }

    public void unlockStageRewards(String levelId) {
        loadout.unlockRewardsForClearedLevel(levelId);
        save();
    }

    public void save() {
        if (repository != null && progress != null) {
            progress.setLoadout(loadout);
            repository.saveProgress(progress);
        }
        synchronized (EquipmentController.class) {
            if (activeProgress == progress) {
                activeLoadout = loadout;
            }
        }
    }
}
