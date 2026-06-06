package vbapasswordunlocker;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.NoSuchElementException;


public class Main {
    private final static String APP_VERSION = "1.0.0";

    public static void main(String[] args) {
        System.out.println("vba password unlocker / version " + APP_VERSION);

        // 対象ファイルを選択
        System.out.println("対象ファイルを選択してください");
        String sourceFilePath = Gui.showFileChooser();
        if (sourceFilePath == null){
            System.err.println("ファイル選択はキャンセルされました");
            System.exit(1);
        }
        System.out.println("選択されたファイル：" + sourceFilePath);
        
        // ファイルを複製してVBAパスワード解除用ファイルを作成する
        String targetFilePath = createCopyTargetFile(sourceFilePath);
        if (targetFilePath == null){
            String message = "ファイルがコピーできませんでした";
            System.err.println(message);
            Gui.showErrorMessage(message);
            System.exit(1);
        }
        System.out.println("複製後ファイル：" + targetFilePath);

        // VBAパスワードを解除する
        try{
            unlockVbaPassword(targetFilePath);
        } catch (IOException | NoSuchElementException e) {
            System.err.println(e.getMessage());
            Gui.showErrorMessage(e.getMessage());
            System.exit(1);
        }
        
        // 完了メッセージを表示する
        String message = """
        VBAパスワードを解除しました。
        %s

        VBAプロジェクトのプロパティを開き「プロジェクトを表示用にロックする」のチェックを外してください。
        その後、一度Excelファイルを保存してください。

        不正なキーを含んでいる旨の警告や、予期せぬエラーの発生が表示されますが、「はい」または「OK」で続行してください。
        """.formatted(Paths.get(targetFilePath).getFileName());
        System.out.println(message);
        Gui.showNotifyMessage(message);
    }


    /**
     * 対象ファイルのコピーを作成する
     * @param sourceFilePath コピーを作成する対象ファイル
     * @return コピーとして新規作成したファイルのパス、コピーに失敗した場合は{@code null}を返す。
     */
    private static String createCopyTargetFile(String sourceFilePath) {
        // コピーを作成する対象ファイル
        Path sourcePath = Paths.get(sourceFilePath);

        // コピー先のファイル名はunlocked-プレフィックスを付与する
        Path targetPath = sourcePath.resolveSibling("unlocked-" + sourcePath.getFileName()); 

        // ファイルコピーを実行する
        try {
            try{    
                Files.copy(sourcePath, targetPath);
            } catch (FileAlreadyExistsException e) {
                // 同名のファイルが既に存在していた時は、上書きしてよいか確認する。
                String message = targetPath.getFileName() + " は既に存在しています。\n上書きしてよろしいですか？";
                boolean isOverride = Gui.showConfirmMessage(message);
                if (!isOverride) {
                    return null;
                }

                // ファイルを上書きコピーする
                Files.copy(sourcePath, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            System.err.println("ファイルのコピーに失敗しました：" + e.getMessage());
            e.printStackTrace();   
            return null;
        }
        
        // コピーされたファイルの絶対パスを返す。
        return targetPath.toAbsolutePath().toString();
    }

    
    /**
     * VBAパスワードを解除する
     * @param targetFilePath 対象Excelファイル
     * @throws IOException Excelファイル内にVBAProjectファイルが存在しない場合
     * @throws NoSuchElementException 一致するbyte型配列のインデックスが見つからない場合
     */
    private static void unlockVbaPassword(String targetFilePath) throws IOException, NoSuchElementException {
        final byte[] SEARCH_TARGET = {(byte)0x44, (byte)0x50, (byte)0x42, (byte)0x3D, (byte)0x22}; // 検索対象 DPB="
        final byte[] REPLACEMENT = {(byte)0x44, (byte)0x50, (byte)0xFF, (byte)0x3D, (byte)0x22}; // 置換バイナリ列

        Path targetPath = Paths.get(targetFilePath); //対象ファイルパス

        // Zipファイルとしてオープン
        try (FileSystem xlsmFile = FileSystems.newFileSystem(targetPath, (ClassLoader) null)) {     

            // Zip内の対象ファイルへのパスを取得
            Path vbaProjectPath = xlsmFile.getPath("/xl/vbaProject.bin");
            if (!Files.exists(vbaProjectPath)) {
                throw new IOException("VBAProjectファイルが見つかりませんでした");
            }

            // ファイルの中身をbyte型の配列として全てメモリに読み込む
            byte[] vbaProjectFileBytes = Files.readAllBytes(vbaProjectPath);

            // ファイル後方からバイナリがマッチする位置を検索する
            int index = lastIndexOf(vbaProjectFileBytes, SEARCH_TARGET, vbaProjectFileBytes.length - SEARCH_TARGET.length);

            // バイナリがマッチする位置が見つかったら置換処理を行う
            if (index != -1) {
                // 元のbyte型配列をそのまま書き換える
                System.arraycopy(REPLACEMENT, 0, vbaProjectFileBytes, index, REPLACEMENT.length);
                System.out.println("インデックス：" + index + "のバイナリを置換しました");

                // 置換したVBAProjectファイルを保存する
                Files.write(vbaProjectPath, vbaProjectFileBytes);
            } else {
                throw new NoSuchElementException("DPBパラメータが見つかりませんでした");
            }
              
        } catch (IOException | NoSuchElementException e) {
            // スタックトレースだけ出力して、mainメソッドに返す。
            e.printStackTrace();
            throw e;
        }
    }


    /**
     * byte型の配列を後方から検索し、最初に見つかった位置のインデックスを返す
     * @param source 検索対象バイナリ
     * @param target 検索キーワード
     * @param fromIndex 検索開始位置
     * @return マッチしたインデックス、マッチしなければ{@code -1}を返す。
     */
    private static int lastIndexOf(byte[] source, byte[] target, int fromIndex) {
        // 検索対象とキーワードが無い場合は一致なしで返す
        if (source == null || target == null) return -1;

        // 検索キーワードが0バイトの時は検索開始位置をそのまま返す
        if (target.length == 0) return fromIndex;

        // 検索開始位置が配列の範囲を超えないように補正
        int start = Math.min(fromIndex, source.length - target.length);

        // 後方から検索を開始
        outer:
        for (int i = start; i >= 0; i--) {
            for (int j = 0; j < target.length; j++) {
                if (source[i + j] != target[j]) {
                    continue outer; // マッチしない場合は、さらに前の位置の検索へ移る。
                }
            }
            return i; // マッチしたらその時のインデックスを返す
        }
        return -1; // 最後までマッチしなかった場合は-1を返す
    }
}
