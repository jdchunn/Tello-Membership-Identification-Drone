package tello;
import tellolib.camera.FaceDetection;
import tellolib.camera.TelloCamera;
import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class Console {
    private static JTextPane consolePane;
    private static StyledDocument doc;
    private static final SimpleAttributeSet defaultStyle = new SimpleAttributeSet();

    static {
        StyleConstants.setFontSize(defaultStyle, 16);
        StyleConstants.setFontFamily(defaultStyle, "Monospaced");
    }

    // Initialize once (usually during UI setup)
    public static void initialize(JTextPane pane) {
        consolePane = pane;
        consolePane.setEditable(false);
        doc = consolePane.getStyledDocument();
    }

    public static void println(String text) {
        append(text + "\n");
    }

    public static void print(String text) {
        append(text);
    }

    public static void append(String text) {
        if (consolePane == null || doc == null) return;
        try {

            doc.insertString(doc.getLength(), text, defaultStyle);
            doc.insertString(doc.getLength(),"\n"+"-----------------------------------------"+"\n",defaultStyle);
            consolePane.setCaretPosition(doc.getLength());
        } catch (BadLocationException e) {
            e.printStackTrace();
        }
    }

    public static void appendCentered(String text) {
        if (consolePane == null || doc == null) return;

        SimpleAttributeSet centered = new SimpleAttributeSet(defaultStyle);
        StyleConstants.setAlignment(centered, StyleConstants.ALIGN_CENTER);
        try {
            int start = doc.getLength();
            doc.insertString(start, text + "\n", centered);
            doc.setParagraphAttributes(start, text.length(), centered, false);
            consolePane.setCaretPosition(doc.getLength());

        } catch (BadLocationException e) {
            e.printStackTrace();
        }
    }

    public static void lineBreak() {
        println("-----------------------------------------");
    }

    public static void clear() {
        if (consolePane != null) {
            consolePane.setText("");
        }
    }

}
