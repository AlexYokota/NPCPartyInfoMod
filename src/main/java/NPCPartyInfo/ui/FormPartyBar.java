package NPCPartyInfo.ui;

import java.awt.Color;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import NPCPartyInfo.config.PartyBarConfig;
import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.input.InputEvent;
import necesse.engine.input.controller.ControllerEvent;
import necesse.engine.network.client.Client;
import necesse.engine.network.packet.PacketOpenPartyConfig;
import necesse.entity.mobs.PlayerMob;
import necesse.entity.mobs.friendly.human.HumanMob;
import necesse.gfx.Renderer;
import necesse.gfx.drawOptions.DrawOptions;
import necesse.gfx.drawOptions.human.HumanDrawOptions;
import necesse.gfx.forms.components.FormComponent;
import necesse.gfx.forms.controller.ControllerFocus;
import necesse.gfx.forms.controller.ControllerNavigationHandler;
import necesse.gfx.forms.position.FormFixedPosition;
import necesse.gfx.forms.position.FormPosition;
import necesse.gfx.forms.position.FormPositionContainer;
import necesse.gfx.forms.presets.containerComponent.SelectedSettlersHandler;
import necesse.gfx.forms.presets.containerComponent.PartyConfigContainerForm;
import necesse.gfx.ui.HUD;
import necesse.engine.window.GameWindow;
import necesse.engine.window.WindowManager;
import necesse.gfx.gameFont.FontManager;
import necesse.gfx.gameFont.FontOptions;
import necesse.gfx.gameTooltips.GameTooltipManager;
import necesse.gfx.gameTooltips.ListGameTooltips;
import necesse.gfx.gameTooltips.TooltipLocation;
import necesse.gfx.ui.HoverStateTextures;
import necesse.inventory.InventoryItem;
import necesse.inventory.container.settlement.SettlementContainer;
import necesse.level.maps.levelData.settlementData.settler.CommandMob;
import necesse.level.maps.levelData.settlementData.settler.Settler;

public class FormPartyBar extends FormComponent implements FormPositionContainer {

    private static final int BASE_ICON_SIZE = 32;
    private static final int BASE_ICON_NAME_GAP = 2;
    private static final int BASE_NAME_BAR_GAP = 3;
    private static final int BASE_BAR_WIDTH = 56;
    private static final int BASE_BAR_HEIGHT = 12;
    private static final int BASE_WEAPON_ICON_GAP = 2;
    private static final int BASE_WEAPON_ICON_SIZE_PADDING = 2;

    private static final int BASE_WEAPON_ICON_BORDER_PADDING = 1;
    private static final int BASE_ROW_SPACING = 14;
    private static final int BASE_COLUMN_SPACING = 10;
    private static final int BASE_NAME_FONT_MAX_SIZE = 12;
    private static final int BASE_NAME_FONT_MIN_SIZE = 7;
    private static final int BASE_HP_FONT_SIZE = 10;
    private static final int BAR_OUTLINE = 1;
    private static final int BOTTOM_MARGIN = 150;
    private static final int MIN_ROWS_PER_COLUMN = 5;

    private final int iconSize;
    private final int iconNameGap;
    private final int nameBarGap;
    private final int barWidth;
    private final int barHeight;
    private final int weaponIconGap;
    private final int weaponIconSizePadding;
    private final int weaponIconBorderPadding;
    private final int rowWidth;
    private final int rowSpacing;
    private final int columnSpacing;
    private final int nameFontMaxSize;
    private final int nameFontMinSize;
    private final FontOptions hpTextOptions;

    private FormPosition position;
    private final Client client;
    private int hoveringIndex = -1;
    private int cachedRowsPerColumn = -1;
    private SelectedSettlersHandler selectedSettlers;
    private final int nameTextHeight;
    private final int rowHeight;


    public FormPartyBar(int x, int y, Client client) {
        this.position = new FormFixedPosition(x, y);
        this.client = client;

        double scale = PartyBarConfig.sizeScale;
        this.iconSize = (int) Math.round(BASE_ICON_SIZE * scale);
        this.iconNameGap = (int) Math.round(BASE_ICON_NAME_GAP * scale);
        this.nameBarGap = (int) Math.round(BASE_NAME_BAR_GAP * scale);
        this.barWidth = (int) Math.round(BASE_BAR_WIDTH * scale);
        this.barHeight = (int) Math.round(BASE_BAR_HEIGHT * scale);
        this.weaponIconGap = (int) Math.round(BASE_WEAPON_ICON_GAP * scale);
        this.weaponIconSizePadding = (int) Math.round(BASE_WEAPON_ICON_SIZE_PADDING * scale);
        this.weaponIconBorderPadding = (int) Math.round(BASE_WEAPON_ICON_BORDER_PADDING * scale);
        this.rowWidth = Math.max(this.iconSize, this.barWidth);
        this.rowSpacing = (int) Math.round(BASE_ROW_SPACING * scale);
        this.columnSpacing = (int) Math.round(BASE_COLUMN_SPACING * scale);
        this.nameFontMaxSize = (int) Math.round(BASE_NAME_FONT_MAX_SIZE * scale);
        this.nameFontMinSize = (int) Math.round(BASE_NAME_FONT_MIN_SIZE * scale);
        this.hpTextOptions = new FontOptions((int) Math.round(BASE_HP_FONT_SIZE * scale)).color(Color.WHITE);

        this.nameTextHeight = FontManager.bit.getHeightCeil("Ay", new FontOptions(this.nameFontMaxSize).color(Color.WHITE));
        this.rowHeight = this.iconSize + this.iconNameGap + this.nameTextHeight + this.nameBarGap + this.barHeight;
    }

    private boolean isSettlementMenuOpen() {
        return this.client.hasOpenContainer()
                && this.client.getContainer() instanceof SettlementContainer;
    }

    private List<HumanMob> getFollowers() {
        List<HumanMob> out = new ArrayList<>();
        for (HumanMob mob : this.client.adventureParty.getMobs()) {
            if (mob != null && !mob.removed()) {
                out.add(mob);
            }
        }
        return out;
    }

    private int getRowsPerColumn() {
        if (this.cachedRowsPerColumn == -1) {
            this.cachedRowsPerColumn = this.computeRowsPerColumn(WindowManager.getWindow());
        }
        return this.cachedRowsPerColumn;
    }

    private int computeRowsPerColumn(GameWindow window) {
        int availableHeight = window.getHudHeight() - this.getY() - BOTTOM_MARGIN;
        int rowStride = this.rowHeight + this.rowSpacing;
        int rowsThatFit = (availableHeight + this.rowSpacing) / rowStride;
        return Math.max(MIN_ROWS_PER_COLUMN, rowsThatFit);
    }

    @Override
    public void onWindowResized(GameWindow window) {
        super.onWindowResized(window);
        this.cachedRowsPerColumn = this.computeRowsPerColumn(window);
    }

    private java.awt.Point getMemberPosition(int index, int rowsPerColumn) {
        int column = index / rowsPerColumn;
        int row = index % rowsPerColumn;
        int x = this.getX() + column * (this.rowWidth + this.columnSpacing);
        int y = this.getY() + row * (this.rowHeight + this.rowSpacing);
        return new java.awt.Point(x, y);
    }

    private void ensureSelectedSettlersHandler() {
	
        if (this.client.getLevel() == null) {
            return;
        }
        if (this.selectedSettlers == null || this.selectedSettlers.level != this.client.getLevel()) {
            if (this.selectedSettlers != null) {
                this.selectedSettlers.dispose();
            }
            this.selectedSettlers = new SelectedSettlersHandler(this.client) {
                @Override
                public void updateSelectedSettlers(boolean switchToCommandForm) {
                }
            };
            this.selectedSettlers.init();
        }
    }

    @Override
    public void draw(TickManager tickManager, PlayerMob perspective, Rectangle renderBox) {
        if (this.isSettlementMenuOpen()) {
            return;
        }

        if (this.client.getLevel() == null) {
            return;
        }
        this.ensureSelectedSettlersHandler();

        this.client.adventureParty.updateMobsFromLevel(this.client.getLevel());
        List<HumanMob> followers = this.getFollowers();
        int rowsPerColumn = this.getRowsPerColumn();
        for (int i = 0; i < followers.size(); i++) {
            HumanMob mob = followers.get(i);
            java.awt.Point pos = this.getMemberPosition(i, rowsPerColumn);
            this.drawRow(mob, pos.x, pos.y, perspective);
        }
        this.drawTooltipIfHovering(followers);
    }

    private FontOptions getFittedNameOptions(String name, int maxWidth) {
        for (int size = this.nameFontMaxSize; size >= this.nameFontMinSize; size--) {
            FontOptions options = new FontOptions(size).color(Color.WHITE);
            if (FontManager.bit.getWidth(name, options) <= maxWidth) {
                return options;
            }
        }
        return new FontOptions(this.nameFontMinSize).color(Color.WHITE);
    }

    private void drawRow(HumanMob mob, int x, int y, PlayerMob perspective) {
	
        int iconX = x + (this.rowWidth - this.iconSize) / 2;
        HumanDrawOptions faceOptions = ((CommandMob) mob).getCommandFaceDrawOptions();
        DrawOptions portrait = Settler.getHumanFaceDrawOptions(faceOptions, this.iconSize, iconX, y);
        portrait.draw();

        if (this.selectedSettlers != null && this.selectedSettlers.contains(mob.getUniqueID())) {
            HUD.selectBoundOptions(new Color(255, 255, 255), false, iconX, y, iconX + this.iconSize, y + this.iconSize).draw();
        }

        String name = mob.getSettlerName();
        InventoryItem weapon = mob.getInventoryWeapon();
        int nameY = y + this.iconSize + this.iconNameGap;

        int weaponIconSize = weapon != null
                ? FontManager.bit.getHeightCeil("Ay", new FontOptions(this.nameFontMaxSize).color(Color.WHITE)) + this.weaponIconSizePadding
                : 0;

        int weaponBorderPadding = PartyBarConfig.showWeaponIconBackground ? this.weaponIconBorderPadding : 0;
        int weaponBlockSize = weapon != null ? weaponIconSize + weaponBorderPadding * 2 : 0;

        int barRight = x + this.barWidth;
        int borderX = barRight - weaponBlockSize;
        int borderY = nameY + Math.round((this.nameTextHeight - weaponBlockSize) / 2f);

        int nameFieldRight = weapon != null ? borderX - this.weaponIconGap : barRight;
        int nameMaxWidth = nameFieldRight - x;
        FontOptions nameOptions = this.getFittedNameOptions(name, nameMaxWidth);
        float nameWidth = FontManager.bit.getWidth(name, nameOptions);
        float nameX = x + (nameMaxWidth - nameWidth) / 2f;

        float nameHeight = FontManager.bit.getHeight(name, nameOptions);
        float nameDrawY = nameY + (this.nameTextHeight - nameHeight) / 2f;

        FontManager.bit.drawString(nameX, nameDrawY, name, nameOptions);

        if (weapon != null) {

            if (PartyBarConfig.showWeaponIconBackground) {
                HoverStateTextures slotTextures = this.getInterfaceStyle().inventoryslot_big;
                slotTextures.active.initDraw().size(weaponBlockSize, weaponBlockSize).draw(borderX, borderY);
            }

            int weaponIconX = borderX + weaponBorderPadding;
            int weaponIconY = borderY + weaponBorderPadding;
            weapon.item.drawIcon(weapon, perspective, weaponIconX, weaponIconY, weaponIconSize, null);
        }

        int barY = nameY + this.nameTextHeight + this.nameBarGap;
        float healthPercent = mob.getHealthPercent();

        Renderer.initQuadDraw(this.barWidth + BAR_OUTLINE * 2, this.barHeight + BAR_OUTLINE * 2)
                .color(Color.BLACK)
                .draw(x - BAR_OUTLINE, barY - BAR_OUTLINE);

        Renderer.initQuadDraw(this.barWidth, this.barHeight).color(new Color(40, 40, 40)).draw(x, barY);
        int filledWidth = Math.round(this.barWidth * Math.max(0.0f, Math.min(1.0f, healthPercent)));
        if (filledWidth > 0) {
            Color healthColor = healthPercent <= 0.33f ? new Color(220, 50, 50)
                    : healthPercent <= 0.66f ? new Color(230, 200, 40)
                    : new Color(60, 200, 60);
            Renderer.initQuadDraw(filledWidth, this.barHeight).color(healthColor).draw(x, barY);
        }

        String hpText = Math.round(healthPercent * 100.0f) + "%";
        float textWidth = FontManager.bit.getWidth(hpText, this.hpTextOptions);
        float textHeight = FontManager.bit.getHeight(hpText, this.hpTextOptions);
        float textX = x + (this.barWidth - textWidth) / 2f;
        float textY = barY + (this.barHeight - textHeight) / 2f;
        FontManager.bit.drawString(textX, textY, hpText, this.hpTextOptions);
    }

    private void drawTooltipIfHovering(List<HumanMob> followers) {
        if (this.hoveringIndex < 0 || this.hoveringIndex >= followers.size()) {
            return;
        }
        HumanMob mob = followers.get(this.hoveringIndex);
        ListGameTooltips tooltips = new ListGameTooltips(mob.getSettlerName());
        tooltips.add(mob.getHealth() + " / " + mob.getMaxHealth());
        InventoryItem weapon = mob.getInventoryWeapon();
        if (weapon != null) {
            tooltips.add(weapon.item.getDisplayName(weapon));
        }
        GameTooltipManager.addTooltip(tooltips, TooltipLocation.FORM_FOCUS);
    }

    @Override
    public List<Rectangle> getHitboxes() {
        List<Rectangle> boxes = new ArrayList<>();
        List<HumanMob> followers = this.getFollowers();
        int rowsPerColumn = this.getRowsPerColumn();
        for (int i = 0; i < followers.size(); i++) {
            java.awt.Point pos = this.getMemberPosition(i, rowsPerColumn);
            boxes.add(new Rectangle(pos.x, pos.y, this.rowWidth, this.rowHeight));
        }
        return boxes;
    }

    @Override
    public boolean shouldDraw() {
        return !this.isSettlementMenuOpen();
    }

    @Override
    public boolean shouldSkipRenderBoxCheck() {
        return true;
    }

    private void selectSettlerForPartyConfig(int mobUniqueID) {
        this.ensureSelectedSettlersHandler();
        if (this.selectedSettlers != null) {
            this.selectedSettlers.selectSettlers(false, mobUniqueID);
        }
    }

    @Override
    public void handleInputEvent(InputEvent event, TickManager tickManager, PlayerMob perspective) {
        if (event.isMouseMoveEvent()) {
            this.hoveringIndex = -1;
            List<Rectangle> boxes = this.getHitboxes();
            for (int i = 0; i < boxes.size(); i++) {
                if (boxes.get(i).contains(event.pos.hudX, event.pos.hudY)) {
                    this.hoveringIndex = i;
                    break;
                }
            }
            return;
        }
        if (event.isMouseClickEvent() && event.state) {
            List<Rectangle> boxes = this.getHitboxes();
            List<HumanMob> followers = this.getFollowers();
            for (int i = 0; i < boxes.size(); i++) {
                if (boxes.get(i).contains(event.pos.hudX, event.pos.hudY)) {

                    event.use();
                    this.selectSettlerForPartyConfig(followers.get(i).getUniqueID());

                    PartyConfigContainerForm.startInCommand = true;
                    this.client.network.sendPacket(new PacketOpenPartyConfig());
                    break;
                }
            }
        }
    }

    @Override
    public void handleControllerEvent(ControllerEvent event, TickManager tickManager, PlayerMob perspective) {
    }

    @Override
    public void dispose() {
        if (this.selectedSettlers != null) {
            this.selectedSettlers.dispose();
        }
        super.dispose();
    }

    @Override
    public void addNextControllerFocus(List<ControllerFocus> list, int currentXOffset, int currentYOffset,
                                        ControllerNavigationHandler customNavigationHandler, Rectangle area, boolean draw) {
    }

    @Override
    public FormPosition getPosition() {
        return this.position;
    }

    @Override
    public void setPosition(FormPosition position) {
        this.position = position;
        this.cachedRowsPerColumn = -1;
    }
}