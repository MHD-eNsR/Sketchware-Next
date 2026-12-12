package mod.agus.jcoderz.editor.manage.block.palette;

import mod.hey.studios.util.Helper;
import sketchware.next.R;
import android.graphics.Color;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;

import dev.aldi.sayuti.block.ExtraBlockFile;
import sketchware.plus.utility.SketchwareUtil;

public class PaletteSelector {

    private final ArrayList<HashMap<String, Object>> list = new ArrayList<>();
    private int start = 9;

    public ArrayList<HashMap<String, Object>> getPaletteSelector() {
        String paletteBlockFile = ExtraBlockFile.getPaletteBlockFile();
        if (!paletteBlockFile.isEmpty()) {
            try {
                JSONArray palettes = new JSONArray(paletteBlockFile);
                for (int i = 0; i < palettes.length(); i++) {
                    JSONObject item = palettes.getJSONObject(i);

                    int color;

                    try {
                        color = Color.parseColor(item.get("color").toString());
                    } catch (IllegalArgumentException e) {
                        SketchwareUtil.toastError(Helper.getResString(R.string.ui_couldn_t_parse_color_of_custom_block_palette) + (i + 1));
                        color = 0xff8a55d7;
                    }

                    setPaletteData(start, item.get("name").toString(), color);
                    start++;
                }
            } catch (JSONException e) {
                SketchwareUtil.toastError(Helper.getResString(R.string.ui_error_occurred_while_loading_custom_block_palett) + e);
            }
        }

        return list;
    }

    public void setPaletteData(int index, String name, int color) {
        HashMap<String, Object> palette = new HashMap<>();
        palette.put("index", index);
        palette.put("text", name);
        palette.put("color", color);
        list.add(palette);
    }
}
