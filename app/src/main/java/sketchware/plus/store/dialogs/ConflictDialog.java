package sketchware.plus.store.dialogs;

import sketchware.next.R;
import mod.hey.studios.util.Helper;
import android.content.Context;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class ConflictDialog {

    public enum ConflictAction {
        REPLACE,
        SKIP,
        RENAME
    }

    public interface OnConflictResolvedListener {
        void onResolved(ConflictAction action);
    }

    public static void show(Context context, String itemName, OnConflictResolvedListener listener) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(Helper.getResString(R.string.ui_item_already_exists))
                .setMessage(Helper.getResString(R.string.ui_a_pack_or_item_named) + itemName + "' already exists in your Sketchware library. How would you like to proceed?")
                .setPositiveButton(Helper.getResString(R.string.ui_replace),  (dialog, which) -> {
                    if (listener != null) listener.onResolved(ConflictAction.REPLACE);
                })
                .setNegativeButton(Helper.getResString(R.string.ui_rename),  (dialog, which) -> {
                    if (listener != null) listener.onResolved(ConflictAction.RENAME);
                })
                .setNeutralButton(Helper.getResString(R.string.ui_skip),  (dialog, which) -> {
                    if (listener != null) listener.onResolved(ConflictAction.SKIP);
                })
                .setCancelable(false)
                .show();
    }
}
