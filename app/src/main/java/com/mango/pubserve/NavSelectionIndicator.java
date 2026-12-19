package com.mango.pubserve;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.Menu;
import android.view.View;
import android.view.animation.PathInterpolator;

import com.google.android.material.navigation.NavigationBarView;

/** 하단바 배경에 알약 하나를 그려 선택이 바뀔 때 미끄러지듯 옮긴다. (beardylog에서 옮겨 옴) */
class NavSelectionIndicator extends Drawable {
    private static final long SLIDE_DURATION_MS = 260L;

    private final NavigationBarView nav;
    private final float radius;
    private final float verticalInset; // 항목은 누르기 쉽게 바 높이를 다 쓰고, 알약만 안쪽에 그린다
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF current = new RectF();
    private final RectF from = new RectF();
    private final RectF to = new RectF();
    private int targetId = View.NO_ID;
    private ValueAnimator animator;
    // 밀어서 고르는 중 손가락 위치(바 안 x좌표). null이면 선택된 항목을 따라간다
    private Float dragX;
    private boolean settleFromDrag = false;

    NavSelectionIndicator(NavigationBarView nav, int color, float radius, float verticalInset) {
        this.nav = nav;
        this.radius = radius;
        this.verticalInset = verticalInset;
        paint.setColor(color);
    }

    void attach() {
        nav.setItemBackground(null);
        nav.setBackground(this);
        nav.getViewTreeObserver().addOnPreDrawListener(() -> {
            sync();
            return true;
        });
    }

    // 손가락 위치에 알약 중심을 둔다. null이면 끌기를 끝내고 선택된 항목으로 돌아간다
    void dragTo(Float x) {
        if (x == null) {
            settleFromDrag = dragX != null;
        } else if (animator != null) {
            animator.cancel();
        }
        dragX = x;
        nav.invalidate();
    }

    private void sync() {
        if (dragX != null) {
            followFinger(dragX);
            return;
        }
        int id = checkedId();
        if (!itemRect(id, to)) return;
        boolean fromDrag = settleFromDrag;
        settleFromDrag = false;
        if (id != targetId || (fromDrag && !current.equals(to))) {
            boolean first = targetId == View.NO_ID || current.isEmpty();
            targetId = id;
            if (animator != null) animator.cancel();
            if (first) {
                current.set(to);
                invalidateSelf();
                return;
            }
            from.set(current);
            animator = ValueAnimator.ofFloat(0f, 1f).setDuration(SLIDE_DURATION_MS);
            animator.setInterpolator(new PathInterpolator(0.2f, 0f, 0f, 1f));
            animator.addUpdateListener(a -> {
                float f = (float) a.getAnimatedValue();
                current.set(from.left + (to.left - from.left) * f, from.top + (to.top - from.top) * f,
                        from.right + (to.right - from.right) * f, from.bottom + (to.bottom - from.bottom) * f);
                invalidateSelf();
            });
            animator.start();
        } else if ((animator == null || !animator.isRunning()) && !current.equals(to)) {
            current.set(to); // 회전 등으로 항목 위치만 바뀐 경우
            invalidateSelf();
        }
    }

    private void followFinger(float x) {
        Menu menu = nav.getMenu();
        RectF first = new RectF();
        RectF last = new RectF();
        if (!itemRect(menu.getItem(0).getItemId(), first)
                || !itemRect(menu.getItem(menu.size() - 1).getItemId(), last)) return;
        float half = first.width() / 2;
        float center = Math.max(first.centerX(), Math.min(x, last.centerX()));
        if (current.centerX() == center) return;
        current.set(center - half, first.top, center + half, first.bottom);
        invalidateSelf();
    }

    private int checkedId() {
        Menu menu = nav.getMenu();
        for (int i = 0; i < menu.size(); i++) {
            if (menu.getItem(i).isChecked()) return menu.getItem(i).getItemId();
        }
        return View.NO_ID;
    }

    private boolean itemRect(int id, RectF out) {
        View item = id == View.NO_ID ? null : nav.findViewById(id);
        if (item == null || item.getWidth() == 0 || item.getHeight() == 0) return false;
        Rect bounds = new Rect(0, 0, item.getWidth(), item.getHeight());
        nav.offsetDescendantRectToMyCoords(item, bounds);
        out.set(bounds);
        out.inset(0, verticalInset);
        return true;
    }

    @Override
    public void draw(Canvas canvas) {
        if (!current.isEmpty()) canvas.drawRoundRect(current, radius, radius, paint);
    }

    @Override
    public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        paint.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
