package NPCPartyInfo;

import necesse.engine.modLoader.annotations.ModEntry;
import NPCPartyInfo.config.PartyBarConfig;

@ModEntry
public class NPCPartyInfo {

    public void init() {
        PartyBarConfig.load();
    }
}