package net.autohit;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The settings screen (Right Shift). Everything is an ordinary Minecraft button,
 * slider or text field, so it works with a mouse (touch or physical) and a keyboard.
 */
public class AutoHitSettingsScreen extends Screen {
    private static final int COLUMNS = 3;
    private static final int ROWS = 4;
    private static final int PER_PAGE = COLUMNS * ROWS;

    private static List<EntityType<?>> targetTypes;

    private final Screen parent;
    private int page;

    public AutoHitSettingsScreen(Screen parent) {
        super(Text.literal("AutoHit settings"));
        this.parent = parent;
    }

    private static List<EntityType<?>> targetTypes() {
        if (targetTypes == null) {
            List<EntityType<?>> list = new ArrayList<>();
            for (EntityType<?> type : Registries.ENTITY_TYPE) {
                Class<?> base = type.getBaseClass();
                if (base != null && LivingEntity.class.isAssignableFrom(base)) {
                    list.add(type);
                }
            }
            list.sort(Comparator.<EntityType<?>, String>comparing(
                    type -> type == EntityType.PLAYER ? "" : type.getName().getString()));
            targetTypes = list;
        }
        return targetTypes;
    }

    @Override
    protected void init() {
        AutoHitConfig config = AutoHitConfig.get();
        List<EntityType<?>> types = targetTypes();
        int pageCount = Math.max(1, (types.size() + PER_PAGE - 1) / PER_PAGE);
        if (page >= pageCount) {
            page = pageCount - 1;
        }
        if (page < 0) {
            page = 0;
        }

        int gridWidth = Math.min(this.width - 20, 330);
        int left = (this.width - gridWidth) / 2;
        int half = (gridWidth - 6) / 2;

        int y = 34;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Allowed servers..."), button -> {
            if (this.client != null) {
                this.client.setScreen(new AllowedServersScreen(this));
            }
        }).dimensions(left, y, half, 18).build());

        this.addDrawableChild(ButtonWidget.builder(weaponLabel(config.weaponOnly), button -> {
            config.weaponOnly = !config.weaponOnly;
            config.save();
            button.setMessage(weaponLabel(config.weaponOnly));
        }).dimensions(left + half + 6, y, half, 18).build());

        y = 56;
        this.addDrawableChild(ButtonWidget.builder(singleplayerLabel(config.allowSingleplayer), button -> {
            config.allowSingleplayer = !config.allowSingleplayer;
            config.save();
            button.setMessage(singleplayerLabel(config.allowSingleplayer));
        }).dimensions(left, y, half, 18).build());

        this.addDrawableChild(new CooldownSlider(left + half + 6, y, half, 18));

        this.addDrawableChild(new HumanizerSlider(left, 78, gridWidth, 18));

        int gridTop = 114;
        int gap = 4;
        int buttonWidth = (gridWidth - gap * (COLUMNS - 1)) / COLUMNS;
        int start = page * PER_PAGE;

        for (int i = 0; i < PER_PAGE; i++) {
            int index = start + i;
            if (index >= types.size()) {
                break;
            }
            EntityType<?> type = types.get(index);
            String id = Registries.ENTITY_TYPE.getId(type).toString();
            int col = i % COLUMNS;
            int row = i / COLUMNS;
            int x = left + col * (buttonWidth + gap);
            int buttonY = gridTop + row * 20;
            this.addDrawableChild(ButtonWidget.builder(targetLabel(type, config.isTargetEnabled(id)), button -> {
                boolean next = !config.isTargetEnabled(id);
                config.setTargetEnabled(id, next);
                button.setMessage(targetLabel(type, next));
            }).dimensions(x, buttonY, buttonWidth, 18).build());
        }

        int pagerY = gridTop + ROWS * 20 + 4;
        int quarter = (gridWidth - 12) / 4;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("All on"), button -> setPageTargets(types, page, true))
                .dimensions(left, pagerY, quarter, 18).build());
        ButtonWidget prev = ButtonWidget.builder(Text.literal("< Prev"), button -> {
            page--;
            this.clearAndInit();
        }).dimensions(left + quarter + 4, pagerY, quarter, 18).build();
        prev.active = page > 0;
        this.addDrawableChild(prev);
        ButtonWidget next = ButtonWidget.builder(Text.literal("Next >"), button -> {
            page++;
            this.clearAndInit();
        }).dimensions(left + (quarter + 4) * 2, pagerY, quarter, 18).build();
        next.active = page < pageCount - 1;
        this.addDrawableChild(next);
        this.addDrawableChild(ButtonWidget.builder(Text.literal("All off"), button -> setPageTargets(types, page, false))
                .dimensions(left + (quarter + 4) * 3, pagerY, quarter, 18).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> this.close())
                .dimensions(this.width / 2 - 60, this.height - 26, 120, 18).build());
    }

    private void setPageTargets(List<EntityType<?>> types, int page, boolean on) {
        AutoHitConfig config = AutoHitConfig.get();
        int start = page * PER_PAGE;
        for (int i = start; i < start + PER_PAGE && i < types.size(); i++) {
            String id = Registries.ENTITY_TYPE.getId(types.get(i)).toString();
            config.targets.put(id, on);
        }
        config.save();
        this.clearAndInit();
    }

    private static Text weaponLabel(boolean on) {
        return Text.literal("Weapon only: " + (on ? "ON" : "OFF"));
    }

    private static Text singleplayerLabel(boolean on) {
        return Text.literal("Single player: " + (on ? "ON" : "OFF"));
    }

    private static Text targetLabel(EntityType<?> type, boolean on) {
        return Text.literal((on ? "[x] " : "[ ] ") + type.getName().getString());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        AutoHitConfig config = AutoHitConfig.get();
        List<EntityType<?>> types = targetTypes();
        int pageCount = Math.max(1, (types.size() + PER_PAGE - 1) / PER_PAGE);

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 8, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer, serverStatus(config), this.width / 2, 20, serverStatusColor(config));
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("Targets - page " + (page + 1) + " of " + pageCount + " (" + types.size() + " types)"),
                this.width / 2, 102, 0xFFB0B0B0);
    }

    private Text serverStatus(AutoHitConfig config) {
        if (this.client == null || this.client.player == null || this.client.world == null) {
            return Text.literal("Not connected");
        }
        if (this.client.isInSingleplayer()) {
            return Text.literal("Single player - " + (config.allowSingleplayer ? "allowed" : "not allowed"));
        }
        ServerInfo info = this.client.getCurrentServerEntry();
        String address = info != null ? info.address : "unknown";
        boolean allowed = info != null && ServerAllowlist.isAllowed(config, info.address);
        return Text.literal("Server: " + address + " - " + (allowed ? "allowed" : "NOT allowed"));
    }

    private int serverStatusColor(AutoHitConfig config) {
        if (this.client == null || this.client.player == null || this.client.world == null) {
            return 0xFFB0B0B0;
        }
        if (this.client.isInSingleplayer()) {
            return config.allowSingleplayer ? 0xFFB6F36B : 0xFFFF6B6B;
        }
        ServerInfo info = this.client.getCurrentServerEntry();
        boolean allowed = info != null && ServerAllowlist.isAllowed(config, info.address);
        return allowed ? 0xFFB6F36B : 0xFFFF6B6B;
    }

    @Override
    public void close() {
        AutoHitConfig.get().save();
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static class CooldownSlider extends SliderWidget {
        CooldownSlider(int x, int y, int width, int height) {
            super(x, y, width, height, Text.empty(), AutoHitConfig.get().cooldownGate / 100.0);
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Text.literal("Cooldown: " + AutoHitConfig.get().cooldownGate + "%"));
        }

        @Override
        protected void applyValue() {
            AutoHitConfig config = AutoHitConfig.get();
            config.cooldownGate = (int) Math.round(this.value * 100.0);
            config.save();
        }
    }

    private static class HumanizerSlider extends SliderWidget {
        HumanizerSlider(int x, int y, int width, int height) {
            super(x, y, width, height, Text.empty(), AutoHitConfig.get().humanize / 100.0);
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            AutoHitConfig config = AutoHitConfig.get();
            int misses = Math.round((100 - config.humanize) * 0.04F);
            this.setMessage(Text.literal("Humanizer: " + config.humanize + "% (misses " + misses + " in 10)"));
        }

        @Override
        protected void applyValue() {
            AutoHitConfig config = AutoHitConfig.get();
            config.humanize = (int) Math.round(this.value * 100.0);
            config.save();
        }
    }
}
