package vbapasswordunlocker;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.filechooser.FileNameExtensionFilter;


public class Gui {
    static {
        try {
            // OS標準のLook&Feelを設定
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | UnsupportedLookAndFeelException e) {
            e.printStackTrace();
        }
    }

    /**
     * ポップアップで通知メッセージを表示する
     * @param message 表示するメッセージ内容
     */
    public static void showNotifyMessage(String message) {
        JOptionPane.showMessageDialog(null, message);
    }

    /**
     * ポップアップでエラーメッセージを表示する
     * @param message 表示するメッセージ内容
     */
    public static void showErrorMessage(String message) {
        JOptionPane.showMessageDialog(null, message, "エラー", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * ポップアップでYes/Noを求める確認メッセージを表示する
     * @param message 表示するメッセージ内容
     * @return OKの場合は{@code true}、No/Cancelの場合は{@code false}を返す。
     */
    public static boolean showConfirmMessage(String message) {
        int choice = JOptionPane.showConfirmDialog(null, message, "確認", JOptionPane.YES_NO_OPTION);
        return choice == JOptionPane.YES_OPTION ? true : false;
    }

    /**
     * ファイル選択ダイアログを表示する
     * @return 選択したファイルの絶対パス、ユーザーがファイル選択を中止した場合は{@code null}を返す。
    */
    public static String showFileChooser() {        
        // ユーザーのホームディレクトリのパスを取得
        String homeDirPath = System.getProperty("user.home");
        JFileChooser fileChooser = new JFileChooser(homeDirPath);

        // フィルターを作成
        FileNameExtensionFilter filter = new FileNameExtensionFilter("Excelマクロ有効ブック (*.xlsm)", "xlsm");
        fileChooser.setFileFilter(filter);

        // ダイアログを表示
        int selected = fileChooser.showOpenDialog(null);

        // ユーザーがファイルを選択した場合
        if (selected == JFileChooser.APPROVE_OPTION) {
            return fileChooser.getSelectedFile().getAbsolutePath();
        } else {
            // ファイル選択を中止した場合
            return null;
        }
    }

}