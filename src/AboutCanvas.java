import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Font;

public class AboutCanvas extends BaseCanvas {
    private int scrollY = 0;
    private int totalHeight = 0;

    public AboutCanvas(NotesMidlet app) {
        super(app);
    }

    public void refresh() {
        scrollY = 0;
        repaint();
    }

    protected void paint(Graphics g) {
        width = getWidth();
        height = getHeight();
        Theme t = theme();
        drawBackground(g);
        drawHeader(g, "About / Keys", "Notes for Tecno T455");

        int x = padding();
        int w = width - padding() * 2;
        int top = headerH() + padding();
        int bottom = height - footerH() - padding();
        int y = top - scrollY;
        Font bf = fontBold();
        Font f = fontPlain();
        Font sf = fontSmall();
        int lh = f.getHeight();

        y = drawBlock(g, "Notes", bf, t.text, x, y, w, top, bottom);
        y = drawBlock(g, "A simple, modern keypad notes app.", f, t.textMuted, x, y, w, top, bottom);
        y += 4;
        y = drawBlock(g, "Developed by Alfred Njobvu", bf, t.accent, x, y, w, top, bottom);
        y += 8;

        y = drawBlock(g, "Keys", bf, t.text, x, y, w, top, bottom);
        y = drawBlock(g, "Up/Down: Move / Scroll", f, t.textMuted, x, y, w, top, bottom);
        y = drawBlock(g, "Left/Right: Move cursor (edit)", f, t.textMuted, x, y, w, top, bottom);
        y = drawBlock(g, "Fire: Open / Edit field", f, t.textMuted, x, y, w, top, bottom);
        y = drawBlock(g, "Left softkey: Options / Save", f, t.textMuted, x, y, w, top, bottom);
        y = drawBlock(g, "Right softkey: Back / Cancel", f, t.textMuted, x, y, w, top, bottom);
        y = drawBlock(g, "#: Delete one character (edit)", f, t.textMuted, x, y, w, top, bottom);
        y = drawBlock(g, "1: New note (list)", f, t.textMuted, x, y, w, top, bottom);
        y = drawBlock(g, "2: Search / Scroll up", f, t.textMuted, x, y, w, top, bottom);
        y = drawBlock(g, "3: Sort (list)", f, t.textMuted, x, y, w, top, bottom);
        y = drawBlock(g, "8: Scroll down (view)", f, t.textMuted, x, y, w, top, bottom);
        y += 8;

        y = drawBlock(g, "Features", bf, t.text, x, y, w, top, bottom);
        y = drawBlock(g, "- Notes with auto-save", f, t.textMuted, x, y, w, top, bottom);
        y = drawBlock(g, "- Search, sort, pin", f, t.textMuted, x, y, w, top, bottom);
        y = drawBlock(g, "- Day/Night/Sepia themes", f, t.textMuted, x, y, w, top, bottom);
        y = drawBlock(g, "- Font size and face settings", f, t.textMuted, x, y, w, top, bottom);
        y = drawBlock(g, "- Export/copy text view", f, t.textMuted, x, y, w, top, bottom);

        totalHeight = (y - (top - scrollY)) + padding();
        drawScrollbar(g, top, bottom - top);
        drawSoftkeys(g, "", "Back");
    }

    private int drawBlock(Graphics g, String text, Font font, int color, int x, int y, int w, int top, int bottom) {
        g.setFont(font);
        g.setColor(color);
        int lineH = font.getHeight();
        // simple wrap
        int start = 0;
        int len = text.length();
        if (len == 0) return y + lineH;
        while (start < len) {
            int end = len;
            while (end > start && font.stringWidth(text.substring(start, end)) > w) {
                int space = text.lastIndexOf(' ', end - 1);
                if (space > start) end = space;
                else end--;
            }
            if (end <= start) end = Math.min(start + 1, len);
            String part = text.substring(start, end).trim();
            if (y + lineH >= top && y <= bottom) {
                g.drawString(part, x, y, Graphics.TOP | Graphics.LEFT);
            }
            y += lineH;
            start = end;
            while (start < len && text.charAt(start) == ' ') start++;
        }
        return y;
    }

    private void drawScrollbar(Graphics g, int top, int areaH) {
        Theme t = theme();
        if (totalHeight <= areaH || areaH <= 10) return;
        int trackX = width - 2;
        int thumbH = Math.max(8, areaH * areaH / totalHeight);
        int maxScroll = Math.max(1, totalHeight - areaH);
        int thumbY = top + (areaH - thumbH) * scrollY / maxScroll;
        g.setColor(t.border);
        g.fillRect(trackX, top, 2, areaH);
        g.setColor(t.accent);
        g.fillRect(trackX, thumbY, 2, thumbH);
    }

    protected void keyPressed(int keyCode) {
        int action = safeGameAction(keyCode);
        int step = Math.max(10, fontPlain().getHeight());
        if (action == Canvas.UP) {
            scrollY -= step;
        } else if (action == Canvas.DOWN) {
            scrollY += step;
        } else if (isRightSoftKey(keyCode) || isLeftSoftKey(keyCode) || action == Canvas.FIRE) {
            app.showList();
            return;
        }
        int areaH = height - headerH() - footerH() - padding() * 2;
        int maxScroll = Math.max(0, totalHeight - areaH);
        if (scrollY < 0) scrollY = 0;
        if (scrollY > maxScroll) scrollY = maxScroll;
        repaint();
    }

    protected void keyRepeated(int keyCode) {
        keyPressed(keyCode);
    }
}
