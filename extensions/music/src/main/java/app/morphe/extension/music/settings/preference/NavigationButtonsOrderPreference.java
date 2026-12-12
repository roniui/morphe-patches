/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.extension.music.settings.preference;

import static app.morphe.extension.shared.StringRef.str;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.preference.Preference;
import android.util.AttributeSet;
import android.util.Pair;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import app.morphe.extension.music.patches.NavigationBarPatch;
import app.morphe.extension.music.patches.NavigationBarPatch.NavButtonInfo;
import app.morphe.extension.music.settings.Settings;
import app.morphe.extension.shared.ui.CustomDialog;

@SuppressWarnings({"deprecation", "unused"})
public class NavigationButtonsOrderPreference extends Preference {

    public NavigationButtonsOrderPreference(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        updateSummary();
    }

    public NavigationButtonsOrderPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        updateSummary();
    }

    public NavigationButtonsOrderPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        updateSummary();
    }

    public NavigationButtonsOrderPreference(Context context) {
        super(context);
        updateSummary();
    }

    private void updateSummary() {
        if (Settings.NAVIGATION_BUTTONS_ORDER.isSetToDefault()) {
            setSummary(str("morphe_music_navigation_buttons_order_summary"));
            return;
        }
        List<NavButtonInfo> items = NavigationBarPatch.getOrderedNavigationButtons();
        List<String> labels = new ArrayList<>(items.size());
        for (NavButtonInfo item : items) {
            labels.add(item.label());
        }
        setSummary(String.join(" → ", labels));
    }

    @Override
    protected void onClick() {
        Context context = getContext();
        List<NavButtonInfo> buttons = NavigationBarPatch.getOrderedNavigationButtons();

        int textColor = resolveTextColor(context);
        int rowBgColor = (textColor & 0x00FFFFFF) | 0x12000000;
        int activeBgColor = (textColor & 0x00FFFFFF) | 0x28000000;
        int cornerRadius = dpToPx(context, 12);
        int rowMargin = dpToPx(context, 4);
        int rowPaddingH = dpToPx(context, 14);
        int rowPaddingV = dpToPx(context, 12);

        ScrollView scrollView = new ScrollView(context);
        LinearLayout listLayout = new LinearLayout(context);
        listLayout.setOrientation(LinearLayout.VERTICAL);
        listLayout.setPadding(dpToPx(context, 8), dpToPx(context, 4), dpToPx(context, 8), dpToPx(context, 4));
        scrollView.addView(listLayout);

        for (NavButtonInfo info : buttons) {
            LinearLayout row = createRow(
                    context,
                    info,
                    listLayout,
                    scrollView,
                    textColor,
                    rowBgColor,
                    activeBgColor,
                    cornerRadius,
                    rowMargin,
                    rowPaddingH,
                    rowPaddingV
            );
            listLayout.addView(row);
        }

        CharSequence title = getTitle();
        Pair<Dialog, LinearLayout> dialogPair = CustomDialog.create(
                context,
                title != null ? title.toString() : str("morphe_music_navigation_buttons_order_title"),
                null,
                null,
                str("morphe_music_navigation_buttons_order_save"),
                () -> {
                    List<String> orderedIds = new ArrayList<>(listLayout.getChildCount());
                    for (int i = 0; i < listLayout.getChildCount(); i++) {
                        Object tag = listLayout.getChildAt(i).getTag();
                        if (tag instanceof NavButtonInfo info) {
                            orderedIds.add(info.id());
                        }
                    }
                    Settings.NAVIGATION_BUTTONS_ORDER.save(String.join(",", orderedIds));
                    updateSummary();
                },
                () -> {},
                str("morphe_music_navigation_buttons_order_reset"),
                () -> {
                    Settings.NAVIGATION_BUTTONS_ORDER.resetToDefault();
                    updateSummary();
                },
                true
        );

        dialogPair.second.addView(scrollView);
        dialogPair.first.show();
    }

    @SuppressLint("ClickableViewAccessibility")
    private static LinearLayout createRow(
            Context context,
            NavButtonInfo info,
            LinearLayout parent,
            ScrollView scrollView,
            int textColor,
            int normalBgColor,
            int activeBgColor,
            int cornerRadius,
            int margin,
            int padH,
            int padV
    ) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setTag(info);
        row.setPadding(padH, padV, padH, padV);

        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        rowParams.setMargins(0, margin, 0, margin);
        row.setLayoutParams(rowParams);

        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(cornerRadius);
        background.setColor(normalBgColor);
        row.setBackground(background);

        TextView labelView = new TextView(context);
        labelView.setText(info.label());
        labelView.setTextColor(textColor);
        labelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
        );
        labelView.setLayoutParams(labelParams);
        row.addView(labelView);

        DragHandleView handle = new DragHandleView(context, textColor);
        int handleSize = dpToPx(context, 24);
        LinearLayout.LayoutParams handleParams = new LinearLayout.LayoutParams(handleSize, handleSize);
        handle.setLayoutParams(handleParams);
        row.addView(handle);

        final float[] dragOffsetY = new float[1];
        row.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> {
                    scrollView.requestDisallowInterceptTouchEvent(true);
                    dragOffsetY[0] = event.getRawY() - v.getTop();
                    v.setZ(dpToPx(context, 4));
                    background.setColor(activeBgColor);
                    return true;
                }
                case MotionEvent.ACTION_MOVE -> {
                    float newTop = event.getRawY() - dragOffsetY[0];
                    v.setTranslationY(newTop - v.getTop());

                    float rowCenterY = newTop + v.getHeight() / 2f;
                    int currentIndex = parent.indexOfChild(v);
                    for (int i = 0; i < parent.getChildCount(); i++) {
                        if (i == currentIndex) continue;
                        View other = parent.getChildAt(i);
                        float otherCenterY = other.getTop() + other.getHeight() / 2f;
                        if ((i < currentIndex && rowCenterY < otherCenterY)
                                || (i > currentIndex && rowCenterY > otherCenterY)) {
                            parent.removeViewAt(currentIndex);
                            parent.addView(v, i);
                            parent.requestLayout();
                            break;
                        }
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    scrollView.requestDisallowInterceptTouchEvent(false);
                    v.setTranslationY(0f);
                    v.setZ(0f);
                    background.setColor(normalBgColor);
                    return true;
                }
                default -> {
                    return false;
                }
            }
        });

        return row;
    }

    private static int resolveTextColor(Context context) {
        TypedValue tv = new TypedValue();
        if (context.getTheme().resolveAttribute(android.R.attr.textColorPrimary, tv, true)) {
            if (tv.resourceId != 0) {
                return context.getColor(tv.resourceId);
            }
            return tv.data;
        }
        return 0xFFFFFFFF;
    }

    private static int dpToPx(Context context, float dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, context.getResources().getDisplayMetrics()
        ));
    }

    private static final class DragHandleView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        DragHandleView(Context context, int color) {
            super(context);
            paint.setColor((color & 0x00FFFFFF) | 0x88000000);
            paint.setStrokeWidth(dpToPx(context, 1.8f));
            paint.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            float left = w * 0.2f;
            float right = w * 0.8f;
            float[] ys = {h * 0.33f, h * 0.5f, h * 0.67f};
            for (float y : ys) {
                canvas.drawLine(left, y, right, y, paint);
            }
        }
    }
}
