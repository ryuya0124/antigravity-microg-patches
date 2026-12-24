import com.reandroid.apk.ApkBundle;
import java.io.File;

class Merge {
    public static void main(String[] args) throws Exception {
        var bundle = new ApkBundle();
        bundle.loadApkDirectory(new File(args[0]), false);
        try (var module = bundle.mergeModules(true);
             var writer = module.createApkFileWriter(new File(args[1]))) {
            writer.write();
        }
    }
}
