package net.cyvfabric.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.cyvfabric.CyvFabric;
import net.cyvfabric.config.ColorTheme;
import net.cyvfabric.config.CyvClientColorHelper;
import net.cyvfabric.config.CyvClientConfig;
import net.cyvfabric.gui.config.ConfigPanel;
import net.cyvfabric.gui.config.panels.*;
import net.cyvfabric.protocol.ParkourProtocolIntegration;
import net.cyvfabric.util.CyvGui;
import net.cyvfabric.util.GuiUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.jetbrains.annotations.UnknownNullability;

import java.util.ArrayList;

public class GuiModConfig extends CyvGui {
    public int sizeX = 350;
    public int sizeY = 175;
    ArrayList<ConfigPanel> panels = new ArrayList<ConfigPanel>();
    ConfigPanel selectedPanel;
    Window sr;
    SubButton backButton;

    ColorTheme theme;

    float vScroll = 0;
    float scroll = 0;
    int maxScroll = 0;
    boolean scrollClicked = false;

    public GuiModConfig() {
        super("Mod Config");
        sr = Minecraft.getInstance().getWindow();

        this.backButton = new SubButton("Back", sr.getGuiScaledWidth()/2-sizeX/2-4, sr.getGuiScaledHeight()/2-sizeY/2-21);
        this.theme = CyvFabric.theme;

        this.updatePanels();

        maxScroll = (int) Math.max(0, Minecraft.getInstance().font.lineHeight * 2 * Math.ceil(panels.size()) - (sizeY-20));
        if (scroll > maxScroll) scroll = maxScroll;
        if (scroll < 0) scroll = 0;
    }

    @Override
    public void init() {
    }

    @Override
    public void resize(int w, int h) {
        this.onClose();
    }

    @Override
    public void extractRenderState(@UnknownNullability GuiGraphicsExtractor context, int mouseX, int mouseY, float partialTicks) {
        //background
        this.extractTransparentBackground(context);
        this.theme = CyvFabric.theme;

        //draw text
        context.centeredText(font, "CyvFabric Config",
                sr.getGuiScaledWidth()/2, sr.getGuiScaledHeight()/2-sizeY/2-18, 0xFFFFFFFF);

        //draw the menu background
        GuiUtils.drawRoundedRect(context, sr.getGuiScaledWidth()/2-sizeX/2-4, sr.getGuiScaledHeight()/2-sizeY/2-4,
                sr.getGuiScaledWidth()/2+sizeX/2+14, sr.getGuiScaledHeight()/2+sizeY/2+4, 10, theme.background1);

        //buttons
        this.backButton.draw(context, mouseX, mouseY + (int) scroll);

        //begin scissoring (I am a very mature individual who does not have a dirty mind)
        double centerx = sr.getGuiScaledWidth()/2;
        double centery = sr.getGuiScaledHeight()/2;
        double scaleFactor = sr.getGuiScale();

        context.enableScissor(0, (int) (centery - sizeY/2), sr.getScreenWidth(), (int) (centery + sizeY/2));

        for (ConfigPanel p : this.panels) {
            p.draw(context, mouseX, mouseY + (int)scroll, (int)scroll);
        }

        context.disableScissor();

        //draw scrollbar
        int scrollbarHeight = (int) ((sizeY - 8)/(0.01*maxScroll+1));
        if (scroll > maxScroll) scroll = maxScroll;
        if (scroll < 0) scroll = 0;

        int top = sr.getGuiScaledHeight()/2-sizeY/2+4;
        int bottom = sr.getGuiScaledHeight()/2+sizeY/2-4 - scrollbarHeight;
        int amount = (int) (top + (bottom - top) * ((float) scroll/maxScroll));

        if (maxScroll == 0) amount = top;

        //color
        int color = theme.border2;
        if (mouseX > sr.getGuiScaledWidth()/2+sizeX/2+2 && mouseX < sr.getGuiScaledWidth()/2+sizeX/2+8 &&
                mouseY > amount && mouseY < amount+scrollbarHeight) {
            color = theme.border1;
        }

        GuiUtils.drawRoundedRect(context, sr.getGuiScaledWidth()/2+sizeX/2+2, amount,
                sr.getGuiScaledWidth()/2+sizeX/2+8, amount+scrollbarHeight, 3, color);
    }

    @Override
    public void tick() {
        if (this.selectedPanel != null) this.selectedPanel.update();

        //smooth scrolling
        this.scroll += this.vScroll;
        this.vScroll *= 0.75;

        if (scroll > maxScroll) scroll = maxScroll;
        if (scroll < 0) scroll = 0;
    }

    private void updatePanels() {
        this.panels.clear();
        this.scroll = 0;

        int idx = 0;
        panels.add(new ConfigPanelOptionSwitcher<String>(idx++, "color1", "Color 1", CyvClientColorHelper.colorStrings, this) {
            public void onValueChange() {CyvClientColorHelper.setColor1(CyvClientConfig.getString("color1", "aqua"));}});
        panels.add(new ConfigPanelOptionSwitcher<String>(idx++, "color2", "Color 2", CyvClientColorHelper.colorStrings, this){
            public void onValueChange() {CyvClientColorHelper.setColor2(CyvClientConfig.getString("color2", "aqua"));}});
        panels.add(new ConfigPanelOptionSwitcher<String>(idx++, "theme", "Color Theme", ColorTheme.getThemes(), this) {
            public void onValueChange() {CyvFabric.theme = ColorTheme.valueOf(CyvClientConfig.getString("theme", "CYVISPIRIA"));}
        });
        panels.add(new ConfigPanelToggle(idx++, "whiteChat", "Color2 always white in chat", this));
        panels.add(new ConfigPanelIntegerSlider(idx++, "df", "Decimal Precision", 1, 16, this) {
            public void onValueChange() {CyvFabric.df.setMaximumFractionDigits(CyvClientConfig.getInt("df", 5));}});
        panels.add(new ConfigPanelToggle(idx++, "trimZeroes", "Trim Zeroes", this) {
            public void onValueChange() {
                if (CyvClientConfig.getBoolean("trimZeroes", true)) CyvFabric.df.setMinimumFractionDigits(0);
                else CyvFabric.df.setMinimumFractionDigits(CyvClientConfig.getInt("df",5));
        }});
        panels.add(new ConfigPanelEmptySpace(idx++, this));

        //mpk
        panels.add(new ConfigPanelToggle(idx++, "showMilliseconds", "Show Millisecond Timings", this));
        panels.add(new ConfigPanelToggle(idx++, "sendLbChatOffset", "Send Landing Offset", this));
        panels.add(new ConfigPanelToggle(idx++, "sendMmChatOffset", "Send Momentum Offset", this));
        panels.add(new ConfigPanelToggle(idx++, "highlightLanding", "Highlight Landing Blocks", this));
        panels.add(new ConfigPanelToggle(idx++, "highlightLandingCond", "Highlight Landing Conditions", this));
        panels.add(new ConfigPanelToggle(idx++, "momentumPbCancelling", "Momentum PB Cancelling", this));
        panels.add(new ConfigPanelToggle(idx++, "frameBasedAngles", "Frame-based Angles", this));
        panels.add(new ConfigPanelToggle(idx++, "serverLandingBlocks", "Server Landing Blocks", this) {
            public void onValueChange() {
                if (!CyvClientConfig.getBoolean("serverLandingBlocks", true)) ParkourProtocolIntegration.clear();
        }});
        panels.add(new ConfigPanelEmptySpace(idx++, this));

        //inertia
        panels.add(new ConfigPanelToggle(idx++, "inertiaEnabled", "Inertia Listener Enabled", this));
        panels.add(new ConfigPanelIntegerSlider(idx++, "inertiaTick", "Air tick", 1, 12, this));
        panels.add(new ConfigPanelDecimalEntry(idx++, "inertiaMin", "Min Speed", this));
        panels.add(new ConfigPanelDecimalEntry(idx++, "inertiaMax", "Max Speed", this));
        panels.add(new ConfigPanelOptionSwitcher<String>(idx++, "inertiaGroundType", "Ground Type", new String[] {"normal", "ice", "slime"}, this));

        //macro
        panels.add(new ConfigPanelEmptySpace(idx++, this));
        panels.add(new ConfigPanelToggle(idx++, "smoothMacro", "Smooth Macro", this));

        maxScroll = (int) Math.max(0, Minecraft.getInstance().font.lineHeight * 2 * Math.ceil(panels.size()) - (sizeY-20));
        if (scroll > maxScroll) scroll = maxScroll;
        if (scroll < 0) scroll = 0;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
        if (this.scrollClicked) {
            int scrollbarHeight = (int) ((sizeY - 8)/(0.01*maxScroll+1));
            int top = sr.getGuiScaledHeight()/2-sizeY/2+4;
            int bottom = sr.getGuiScaledHeight()/2+sizeY/2-4 - scrollbarHeight;

            scroll = (int) ((float) (click.y() - (sr.getGuiScaledHeight()/2-this.sizeY/2) - scrollbarHeight/2) /(bottom - top) * maxScroll);

            if (scroll > maxScroll) scroll = maxScroll;
            if (scroll < 0) scroll = 0;

            return true;
        }

        if (this.selectedPanel != null) {
            this.selectedPanel.mouseDragged(click.x(), click.y());
            return true;
        }

        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int scrollbarHeight = (int) ((sizeY - 8)/(0.01*maxScroll+1));
        if (scroll > maxScroll) scroll = maxScroll;
        if (scroll < 0) scroll = 0;

        int top = sr.getGuiScaledHeight()/2-sizeY/2+4;
        int bottom = sr.getGuiScaledHeight()/2+sizeY/2-4 - scrollbarHeight;
        int amount = (int) (top + (bottom - top) * ((float) scroll/maxScroll));
        if (maxScroll == 0) amount = top;
        if (mouseX > sr.getGuiScaledWidth()/2+sizeX/2+2 && mouseX < sr.getGuiScaledWidth()/2+sizeX/2+8 &&
                mouseY > amount && mouseY < amount+scrollbarHeight) {
            scrollClicked = true;
        } else scrollClicked = false;

        if ((!scrollClicked) && verticalAmount != 0) {
            vScroll -= verticalAmount * 3;

            return true;
        }

        return false;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        int scrollbarHeight = (int) ((sizeY - 8)/(0.01*maxScroll+1));
        int top = sr.getGuiScaledHeight()/2-sizeY/2+4;
        int bottom = sr.getGuiScaledHeight()/2+sizeY/2-4 - scrollbarHeight;
        int amount = (int) (top + (bottom - top) * ((float) scroll/maxScroll));

        if (click.x() > sr.getGuiScaledWidth()/2+sizeX/2+2 && click.x() < sr.getGuiScaledWidth()/2+sizeX/2+8 &&
                click.y() > amount && click.y() < amount+scrollbarHeight) {
            this.scrollClicked = true;
            return true;
        } else {
            this.scrollClicked = false;
        }

        if (this.backButton.clicked(click)) {
            this.onClose();
            return true;
        }

        if (click.x() < sr.getGuiScaledWidth()/2-sizeX/2-4 || click.x() > sr.getGuiScaledWidth()/2+sizeX/2+14 ||
                click.y() < sr.getGuiScaledHeight()/2-sizeY/2-4 || click.y() > sr.getGuiScaledHeight()/2+sizeY/2+4) {
            this.selectedPanel = null;
            return true;
        }

        for (ConfigPanel p : this.panels) {
            if (p.mouseInBounds(click.x(), click.y()+(int)scroll)) {
                if (this.selectedPanel != null) this.selectedPanel.unselect();

                p.mouseClicked(new MouseButtonEvent(click.x(), click.y()+(int)scroll, click.buttonInfo()), doubled);
                this.selectedPanel = p;
                p.select();
                return true;
            }
        }

        this.selectedPanel = null;
        return false;
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        if (input.codepoint() == InputConstants.KEY_ESCAPE) { //exit the gui
            this.onClose();
            return true;
        }

        if (this.selectedPanel != null) {
            this.selectedPanel.charTyped(input);
            return true;
        }

        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (input.input() == InputConstants.KEY_ESCAPE) {
            if (this.selectedPanel != null) {
                this.selectedPanel.unselect();
                this.selectedPanel = null;
            }
            else this.onClose();
            return true;
        }

        if (this.selectedPanel != null) {
            this.selectedPanel.keyPressed(input);
            return true;
        }

        return false;
    }

    @Override
    public void removed() {
        for (ConfigPanel p : this.panels) p.save();
        this.updatePanels();
    }

    class SubButton {
        String text;
        int x, y;
        int sizeX = 80;
        int sizeY = 15;

        SubButton(String text, int x, int y) {
            this.text = text;
            this.x = x;
            this.y = y;
        }

        void draw(GuiGraphicsExtractor context, int mouseX, int mouseY) {
            boolean mouseDown = (mouseX > x && mouseX < x + sizeX && mouseY > y && mouseY < y + sizeY);
            GuiUtils.drawRoundedRect(context, x, y, x+sizeX, y+sizeY, 5, mouseDown ? theme.highlight : theme.background1);
            context.centeredText(font, this.text, x+sizeX/2, y+sizeY/2-font.lineHeight/2, 0xFFFFFFFF);
        }

        boolean clicked(MouseButtonEvent click) {
            if (!(click.x() > x && click.x() < x+sizeX && click.y() > y && click.y() < y+sizeY && click.button() == 1)) return false;
            else return true;
        }

    }
}
