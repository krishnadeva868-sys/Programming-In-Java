import java.awt.event.*;

/** Shows that @Override turns the misnamed listener method into a compile-time error. */
public class TypoWithOverride extends MouseAdapter {
    @Override public void mouseClick(MouseEvent e) { }     // typo: the real method is mouseClicked
}
