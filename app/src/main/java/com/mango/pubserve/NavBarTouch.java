package com.mango.pubserve;

import android.view.Menu;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.view.animation.OvershootInterpolator;

import androidx.appcompat.widget.TooltipCompat;

import com.google.android.material.navigation.NavigationBarView;

import java.util.function.Consumer;

/**
 * 스크롤해 읽는 동안 하단바를 작게 줄인다. 누르는 동안 살짝 키우고, 누른 채 옆으로 밀면 알약이 손가락을 따라가다가 손을 뗀 탭으로 바꾼다.
 * 항목 뷰가 터치를 먼저 가져가므로 Activity.dispatchTouchEvent에서 먼저 받는다. (beardylog에서 옮겨 옴)
 */
class NavBarTouch {
    private static final float PRESS_SCALE = 1.04f;
    private static final float COMPACT_SCALE = 0.78f;
    private static final float COMPACT_ICON_SCALE = 1.3f; // 바와 함께 줄어든 아이콘을 알아볼 크기로 되키운다

    private final View pill;
    private final NavigationBarView nav;
    private final NavSelectionIndicator indicator;
    private final BarShrink shrink;
    private final int slop;
    private final int[] location = new int[2];
    private boolean tracking = false;
    private boolean scrubbing = false;
    private float downX, downY;
    private int startId, hoverId;

    NavBarTouch(View pill, NavigationBarView nav, NavSelectionIndicator indicator) {
        this.pill = pill;
        this.nav = nav;
        this.indicator = indicator;
        slop = ViewConfiguration.get(nav.getContext()).getScaledTouchSlop();
        shrink = new BarShrink(pill.getResources().getDisplayMetrics().density);
        // 아래쪽 가운데를 기준으로 줄어들어 화면 끝과의 간격이 그대로 남는다
        pill.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            v.setPivotX((r - l) / 2f);
            v.setPivotY(b - t);
        });
    }

    void onContentScrolled(View content, int dy) {
        boolean before = shrink.isCompact();
        shrink.scrolled(dy, !content.canScrollVertically(1) || !content.canScrollVertically(-1));
        if (shrink.isCompact() != before && !tracking) settle(240L, new DecelerateInterpolator());
    }

    // 탭이 바뀌어 새 내용을 보여 줄 때 원래 크기로 되돌린다
    void grow() {
        if (!shrink.isCompact()) return;
        shrink.grow();
        if (!tracking) settle(240L, new DecelerateInterpolator());
    }

    private void settle(long duration, Interpolator interpolator) {
        scaleTo(shrink.isCompact() ? COMPACT_SCALE : 1f, duration, interpolator);
    }

    private void scaleTo(float scale, long duration, Interpolator interpolator) {
        pill.animate().scaleX(scale).scaleY(scale).setDuration(duration).setInterpolator(interpolator).start();
        showLabels(!shrink.isCompact());
    }

    // 작을 때는 글자를 숨기고 아이콘을 칸 가운데로 옮긴다. 항목 설명은 그대로라 화면 낭독기는 계속 읽는다
    private void showLabels(boolean show) {
        Menu menu = nav.getMenu();
        for (int i = 0; i < menu.size(); i++) {
            View item = nav.findViewById(menu.getItem(i).getItemId());
            if (item == null) continue;
            View icon = item.findViewById(com.google.android.material.R.id.navigation_bar_item_icon_container);
            View labels = item.findViewById(com.google.android.material.R.id.navigation_bar_item_labels_group);
            float scale = show ? 1f : COMPACT_ICON_SCALE;
            float toCenter = show ? 0f : (item.getHeight() - icon.getHeight()) / 2f - icon.getTop();
            labels.animate().alpha(show ? 1f : 0f).setDuration(160L).start();
            icon.animate().translationY(toCenter).scaleX(scale).scaleY(scale)
                    .setDuration(240L).setInterpolator(new DecelerateInterpolator()).start();
        }
    }

    // true면 밀어서 고르기가 이벤트를 소비한 것. 시작하는 순간 cancelOthers로 항목의 눌림 상태를 취소한다
    boolean onTouch(MotionEvent event, Consumer<MotionEvent> cancelOthers) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                scrubbing = false;
                tracking = isInsidePill(event);
                downX = event.getRawX();
                downY = event.getRawY();
                if (tracking) {
                    clearTooltips();
                    shrink.grow();
                    scaleTo(PRESS_SCALE, 160L, new DecelerateInterpolator());
                }
                return false;
            case MotionEvent.ACTION_MOVE:
                if (!tracking) return false;
                if (!scrubbing) {
                    float along = Math.abs(event.getRawX() - downX);
                    if (along < slop || along <= Math.abs(event.getRawY() - downY)) return false;
                    scrubbing = true;
                    startId = hoverId = nav.getSelectedItemId();
                    MotionEvent cancel = MotionEvent.obtain(event);
                    cancel.setAction(MotionEvent.ACTION_CANCEL);
                    cancelOthers.accept(cancel);
                    cancel.recycle();
                }
                int id = nearestItem(event.getRawX());
                if (id != hoverId) {
                    hoverId = id;
                    showChecked(id);
                }
                nav.getLocationOnScreen(location);
                indicator.dragTo((event.getRawX() - location[0]) / pill.getScaleX());
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (tracking) settle(360L, new OvershootInterpolator(2.5f));
                tracking = false;
                if (!scrubbing) return false;
                scrubbing = false;
                // 보이기만 바꾼 선택을 되돌려야 setSelectedItemId가 새 선택으로 처리된다
                showChecked(startId);
                indicator.dragTo(null);
                if (event.getActionMasked() == MotionEvent.ACTION_UP && hoverId != startId) {
                    nav.setSelectedItemId(hoverId);
                }
                return true;
            default:
                return scrubbing;
        }
    }

    private boolean isInsidePill(MotionEvent event) {
        pill.getLocationOnScreen(location);
        float x = event.getRawX() - location[0];
        float y = event.getRawY() - location[1];
        return pill.isShown() && x >= 0 && x <= pill.getWidth() * pill.getScaleX()
                && y >= 0 && y <= pill.getHeight() * pill.getScaleY();
    }

    // 길게 눌렀다 떼도 탭이 선택되도록 항목 이름 말풍선을 끈다. 선택이 바뀔 때마다 다시 켜져서 누를 때마다 지운다
    private void clearTooltips() {
        Menu menu = nav.getMenu();
        for (int i = 0; i < menu.size(); i++) {
            View item = nav.findViewById(menu.getItem(i).getItemId());
            if (item != null) TooltipCompat.setTooltipText(item, null);
        }
    }

    // 선택 리스너를 부르지 않고 아이콘·글자 색만 옮긴다
    private void showChecked(int id) {
        nav.getMenu().findItem(id).setChecked(true);
    }

    private int nearestItem(float rawX) {
        Menu menu = nav.getMenu();
        int nearest = startId;
        float nearestDistance = Float.MAX_VALUE;
        for (int i = 0; i < menu.size(); i++) {
            int id = menu.getItem(i).getItemId();
            View item = nav.findViewById(id);
            if (item == null) continue;
            item.getLocationOnScreen(location);
            float distance = Math.abs(rawX - (location[0] + item.getWidth() * pill.getScaleX() / 2));
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = id;
            }
        }
        return nearest;
    }
}
