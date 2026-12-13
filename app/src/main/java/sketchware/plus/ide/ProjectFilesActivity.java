package sketchware.plus.ide;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import sketchware.next.R;

/**
 * The project as a file tree, the way the editor works in an IDE.
 *
 * <p>It browses the project directory the build generates (gradle files, AndroidManifest.xml,
 * java, kotlin, res, assets) and opens any file in the app's own code editor, which already
 * highlights Java, Kotlin and XML and runs a syntax check on open.
 *
 * <p>The files under app/src/main are written by the build, so an edit there lasts until the next
 * build; the screen says so instead of letting a user find out the hard way.
 */
public class ProjectFilesActivity extends AppCompatActivity {
    public static final String EXTRA_SC_ID = "sc_id";
    private static final int MAX_ENTRIES = 2000;

    private String scId;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        scId = getIntent().getStringExtra(EXTRA_SC_ID);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.project_files_title);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(12), dp(16), dp(24));
        scroll.addView(content, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);

        TextView note = new TextView(this);
        note.setText(R.string.project_files_note);
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        note.setPadding(0, 0, 0, dp(12));
        content.addView(note);

        File root = projectDir();
        if (root == null || !root.isDirectory()) {
            TextView empty = new TextView(this);
            empty.setText(R.string.project_files_missing);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            content.addView(empty);
            return;
        }

        List<File> files = new ArrayList<>();
        collect(root, files, 0);
        if (files.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(R.string.project_files_missing);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            content.addView(empty);
            return;
        }
        for (File file : files) {
            content.addView(row(root, file));
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private File projectDir() {
        if (scId == null || scId.isEmpty()) {
            return null;
        }
        return new File(a.a.a.wq.d(scId));
    }

    private void collect(File dir, List<File> out, int depth) {
        if (depth > 12 || out.size() >= MAX_ENTRIES) {
            return;
        }
        File[] children = dir.listFiles();
        if (children == null) {
            return;
        }
        Arrays.sort(children, (left, right) -> {
            if (left.isDirectory() != right.isDirectory()) {
                return left.isDirectory() ? -1 : 1;
            }
            return left.getName().compareToIgnoreCase(right.getName());
        });
        for (File child : children) {
            if (out.size() >= MAX_ENTRIES) {
                return;
            }
            String name = child.getName();
            if (child.isDirectory()) {
                if (name.equals("build") || name.equals("bin") || name.equals(".gradle") || name.equals(".git")) {
                    continue;
                }
                collect(child, out, depth + 1);
            } else {
                out.add(child);
            }
        }
    }

    private View row(File root, File file) {
        String path = file.getAbsolutePath().substring(root.getAbsolutePath().length());
        int depth = Math.max(0, path.split(File.separator).length - 1);

        TextView row = new TextView(this);
        row.setText(file.getName());
        row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        row.setTypeface(file.getName().endsWith(".gradle") || file.getName().equals("AndroidManifest.xml")
                ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        row.setPadding(dp(12 * depth), dp(10), 0, dp(10));
        row.setOnClickListener(view -> open(file));
        return row;
    }

    private void open(File file) {
        Intent intent = new Intent(this, mod.hey.studios.code.SrcCodeEditor.class);
        intent.putExtra("content", file.getAbsolutePath());
        intent.putExtra("title", file.getName());
        intent.putExtra("sc_id", scId);
        startActivity(intent);
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }
}
