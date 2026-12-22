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
    private int cursorTitle = 0;
    private int cursorBody = 0;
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
        this.cursorTitle = this.title.length();
        this.cursorBody = this.body.length();
        this.scrollY = 0;
        repaint();
    }

    protected void paint(Graphics g) {
        width = getWidth();
        height = getHeight();
        Theme t = theme();
        drawBackground(g);
        drawHeader(g, isNew ? "New note" : "Edit note", "Arrows move  # delete  Fire type");

        Font bf = fontBold();
        Font f = fontPlain();
        int x = padding();
        int w = width - padding() * 2;
        int top = headerH() + padding();
        int bottom = height - footerH() - padding();
        int y = top - scrollY;

        y = drawField(g, "Title", title, 0, x, y, w, bf, f, top, bottom);
        y += 6;
        y = drawField(g, "Body", body, 1, x, y, w, bf, f, top, bottom);

        int total = (y - (top - scrollY)) + padding();
        int areaH = bottom - top;
        int maxScroll = Math.max(0, total - areaH);
        if (scrollY > maxScroll) scrollY = maxScroll;
        if (scrollY < 0) scrollY = 0;

        drawScrollbar(g, top, areaH, total);
        drawSoftkeys(g, "Save", "Cancel");
    }

    private int drawField(Graphics g, String label, String value, int fieldIndex, int x, int y, int w, Font labelFont, Font valueFont, int top, int bottom) {
        Theme t = theme();
        boolean sel = (selectedField == fieldIndex);
        int labelH = labelFont.getHeight();
        int lineH = valueFont.getHeight();
        String shown = (value == null) ? "" : value;
        boolean empty = (shown.length() == 0);
        String displayText = empty ? "(empty)" : shown;

        int boxPad = padding();
        int textH = measureWrappedHeight(valueFont, displayText, w - boxPad * 2, lineH);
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
            g.drawString(label, innerX, yy, Graphics.TOP | Graphics.LEFT);
        }
        yy += labelH + 2;
        g.setFont(valueFont);
        g.setColor(sel ? t.highlightText : (empty ? t.textMuted : t.text));
        int cursorPos = (fieldIndex == 0) ? cursorTitle : cursorBody;
        drawWrappedTextWithCursor(g, shown, empty, innerX, yy, innerW, lineH, top, bottom, sel, cursorPos, t);
        return y + boxH;
    }

    private int measureWrappedHeight(Font f, String text, int maxW, int lineH) {
        if (text == null || text.length() == 0) return lineH;
        int lines = 0;
        int start = 0;
        int len = text.length();
        while (start <= len) {
            int nl = text.indexOf('\n', start);
            String segment;
            int nextStart;
            boolean hadNl = (nl != -1);
            if (!hadNl) { segment = text.substring(start); nextStart = len + 1; }
            else { segment = text.substring(start, nl); nextStart = nl + 1; }
            if (segment.length() == 0) {
                lines++;
            } else {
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
            }
            if (!hadNl) break;
            start = nextStart;
            if (start == len) { lines++; break; }
        }
        if (lines == 0) lines = 1;
        return lines * lineH;
    }

    private void drawWrappedTextWithCursor(Graphics g, String text, boolean empty, int x, int y, int maxW, int lineH, int top, int bottom, boolean sel, int cursorPos, Theme t) {
        Font f = g.getFont();
        if (empty) {
            if (y + lineH >= top && y <= bottom) {
                g.drawString("(empty)", x, y, Graphics.TOP | Graphics.LEFT);
                if (sel) drawCaret(g, x, y, lineH, t);
            }
            return;
        }
        int len = text.length();
        if (cursorPos < 0) cursorPos = 0;
        if (cursorPos > len) cursorPos = len;
        int start = 0;
        boolean caretDrawn = false;
        while (start <= len) {
            int nl = text.indexOf('\n', start);
            String segment;
            int nextStart;
            boolean hadNl = (nl != -1);
            if (!hadNl) { segment = text.substring(start); nextStart = len + 1; }
            else { segment = text.substring(start, nl); nextStart = nl + 1; }

            if (segment.length() == 0) {
                if (y + lineH >= top && y <= bottom) {
                    // empty line
                    if (sel && cursorPos == start) { drawCaret(g, x, y, lineH, t); caretDrawn = true; }
                }
                y += lineH;
            } else {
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
                        if (sel && !caretDrawn) {
                            int partStart = start + consumed;
                            int partEnd = start + end;
                            if (cursorPos >= partStart && cursorPos <= partEnd) {
                                int cx = x + f.stringWidth(segment.substring(consumed, cursorPos - start));
                                drawCaret(g, cx, y, lineH, t);
                                caretDrawn = true;
                            }
                        }
                    }
                    y += lineH;
                    consumed = end;
                    while (consumed < segment.length() && segment.charAt(consumed) == ' ') {
                        // cursor could be on a skipped space
                        if (sel && !caretDrawn && cursorPos == start + consumed) {
                            // draw at start of next wrapped line position is tricky; approximate
                        }
                        consumed++;
                    }
                }
            }
            if (!hadNl) break;
            if (sel && !caretDrawn && cursorPos == nl) {
                // caret at end-of-line before newline: draw at end of that visual line
                // approximate: place at end of segment width on previous line
            }
            start = nextStart;
            if (start == len) {
                if (sel && !caretDrawn && cursorPos == len && y + lineH >= top - lineH && y <= bottom + lineH) {
                    drawCaret(g, x, y, lineH, t);
                    caretDrawn = true;
                }
                break;
            }
        }
        if (sel && !caretDrawn) {
            // fallback: draw at end
            String lastLine = lastLineText(text, maxW, f);
            int cx = x + f.stringWidth(lastLine);
            int cy = y - lineH;
            if (cy < top - lineH) cy = top;
            drawCaret(g, cx, cy, lineH, t);
        }
    }

    private String lastLineText(String text, int maxW, Font f) {
        // rough fallback for caret placement
        if (text == null || text.length() == 0) return "";
        int i = text.lastIndexOf('\n');
        String s = (i >= 0) ? text.substring(i + 1) : text;
        while (f.stringWidth(s) > maxW && s.length() > 0) {
            s = s.substring(1);
        }
        return s;
    }

    private void drawCaret(Graphics g, int x, int y, int h, Theme t) {
        g.setColor(t.accent);
        g.drawLine(x, y, x, y + h - 1);
        g.drawLine(x + 1, y, x + 1, y + h - 1);
    }

    private void drawScrollbar(Graphics g, int top, int areaH, int totalH) {
        Theme t = theme();
        if (totalH <= areaH || areaH <= 10) return;
        int trackX = width - 2;
        int thumbH = Math.max(8, areaH * areaH / totalH);
        int maxScroll = Math.max(1, totalH - areaH);
        int thumbY = top + (areaH - thumbH) * scrollY / maxScroll;
        g.setColor(t.border);
        g.fillRect(trackX, top, 2, areaH);
        g.setColor(t.accent);
        g.fillRect(trackX, thumbY, 2, thumbH);
    }

    protected void keyPressed(int keyCode) {
        int action = safeGameAction(keyCode);
        if (action == Canvas.UP) {
            moveVertical(-1);
            repaint();
            return;
        } else if (action == Canvas.DOWN) {
            moveVertical(1);
            repaint();
            return;
        } else if (action == Canvas.LEFT) {
            moveCursor(-1);
            repaint();
            return;
        } else if (action == Canvas.RIGHT) {
            moveCursor(1);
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

        if (keyCode == -8 || keyCode == 8 || keyCode == 127) {
            deleteOneChar();
        }
    }

    protected void keyRepeated(int keyCode) {
        int action = safeGameAction(keyCode);
        if (action == Canvas.LEFT) { moveCursor(-1); repaint(); return; }
        if (action == Canvas.RIGHT) { moveCursor(1); repaint(); return; }
        if (action == Canvas.UP) { moveVertical(-1); repaint(); return; }
        if (action == Canvas.DOWN) { moveVertical(1); repaint(); return; }
        if (keyCode == Canvas.KEY_POUND || keyCode == -8 || keyCode == 8 || keyCode == 127) {
            deleteOneChar();
        }
    }

    private void moveVertical(int dir) {
        if (dir < 0) {
            if (selectedField == 1) {
                // move to title if cursor at start of body line? simple: switch field
                // If at start of body, go to title; else move cursor up one line
                int pos = cursorBody;
                int prevLine = findPrevLineStart(body, pos);
                if (pos == 0) {
                    selectedField = 0;
                    cursorTitle = title.length();
                    scrollY = 0;
                } else {
                    cursorBody = moveCursorVertically(body, pos, -1);
                }
            } else {
                cursorTitle = 0;
            }
        } else {
            if (selectedField == 0) {
                // move down within title? title is usually one line; go to body
                int next = moveCursorVertically(title, cursorTitle, 1);
                if (next == cursorTitle) {
                    selectedField = 1;
                    cursorBody = Math.min(cursorBody, body.length());
                    if (cursorBody == 0) cursorBody = 0;
                } else {
                    cursorTitle = next;
                }
            } else {
                cursorBody = moveCursorVertically(body, cursorBody, 1);
            }
        }
        clampCursors();
        ensureSelectedVisible();
    }

    private void moveCursor(int delta) {
        if (selectedField == 0) {
            cursorTitle += delta;
            if (cursorTitle < 0) cursorTitle = 0;
            if (cursorTitle > title.length()) cursorTitle = title.length();
        } else {
            cursorBody += delta;
            if (cursorBody < 0) cursorBody = 0;
            if (cursorBody > body.length()) cursorBody = body.length();
        }
    }

    private void clampCursors() {
        if (cursorTitle < 0) cursorTitle = 0;
        if (cursorTitle > title.length()) cursorTitle = title.length();
        if (cursorBody < 0) cursorBody = 0;
        if (cursorBody > body.length()) cursorBody = body.length();
    }

    private int findPrevLineStart(String text, int pos) {
        if (text == null || pos <= 0) return 0;
        int prevNl = text.lastIndexOf('\n', pos - 1);
        return prevNl < 0 ? 0 : prevNl + 1;
    }

    private int moveCursorVertically(String text, int pos, int dir) {
        if (text == null) return 0;
        if (dir < 0) {
            // find current line start
            int lineStart = findPrevLineStart(text, pos);
            if (lineStart == 0 && pos == 0) return pos;
            if (pos == lineStart) {
                // at start of a line, go to previous line
                if (lineStart == 0) return 0;
                lineStart = findPrevLineStart(text, lineStart - 1);
            }
            if (lineStart == 0 && pos <= text.indexOf('\n') ) {
                // go to previous line start
            }
            int prevStart;
            if (pos == 0) return 0;
            int curLineStart = currentLineStart(text, pos);
            if (curLineStart == 0) return pos; // already top line
            prevStart = currentLineStart(text, curLineStart - 1);
            int col = pos - curLineStart;
            int prevEnd = curLineStart - 1;
            int prevLen = prevEnd - prevStart;
            return prevStart + Math.min(col, prevLen);
        } else {
            int curLineStart = currentLineStart(text, pos);
            int nextNl = text.indexOf('\n', pos);
            if (nextNl == -1) return pos; // no next line
            int nextStart = nextNl + 1;
            int nextEnd = text.indexOf('\n', nextStart);
            if (nextEnd == -1) nextEnd = text.length();
            int col = pos - curLineStart;
            int nextLen = nextEnd - nextStart;
            return nextStart + Math.min(col, nextLen);
        }
    }

    private int currentLineStart(String text, int pos) {
        if (text == null || pos <= 0) return 0;
        int nl = text.lastIndexOf('\n', pos - 1);
        return nl < 0 ? 0 : nl + 1;
    }

    private void ensureSelectedVisible() {
        // keep selection roughly in view
        if (selectedField == 0) {
            scrollY = 0;
        } else {
            // rough: ensure body area visible
            int top = headerH() + padding();
            int approxTitleH = padding() + fontBold().getHeight() + 2 + Math.max(fontPlain().getHeight(), measureWrappedHeight(fontPlain(), title.length()==0?"(empty)":title, width - padding()*4, fontPlain().getHeight())) + padding() + 6;
            int bodyY = top + approxTitleH;
            int cursorLine = countLinesBefore(body, cursorBody, width - padding()*4, fontPlain());
            int caretY = bodyY + padding() + fontBold().getHeight() + 2 + cursorLine * fontPlain().getHeight();
            int viewTop = headerH() + padding();
            int viewBottom = height - footerH() - padding();
            int absCaret = caretY;
            if (absCaret - scrollY < viewTop) scrollY = absCaret - viewTop;
            if (absCaret - scrollY + fontPlain().getHeight() > viewBottom) scrollY = absCaret + fontPlain().getHeight() - viewBottom;
            if (scrollY < 0) scrollY = 0;
        }
    }

    private int countLinesBefore(String text, int pos, int maxW, Font f) {
        if (text == null || pos <= 0) return 0;
        String sub = text.substring(0, pos);
        // count wrapped lines in sub
        int lines = 0;
        int start = 0;
        int len = sub.length();
        while (start <= len) {
            int nl = sub.indexOf('\n', start);
            String segment;
            boolean hadNl = (nl != -1);
            int nextStart;
            if (!hadNl) { segment = sub.substring(start); nextStart = len + 1; }
            else { segment = sub.substring(start, nl); nextStart = nl + 1; }
            if (segment.length() == 0) {
                lines++;
            } else {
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
                    int lastConsumed = consumed;
                    consumed = end;
                    while (consumed < segment.length() && segment.charAt(consumed) == ' ') consumed++;
                    if (consumed == lastConsumed) break;
                }
            }
            if (!hadNl) break;
            start = nextStart;
            if (start == len) { lines++; break; }
        }
        if (lines == 0) lines = 1;
        return lines - 1;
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
            if (title != null && cursorTitle > 0 && title.length() > 0) {
                if (cursorTitle > title.length()) cursorTitle = title.length();
                title = title.substring(0, cursorTitle - 1) + title.substring(cursorTitle);
                cursorTitle--;
            }
        } else {
            if (body != null && cursorBody > 0 && body.length() > 0) {
                if (cursorBody > body.length()) cursorBody = body.length();
                body = body.substring(0, cursorBody - 1) + body.substring(cursorBody);
                cursorBody--;
            }
        }
        ensureSelectedVisible();
        repaint();
    }

    public void commandAction(Command c, Displayable d) {
        if (d != inputBox) return;
        if (c == inputOk) {
            String val = inputBox.getString();
            if (val == null) val = "";
            if (editingField == 0) {
                title = val;
                cursorTitle = title.length();
            } else if (editingField == 1) {
                body = val;
                cursorBody = body.length();
            }
        }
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
