import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;

public class Theme {
    public static final int DAY = 0;
    public static final int NIGHT = 1;
    public static final int SEPIA = 2;

    public int id;
    public int bg;
    public int surface;
    public int surfaceAlt;
    public int text;
    public int textMuted;
    public int accent;
    public int accentText;
    public int headerBg;
    public int headerText;
    public int border;
    public int highlight;
    public int highlightText;
    public int danger;

    public static Theme forId(int id) {
        Theme t = new Theme();
        t.id = id;
        if (id == NIGHT) {
            // Modern dark theme aligned with other J2ME apps
            t.bg = 0x111111;
            t.surface = 0x1B1B1B;
            t.surfaceAlt = 0x242424;
            t.text = 0xF0F0F0;
            t.textMuted = 0xB8B8B8;
            t.accent = 0x6FA8DC;
            t.accentText = 0x111111;
            t.headerBg = 0x2A2A2A;
            t.headerText = 0xFFFFFF;
            t.border = 0x333333;
            t.highlight = 0x3A6EA5;
            t.highlightText = 0xFFFFFF;
            t.danger = 0xFF7A7A;
        } else if (id == SEPIA) {
            t.bg = 0xF4ECD8;
            t.surface = 0xFBF6EA;
            t.surfaceAlt = 0xEFE4C8;
            t.text = 0x3B2F1E;
            t.textMuted = 0x6E5A42;
            t.accent = 0xA06A2C;
            t.accentText = 0xFFF9EF;
            t.headerBg = 0xE8D8B5;
            t.headerText = 0x3B2F1E;
            t.border = 0xD3C29A;
            t.highlight = 0xD9C28A;
            t.highlightText = 0x2E2416;
            t.danger = 0xA0402A;
        } else {
            t.bg = 0xF6F7FB;
            t.surface = 0xFFFFFF;
            t.surfaceAlt = 0xEEF2F8;
            t.text = 0x1E2430;
            t.textMuted = 0x5E6B7D;
            t.accent = 0x2F6FED;
            t.accentText = 0xFFFFFF;
            t.headerBg = 0xEAF0FA;
            t.headerText = 0x1E2430;
            t.border = 0xD6DEEA;
            t.highlight = 0xD7E6FF;
            t.highlightText = 0x102033;
            t.danger = 0xC0392B;
        }
        return t;
    }

    public static String nameForId(int id) {
        switch (id) {
            case NIGHT: return "Night";
            case SEPIA: return "Sepia";
            default: return "Day";
        }
    }
}
