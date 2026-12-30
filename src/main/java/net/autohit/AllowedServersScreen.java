package net.autohit;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/**
 * The list of server addresses AutoHit is allowed to work on.
 * Type an address in the field and press Add; press an address to remove it.
 * The field is a normal Minecraft text field, so a physical keyboard types into it.
 */
public class AllowedServersScreen extends Screen {
    private static final int PER_PAGE = 4;

    private final Screen parent;
    private int page;
    private TextFieldWidget addressField;
    private String feedback = "";

    public AllowedServersScreen(Screen parent) {
        super(Text.literal("Allowed servers"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        AutoHitConfig config = AutoHitConfig.get();
        int pageCount = Math.max(1, (config.allowedServers.size() + PER_PAGE - 1) / PER_PAGE);
        if (page >= pageCount) {
            page = pageCount - 1;
        }
        if (page < 0) {
            page = 0;
        }

        int gridWidth = Math.min(this.width - 20, 330);
        int left = (this.width - gridWidth) / 2;

        this.addressField = new TextFieldWidget(this.textRenderer, left, 70, gridWidth - 52, 20, Text.literal("Server address"));
        this.addressField.setMaxLength(128);
        this.addressField.setPlaceholder(Text.literal("play.example.com or 192.168.1.50:25565"));
        this.addDrawableChild(this.addressField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Add"), button -> addAddress())
                .dimensions(left + gridWidth - 48, 70, 48, 20).build());

        int y = 96;
        int start = page * PER_PAGE;
        for (int i = start; i < start + PER_PAGE && i < config.allowedServers.size(); i++) {
            String entry = config.allowedServers.get(i);
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Remove  " + entry), button -> removeAddress(entry))
                    .dimensions(left, y, gridWidth, 20).build());
            y += 22;
        }

        if (pageCount > 1) {
            int half = (gridWidth - 6) / 2;
            int pagerY = 96 + PER_PAGE * 22 + 2;
            ButtonWidget prev = ButtonWidget.builder(Text.literal("< Prev"), button -> {
                page--;
                this.clearAndInit();
            }).dimensions(left, pagerY, half, 18).build();
            prev.active = page > 0;
            this.addDrawableChild(prev);
            ButtonWidget next = ButtonWidget.builder(Text.literal("Next >"), button -> {
                page++;
                this.clearAndInit();
            }).dimensions(left + half + 6, pagerY, half, 18).build();
            next.active = page < pageCount - 1;
            this.addDrawableChild(next);
        }

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> this.close())
                .dimensions(this.width / 2 - 60, this.height - 26, 120, 18).build());
    }

    private void addAddress() {
        String raw = this.addressField.getText().trim();
        String normalized = ServerAllowlist.normalize(raw);
        if (normalized.isEmpty()) {
            this.feedback = "Type an address first.";
            return;
        }
        AutoHitConfig config = AutoHitConfig.get();
        for (String existing : config.allowedServers) {
            if (ServerAllowlist.normalize(existing).equals(normalized)) {
                this.feedback = "That address is already in the list.";
                this.addressField.setText("");
                return;
            }
        }
        config.allowedServers.add(normalized);
        config.save();
        this.addressField.setText("");
        this.feedback = "Added " + normalized + " - it works there right away.";
        this.page = (config.allowedServers.size() - 1) / PER_PAGE;
        this.clearAndInit();
    }

    private void removeAddress(String entry) {
        AutoHitConfig config = AutoHitConfig.get();
        config.allowedServers.remove(entry);
        config.save();
        this.feedback = "Removed " + entry + ".";
        this.clearAndInit();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int gridWidth = Math.min(this.width - 20, 330);
        int left = (this.width - gridWidth) / 2;

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 8, 0xFFFFFFFF);
        context.drawWrappedText(this.textRenderer,
                Text.literal("AutoHit only works on the addresses listed here. In multiplayer, type the address exactly as it is in your server list - add the port when it is not 25565. Use *.yourdomain.com to allow every subdomain."),
                left, 22, gridWidth, 0xFFB0B0B0, false);

        AutoHitConfig config = AutoHitConfig.get();
        if (config.allowedServers.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("No servers allowed yet."),
                    this.width / 2, 106, 0xFFB0B0B0);
        }
        if (!this.feedback.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(this.feedback),
                    this.width / 2, this.height - 40, 0xFFB6F36B);
        }
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
