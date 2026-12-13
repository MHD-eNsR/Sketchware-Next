package com.besome.sketch.lib.base;

import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.widget.LinearLayout;

import androidx.annotation.DrawableRes;

import mod.hey.studios.util.Helper;
import sketchware.next.R;
import sketchware.next.databinding.WidgetLayoutBinding;

public class BaseWidget extends LinearLayout {
    @DrawableRes
    private int widgetImgResId;
    private int widgetType;
    private String widgetName;

    private final WidgetLayoutBinding binding;

    public BaseWidget(Context context) {
        super(context);
        LayoutInflater.from(context).inflate(R.layout.widget_layout, this, true);
        binding = WidgetLayoutBinding.bind(this);

        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER);

        initialize();
    }

    private void initialize() {
        setBackgroundResource(R.drawable.icon_bg);
        setDrawingCacheEnabled(true);
    }

    public int getWidgetImageResId() {
        return widgetImgResId;
    }

    public String getWidgetName() {
        return widgetName != null ? widgetName : Helper.getText(binding.tvWidget);
    }

    public void setWidgetName(String widgetName) {
        this.widgetName = widgetName;
        binding.tvWidget.setText(breakableName(widgetName));
    }

    /**
     * Palette names are single long words - BottomNavigationView, CollapsingToolbar - and left to
     * itself the text view breaks them wherever the line runs out, which reads as broken. A
     * zero-width space before each capital lets the line break between the words the name is made
     * of instead, so the whole name still fits and still reads.
     */
    private static CharSequence breakableName(String name) {
        if (name == null || name.isEmpty()) {
            return name;
        }
        StringBuilder out = new StringBuilder(name.length() + 8);
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (i > 0 && Character.isUpperCase(c) && Character.isLowerCase(name.charAt(i - 1))) {
                out.append('\u200B');
            }
            out.append(c);
        }
        return out.toString();
    }

    public int getWidgetType() {
        return widgetType;
    }

    public void setWidgetType(a widgetType) {
        this.widgetType = widgetType.ordinal();
    }

    public void setWidgetImage(@DrawableRes int image) {
        widgetImgResId = image;
        binding.imgWidget.setImageResource(image);
    }

    public void setWidgetNameTextSize(float sizeSp) {
        binding.tvWidget.setTextSize(sizeSp);
    }

    public enum a {
        a,
        b
    }
}
