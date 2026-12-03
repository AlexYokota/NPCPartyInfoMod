package NPCPartyInfo.config;

import java.io.File;
import java.math.BigDecimal;
import necesse.engine.GlobalData;
import necesse.engine.save.LoadData;
import necesse.engine.save.SaveData;

public class PartyBarConfig {
    public static final double MIN_SIZE_SCALE = 0.5;
    public static final double MAX_SIZE_SCALE = 3.0;
    public static final double DEFAULT_SIZE_SCALE = 1.2;

    public static final boolean DEFAULT_SHOW_WEAPON_ICON_BACKGROUND = true;

    public static double sizeScale = DEFAULT_SIZE_SCALE;

    public static boolean showWeaponIconBackground = DEFAULT_SHOW_WEAPON_ICON_BACKGROUND;

    private static File getConfigFile() {
        String userDataPath = GlobalData.appDataPath();
        File configDir = new File(userDataPath + "mods/NPCPartyInfo");
        return new File(configDir, "config.txt");
    }

    public static void load() {
        try {
            File configFile = getConfigFile();
            if (configFile.exists()) {
                LoadData loadData = new LoadData(configFile);
                sizeScale = clamp(loadData.getFloat("sizeScale", (float) DEFAULT_SIZE_SCALE));
                showWeaponIconBackground = loadData.getBoolean("showWeaponIconBackground", DEFAULT_SHOW_WEAPON_ICON_BACKGROUND);
            } else {
                save();
            }
        } catch (Exception e) {
            System.err.println("[NPCPartyInfo] Failed to load config, using defaults: " + e.getMessage());
        }
    }

    public static void save() {
        try {
            File configFile = getConfigFile();
            File configDir = configFile.getParentFile();
            if (!configDir.exists()) {
                configDir.mkdirs();
            }
            SaveData saveData = new SaveData("PartyBarConfig");
            saveData.addFloat("sizeScale", (float) sizeScale,
                "Scales the whole party bar row (portrait, name, health bar, weapon icon) up or down together. Default "
                    + plain(DEFAULT_SIZE_SCALE) + ". Allowed range: "
                    + plain(MIN_SIZE_SCALE) + " to " + plain(MAX_SIZE_SCALE) + ".");
            saveData.addBoolean("showWeaponIconBackground", showWeaponIconBackground,
                "Whether to draw a slot-style background behind the equipped weapon icon next to each settler's name. Default "
                    + DEFAULT_SHOW_WEAPON_ICON_BACKGROUND + ".");
            saveData.saveScript(configFile);
        } catch (Exception e) {
            System.err.println("[NPCPartyInfo] Failed to save config: " + e.getMessage());
        }
    }

    private static double clamp(double value) {
        return Math.max(MIN_SIZE_SCALE, Math.min(MAX_SIZE_SCALE, value));
    }

    private static String plain(double value) {
        return BigDecimal.valueOf(value).toPlainString();
    }
}