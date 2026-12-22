import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;

public abstract class BaseCanvas extends Canvas {
    protected NotesMidlet app;
    protected int width;
    protected int height;

    protected BaseCanvas(NotesMidlet app) {
        this.app = app;
        setFullScreenMode(true);
    }

    protected void sizeChanged(int w, int h) {
        width = w;
        height = h;
    }

    protected Theme theme() {
        return app.getTheme();
    }

    protected Font fontPlain() {
        return UiFont.get(app.getSettings().fontFace, app.getSettings().fontSize, Font.STYLE_PLAIN);
    }

    protected Font fontBold() {
        return UiFont.get(app.getSettings().fontFace, app.getSettings().fontSize, Font.STYLE_BOLD);
    }

    protected Font fontSmall() {
        int sz = SettingsStore.FONT_SMALL;
        return UiFont.get(app.getSettings().fontFace, sz, Font.STYLE_PLAIN);
    }

    protected int padding() {
        return app.getSettings().fontSize == SettingsStore.FONT_SMALL ? 4 : 6;
    }

    protected int headerH() {
        Font f = fontBold();
        Font sf = fontSmall();
        return padding() + f.getHeight() + 2 + sf.getHeight() + padding();
    }

    protected int footerH() {
        Font f = fontSmall();
        return f.getHeight() + padding() * 2;
    }

    protected void drawBackground(Graphics g) {
        Theme t = theme();
        g.setColor(t.bg);
        g.fillRect(0, 0, width, height);
    }

    protected void drawHeader(Graphics g, String title, String subtitle) {
        Theme t = theme();
        int hh = headerH();
        g.setColor(t.headerBg);
        g.fillRect(0, 0, width, hh);
        g.setColor(t.border);
        g.drawLine(0, hh - 1, width, hh - 1);

        Font bf = fontBold();
        Font sf = fontSmall();
        g.setFont(bf);
        g.setColor(t.headerText);
        g.drawString(trimToWidth(title, bf, width - padding() * 2), padding(), padding(), Graphics.TOP | Graphics.LEFT);
        if (subtitle != null && subtitle.length() > 0) {
            g.setFont(sf);
            g.setColor(t.textMuted);
            int y = hh - padding() - sf.getHeight();
            g.drawString(trimToWidth(subtitle, sf, width - padding() * 2), padding(), y, Graphics.TOP | Graphics.LEFT);
        }
    }

    protected void drawSoftkeys(Graphics g, String left, String right) {
        Theme t = theme();
        int fh = footerH();
        int y = height - fh;
        g.setColor(t.headerBg);
        g.fillRect(0, y, width, fh);
        g.setColor(t.border);
        g.drawLine(0, y, width, y);
        g.setFont(fontSmall());
        g.setColor(t.textMuted);
        if (left != null && left.length() > 0) {
            g.drawString(left, padding(), y + (fh - fontSmall().getHeight()) / 2, Graphics.TOP | Graphics.LEFT);
        }
        if (right != null && right.length() > 0) {
            g.drawString(right, width - padding(), y + (fh - fontSmall().getHeight()) / 2, Graphics.TOP | Graphics.RIGHT);
        }
    }

    protected String trimToWidth(String s, Font f, int maxW) {
        if (s == null) return "";
        if (f.stringWidth(s) <= maxW) return s;
        String ell = "...";
        int ellW = f.stringWidth(ell);
        int i = s.length();
        while (i > 0 && f.stringWidth(s.substring(0, i)) + ellW > maxW) {
            i--;
        }
        if (i <= 0) return ell;
        return s.substring(0, i) + ell;
    }

    protected void drawWrappedString(Graphics g, String text, int x, int y, int maxW, int maxLines, int lineH, int color) {
        if (text == null) return;
        g.setColor(color);
        Font f = g.getFont();
        int line = 0;
        int start = 0;
        int len = text.length();
        while (start < len && line < maxLines) {
            int nl = text.indexOf('\n', start);
            String segment;
            int nextStart;
            if (nl == -1) {
                segment = text.substring(start);
                nextStart = len;
            } else {
                segment = text.substring(start, nl);
                nextStart = nl + 1;
            }
            if (segment.length() == 0) {
                line++;
                y += lineH;
                start = nextStart;
                continue;
            }
            int consumed = 0;
            while (consumed < segment.length() && line < maxLines) {
                int end = segment.length();
                while (end > consumed && f.stringWidth(segment.substring(consumed, end)) > maxW) {
                    int space = segment.lastIndexOf(' ', end - 1);
                    if (space > consumed) end = space;
                    else end--;
                }
                if (end <= consumed) end = Math.min(consumed + 1, segment.length());
                String part = segment.substring(consumed, end).trim();
                if (part.length() > 0 || consumed == 0) {
                    g.drawString(part, x, y, Graphics.TOP | Graphics.LEFT);
                    line++;
                    y += lineH;
                }
                consumed = end;
                while (consumed < segment.length() && segment.charAt(consumed) == ' ') consumed++;
            }
            start = nextStart;
        }
    }

    protected boolean isLeftSoftKey(int keyCode) {
        int action = 0;
        try { action = getGameAction(keyCode); } catch (Exception e) { action = 0; }
        if (keyCode == -6 || keyCode == -21 || keyCode == 21 || keyCode == 105 || keyCode == -202) return true;
        String name = null;
        try { name = getKeyName(keyCode).toLowerCase(); } catch (Exception e) { name = null; }
        if (name != null) {
            if (name.indexOf("soft") >= 0 && name.indexOf("1") >= 0) return true;
            if (name.indexOf("left") >= 0 && name.indexOf("soft") >= 0) return true;
        }
        // Some devices map left softkey to GAME_A-like; avoid conflict by name check only as fallback.
        return false;
    }

    protected boolean isRightSoftKey(int keyCode) {
        if (keyCode == -7 || keyCode == -22 || keyCode == 22 || keyCode == 106 || keyCode == -203) return true;
        String name = null;
        try { name = getKeyName(keyCode).toLowerCase(); } catch (Exception e) { name = null; }
        if (name != null) {
            if (name.indexOf("soft") >= 0 && name.indexOf("2") >= 0) return true;
            if (name.indexOf("right") >= 0 && name.indexOf("soft") >= 0) return true;
            if (name.indexOf("back") >= 0) return true;
        }
        return false;
    }

    protected int safeGameAction(int keyCode) {
        try { return getGameAction(keyCode); } catch (Exception e) { return 0; }
    }
}
