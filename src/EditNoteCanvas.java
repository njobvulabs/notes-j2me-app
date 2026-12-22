import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.TextBox;
import javax.microedition.lcdui.TextField;
import java.util.Vector;

public class EditNoteCanvas extends BaseCanvas implements CommandListener {
    private Note note;
    private boolean isNew;
    private String title;
    private String body;
    private int selectedField = 0; // 0=title,1=body
    private int scrollY = 0;

    private TextBox inputBox;
    private Command inputOk;
    private Command inputCancel;
    private int editingField = -1;

    public EditNoteCanvas(NotesMidlet app) {
        super(app);
    }

    public void begin(Note note, boolean isNew) {
        this.note = note;
        this.isNew = isNew;
        this.title = note.title == null ? "" : note.title;
        this.body = note.body == null ? "" : note.body;
        this.selectedField = 0;
        this.scrollY = 0;
        repaint();
    }

    protected void paint(Graphics g) {
        width = getWidth();
        height = getHeight();
        Theme t = theme();
        drawBackground(g);
        drawHeader(g, isNew ? "New note" : "Edit note", "Fire=type  #=delete char");

        Font bf = fontBold();
        Font f = fontPlain();
        Font sf = fontSmall();
        int x = padding();
        int w = width - padding() * 2;
        int top = headerH() + padding();
        int bottom = height - footerH() - padding();
        int y = top - scrollY;

        // Title block
        y = drawField(g, "Title", title, 0, x, y, w, bf, f, top, bottom);
        y += 6;
        // Body block
        y = drawField(g, "Body", body, 1, x, y, w, bf, f, top, bottom);

        int total = (y - (top - scrollY)) + padding();
        int areaH = bottom - top;
        if (scrollY > Math.max(0, total - areaH)) scrollY = Math.max(0, total - areaH);
        if (scrollY < 0) scrollY = 0;

        // mini help
        g.setFont(sf);
        g.setColor(t.textMuted);
        // no extra hint text on normal screens except header subtitle

        drawSoftkeys(g, "Save", "Cancel");
    }

    private int drawField(Graphics g, String label, String value, int fieldIndex, int x, int y, int w, Font labelFont, Font valueFont, int top, int bottom) {
        Theme t = theme();
        boolean sel = (selectedField == fieldIndex);
        int labelH = labelFont.getHeight();
        int lineH = valueFont.getHeight();
        String shown = (value == null) ? "" : value;
        if (shown.length() == 0) shown = "(empty)";

        int boxPad = padding();
        int textH = measureWrappedHeight(valueFont, shown, w - boxPad * 2, lineH);
        if (textH < lineH) textH = lineH;
        int boxH = boxPad + labelH + 2 + textH + boxPad;
        if (sel) {
            g.setColor(t.highlight);
            g.fillRect(x, y, w, boxH);
            g.setColor(t.accent);
            g.drawRect(x, y, w - 1, boxH - 1);
        } else {
            g.setColor(t.surface);
            g.fillRect(x, y, w, boxH);
            g.setColor(t.border);
            g.drawRect(x, y, w - 1, boxH - 1);
        }

        int innerX = x + boxPad;
        int innerW = w - boxPad * 2;
        int yy = y + boxPad;
        if (yy + labelH >= top && yy <= bottom) {
            g.setFont(labelFont);
            g.setColor(sel ? t.highlightText : t.text);
            g.drawString(label + (sel ? " [editing]" : ""), innerX, yy, Graphics.TOP | Graphics.LEFT);
        }
        yy += labelH + 2;
        g.setFont(valueFont);
        g.setColor(sel ? t.highlightText : ((value == null || value.length() == 0) ? t.textMuted : t.text));
        drawWrappedText(g, shown, innerX, yy, innerW, lineH, top, bottom);
        return y + boxH;
    }

    private int measureWrappedHeight(Font f, String text, int maxW, int lineH) {
        if (text == null || text.length() == 0) return lineH;
        int lines = 0;
        int start = 0;
        int len = text.length();
        while (start < len) {
            int nl = text.indexOf('\n', start);
            String segment;
            int nextStart;
            if (nl == -1) { segment = text.substring(start); nextStart = len; }
            else { segment = text.substring(start, nl); nextStart = nl + 1; }
            if (segment.length() == 0) { lines++; start = nextStart; continue; }
            int consumed = 0;
            while (consumed < segment.length()) {
                int end = segment.length();
                while (end > consumed && f.stringWidth(segment.substring(consumed, end)) > maxW) {
                    int space = segment.lastIndexOf(' ', end - 1);
                    if (space > consumed) end = space;
                    else end--;
                }
                if (end <= consumed) end = Math.min(consumed + 1, segment.length());
                lines++;
                consumed = end;
                while (consumed < segment.length() && segment.charAt(consumed) == ' ') consumed++;
            }
            start = nextStart;
        }
        if (lines == 0) lines = 1;
        return lines * lineH;
    }

    private void drawWrappedText(Graphics g, String text, int x, int y, int maxW, int lineH, int top, int bottom) {
        Font f = g.getFont();
        if (text == null) return;
        int start = 0;
        int len = text.length();
        while (start < len) {
            int nl = text.indexOf('\n', start);
            String segment;
            int nextStart;
            if (nl == -1) { segment = text.substring(start); nextStart = len; }
            else { segment = text.substring(start, nl); nextStart = nl + 1; }
            if (segment.length() == 0) { y += lineH; start = nextStart; continue; }
            int consumed = 0;
            while (consumed < segment.length()) {
                int end = segment.length();
                while (end > consumed && f.stringWidth(segment.substring(consumed, end)) > maxW) {
                    int space = segment.lastIndexOf(' ', end - 1);
                    if (space > consumed) end = space;
                    else end--;
                }
                if (end <= consumed) end = Math.min(consumed + 1, segment.length());
                String part = segment.substring(consumed, end);
                if (y + lineH >= top && y <= bottom) {
                    g.drawString(part, x, y, Graphics.TOP | Graphics.LEFT);
                }
                y += lineH;
                consumed = end;
                while (consumed < segment.length() && segment.charAt(consumed) == ' ') consumed++;
            }
            start = nextStart;
        }
    }

    protected void keyPressed(int keyCode) {
        int action = safeGameAction(keyCode);
        if (action == Canvas.UP) {
            selectedField = 0;
            scrollY = 0;
            repaint();
            return;
        } else if (action == Canvas.DOWN) {
            selectedField = 1;
            ensureSelectedVisible();
            repaint();
            return;
        } else if (action == Canvas.FIRE) {
            openInputForSelected();
            return;
        } else if (keyCode == Canvas.KEY_POUND) {
            deleteOneChar();
            return;
        } else if (isLeftSoftKey(keyCode)) {
            saveAndClose();
            return;
        } else if (isRightSoftKey(keyCode)) {
            cancelAndClose();
            return;
        }

        // Allow direct delete via common clear keycodes on some devices
        if (keyCode == -8 || keyCode == 8 || keyCode == 127) {
            deleteOneChar();
            return;
        }
    }

    protected void keyRepeated(int keyCode) {
        if (keyCode == Canvas.KEY_POUND || keyCode == -8 || keyCode == 8 || keyCode == 127) {
            deleteOneChar();
        }
    }

    private void ensureSelectedVisible() {
        // simple: when body selected, nudge scroll down a bit
        if (selectedField == 1) {
            scrollY = Math.max(scrollY, headerH());
        }
    }

    private void openInputForSelected() {
        editingField = selectedField;
        String initial = (editingField == 0) ? title : body;
        String label = (editingField == 0) ? "Edit title" : "Edit body";
        int max = (editingField == 0) ? 64 : 4096;
        inputBox = new TextBox(label, initial == null ? "" : initial, max, TextField.ANY);
        inputOk = new Command("OK", Command.OK, 1);
        inputCancel = new Command("Cancel", Command.CANCEL, 2);
        inputBox.addCommand(inputOk);
        inputBox.addCommand(inputCancel);
        inputBox.setCommandListener(this);
        app.getDisplay().setCurrent(inputBox);
    }

    private void deleteOneChar() {
        if (selectedField == 0) {
            if (title != null && title.length() > 0) {
                title = title.substring(0, title.length() - 1);
            }
        } else {
            if (body != null && body.length() > 0) {
                body = body.substring(0, body.length() - 1);
            }
        }
        repaint();
    }

    public void commandAction(Command c, Displayable d) {
        if (d != inputBox) return;
        if (c == inputOk) {
            String val = inputBox.getString();
            if (val == null) val = "";
            if (editingField == 0) title = val;
            else if (editingField == 1) body = val;
        }
        // cancel keeps old value
        editingField = -1;
        app.getDisplay().setCurrent(this);
        repaint();
    }

    private void saveAndClose() {
        note.title = title == null ? "" : title.trim();
        note.body = body == null ? "" : body;
        note.updatedAt = System.currentTimeMillis();
        if (note.createdAt == 0) note.createdAt = note.updatedAt;
        if (isNew) {
            // only add if not already present
            boolean exists = false;
            Vector notes = app.getNotes();
            for (int i = 0; i < notes.size(); i++) {
                Note n = (Note) notes.elementAt(i);
                if (n == note || (n.id != null && n.id.equals(note.id))) { exists = true; break; }
            }
            if (!exists) {
                app.getNotes().insertElementAt(note, 0);
            }
        }
        app.saveAll();
        app.showNote(note);
    }

    private void cancelAndClose() {
        if (isNew) {
            app.showList();
        } else {
            app.showNote(note);
        }
    }
}
