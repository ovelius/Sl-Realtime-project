package se.poochoo.DepartureDialog;

/**
 * Created by Theo on 2013-10-02.
 */
public class ListViewRow {

    private String dialogTimeTextString;
    private String dialogMessageTextString;
    private String dialogDebugTextString;


    public String getdialogTimeTextString() {
        return dialogTimeTextString;
    }

    public void setdialogTimeTextString(String dialogTimeTextString) {
        this.dialogTimeTextString = dialogTimeTextString;
    }

    public String getdialogMessageTextString() {
        return dialogMessageTextString;
    }

    public void setdialogMessageTextString(String dialogMessageTextString) {
        this.dialogMessageTextString = dialogMessageTextString;
    }

    public String getdialogDebugTextString() {
        return dialogDebugTextString;
    }

    public void setdialogDebugTextString(String dialogDebugTextString) {
        this.dialogDebugTextString = dialogDebugTextString;
    }

    @Override
    public String toString() {
        return "[ dialogTimeTextString=" + dialogTimeTextString + ", dialogMessageTextString=" +
                dialogMessageTextString + " , dialogDebugTextString=" + dialogDebugTextString + "]";
    }

}
