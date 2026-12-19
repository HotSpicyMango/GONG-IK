package com.mango.pubserve;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import com.google.android.material.tabs.TabLayout;

/** 상단 탭을 누른 채 옆으로 밀면 알약이 손가락을 따라가고, 손을 뗀 탭이 선택된다. 모든 탭 너비가 같아야 한다. */
class TabScrubber implements View.OnTouchListener {
    private static final long SETTLE_DURATION_MS = 160L;

    private final TabLayout tabs;
    private final int slop;
    private final int[] location = new int[2];
    private ValueAnimator settle;
    private boolean scrubbing;
    private float downX, downY, position;

    private TabScrubber(TabLayout tabs) {
        this.tabs = tabs;
        slop = ViewConfiguration.get(tabs.getContext()).getScaledTouchSlop();
    }

    // 탭이 모두 추가된 뒤에 부른다. 밀지 않은 터치는 그대로 탭에 넘어간다
    static void attach(TabLayout tabs) {
        TabScrubber scrubber = new TabScrubber(tabs);
        // 강조 글자가 바뀌어 다시 배치되면 TabLayout이 알약을 가까운 탭에 붙이므로 손가락 위치로 되돌린다
        tabs.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (scrubber.scrubbing || (scrubber.settle != null && scrubber.settle.isRunning())) {
                scrubber.moveTo(scrubber.position);
            }
        });
        for (int i = 0; i < tabs.getTabCount(); i++) {
            tabs.getTabAt(i).view.setOnTouchListener(scrubber);
        }
    }

    @SuppressLint("ClickableViewAccessibility") // 누르기는 탭이 그대로 처리한다
    @Override
    public boolean onTouch(View tab, MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                scrubbing = false;
                downX = event.getRawX();
                downY = event.getRawY();
                return false;
            case MotionEvent.ACTION_MOVE:
                if (!scrubbing) {
                    float along = Math.abs(event.getRawX() - downX);
                    if (along < slop || along <= Math.abs(event.getRawY() - downY)) return false;
                    scrubbing = true;
                    if (settle != null) settle.cancel();
                    tabs.requestDisallowInterceptTouchEvent(true);
                    MotionEvent cancel = MotionEvent.obtain(event);
                    cancel.setAction(MotionEvent.ACTION_CANCEL);
                    tab.onTouchEvent(cancel);
                    cancel.recycle();
                }
                tabs.getLocationOnScreen(location);
                moveTo(positionAt(event.getRawX() - location[0], tabs.getWidth(), tabs.getTabCount()));
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (!scrubbing) return false;
                scrubbing = false;
                int target = tabs.getSelectedTabPosition();
                if (event.getActionMasked() == MotionEvent.ACTION_UP && Math.round(position) != target) {
                    target = Math.round(position);
                    tabs.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                    tabs.selectTab(tabs.getTabAt(target));
                }
                settle = ValueAnimator.ofFloat(position, target).setDuration(SETTLE_DURATION_MS);
                settle.addUpdateListener(a -> moveTo((float) a.getAnimatedValue()));
                settle.start();
                return true;
            default:
                return scrubbing;
        }
    }

    private void moveTo(float newPosition) {
        position = newPosition;
        tabs.setScrollPosition((int) position, position % 1, true);
    }

    // 알약 중심이 x에 오는 탭 위치. 1.5는 두 번째와 세 번째 탭의 중간
    static float positionAt(float x, int width, int count) {
        return Math.max(0f, Math.min(x * count / width - 0.5f, count - 1));
    }
}
