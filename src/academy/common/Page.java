package academy.common;

import javax.swing.JComponent;

/**
 * One screen inside a role window (e.g. "Manage Attendance").
 */
public interface Page {

    /** The Swing panel to show. */
    JComponent getComponent();

    /** Reload data from DataStore. Called every time the page is opened. */
    void refresh();
}
