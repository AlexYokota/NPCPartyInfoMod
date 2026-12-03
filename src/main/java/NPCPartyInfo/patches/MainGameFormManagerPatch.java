package NPCPartyInfo.patches;

import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.network.client.Client;
import necesse.engine.state.MainGame;
import necesse.gfx.forms.MainGameFormManager;
import net.bytebuddy.asm.Advice;
import NPCPartyInfo.ui.FormPartyBar;

public class MainGameFormManagerPatch {

    @ModMethodPatch(
        target = MainGameFormManager.class,
        name = "setup",
        arguments = {}
    )
    public static class Patch {

        @Advice.OnMethodExit
        public static void onExit(
                @Advice.This MainGameFormManager formManager,
                @Advice.FieldValue("client") Client client) {
            formManager.addComponent(new FormPartyBar(10, 220, client));
        }
    }
}