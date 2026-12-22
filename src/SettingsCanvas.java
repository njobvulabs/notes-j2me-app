import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Font;

public class SettingsCanvas extends BaseCanvas {
    private int selected = 0;
    private String[] labels;

    public SettingsCanvas(NotesMidlet app) {
        super(app);
        labels = new String[] { "Theme", "Font size", "Font face", "Sort notes" };
    }

    public void refresh() {
        repaint();
    }

    protected void paint(Graphics g) {
        width = getWidth();
        height = getHeight();
        Theme t = theme();
        drawBackground(g);
        drawHeader(g, "Settings", "Customize look and behavior");

        Font f = fontPlain();
        Font bf = fontBold();
        int y = headerH() + padding();
        int labelH = bf.getHeight();
        int valH = f.getHeight();
        int rowH = padding() + labelH + 2 + valH + padding();
        int x = padding();
        int w = width - padding() * 2;

        for (int i = 0; i < labels.length; i++) {
            boolean sel = (i == selected);
            if (sel) {
                g.setColor(t.highlight);
                g.fillRect(x, y, w, rowH);
                g.setColor(t.accent);
                g.drawRect(x, y, w - 1, rowH - 1);
            } else {
                g.setColor(t.surface);
                g.fillRect(x, y, w, rowH);
                g.setColor(t.border);
                g.drawRect(x, y, w - 1, rowH - 1);
            }

            int innerX = x + padding();
            int innerW = w - padding() * 2;
            int labelY = y + padding();
            int valY = labelY + labelH + 2;

            g.setFont(bf);
            g.setColor(sel ? t.highlightText : t.text);
            g.drawString(trimToWidth(labels[i], bf, innerW), innerX, labelY, Graphics.TOP | Graphics.LEFT);

            g.setFont(f);
            g.setColor(sel ? t.highlightText : t.textMuted);
            String val = valueFor(i);
            // draw value on its own line to avoid overlap/shadowing on small screens
            int avail = innerW - 12;
            if (avail < 20) avail = innerW;
            g.drawString(trimToWidth(val, f, avail), innerX, valY, Graphics.TOP | Graphics.LEFT);

            // small change arrows for clarity
            g.setColor(sel ? t.highlightText : t.accent);
            g.drawString("<", x + w - padding() - f.stringWidth(">") - 6 - f.stringWidth("<"), valY, Graphics.TOP | Graphics.LEFT);
            g.drawString(">", x + w - padding() - f.stringWidth(">"), valY, Graphics.TOP | Graphics.LEFT);

            y += rowH + 4;
        }

        drawSoftkeys(g, null, null); 
    }

    private String valueFor(int idx) {
        SettingsStore s = app.getSettings();
        switch (idx) {
            case 0: return Theme.nameForId(s.theme);
            case 1: return UiFont.sizeName(s.fontSize);
            case 2: return UiFont.faceName(s.fontFace);
            case 3:
                if (s.sortMode == SettingsStore.SORT_TITLE) return "Title";
                if (s.sortMode == SettingsStore.SORT_OLDEST) return "Oldest";
                return "Last updated";
            default: return "";
        }
    }

    protected void keyPressed(int keyCode) {
        int action = safeGameAction(keyCode);
        if (action == Canvas.UP) {
            selected--;
            if (selected < 0) selected = labels.length - 1;
        } else if (action == Canvas.DOWN) {
            selected++;
            if (selected >= labels.length) selected = 0;
        } else if (action == Canvas.LEFT) {
            changeValue(-1);
        } else if (action == Canvas.RIGHT || action == Canvas.FIRE || isLeftSoftKey(keyCode)) {
            changeValue(1);
        } else if (isRightSoftKey(keyCode)) {
            app.saveAll();
            app.showList();
            return;
        }
        repaint();
    }

    private void changeValue(int dir) {
        SettingsStore s = app.getSettings();
        switch (selected) {
            case 0:
                s.theme += dir;
                if (s.theme < 0) s.theme = 2;
                if (s.theme > 2) s.theme = 0;
                break;
            case 1:
                s.fontSize += dir;
                if (s.fontSize < 0) s.fontSize = 1;
                if (s.fontSize > 1) s.fontSize = 0;
                break;
            case 2:
                s.fontFace += dir;
                if (s.fontFace < 0) s.fontFace = 2;
                if (s.fontFace > 2) s.fontFace = 0;
                break;
            case 3:
                s.sortMode += dir;
                if (s.sortMode < 0) s.sortMode = 2;
                if (s.sortMode > 2) s.sortMode = 0;
                break;
        }
        app.saveAll();
    }
}
