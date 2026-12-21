package com.mango.pubserve;

import android.annotation.SuppressLint;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/** ViewPager2는 옆으로 조금만 움직여도 탭을 넘기므로, 거의 옆으로 길게 민 터치만 넘기고 나머지는 문서 스크롤로 남긴다. */
class SwipeDirectionLock implements View.OnTouchListener {
    private static final float SIDEWAYS_RATIO = 1.5f;
    // 이만큼 밀어야 탭이 움직이기 시작한다. 키울수록 둔해진다
    private static final float MIN_SWIPE_DP = 80f;

    private float downX, downY;
    private boolean decided;

    @SuppressLint("ClickableViewAccessibility") // 터치는 소비하지 않고 문서가 그대로 처리한다
    @Override
    public boolean onTouch(View content, MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getRawX();
                downY = event.getRawY();
                decided = false;
                content.getParent().requestDisallowInterceptTouchEvent(true);
                break;
            case MotionEvent.ACTION_MOVE:
                if (decided) break;
                float dx = event.getRawX() - downX;
                float dy = event.getRawY() - downY;
                if (Math.hypot(dx, dy) < ViewConfiguration.get(content.getContext()).getScaledTouchSlop()) break;
                if (!isSideways(dx, dy)) {
                    decided = true;
                } else if (Math.abs(dx) >= MIN_SWIPE_DP * content.getResources().getDisplayMetrics().density) {
                    decided = true;
                    content.getParent().requestDisallowInterceptTouchEvent(false);
                }
                break;
        }
        return false;
    }

    static boolean isSideways(float dx, float dy) {
        return Math.abs(dx) > Math.abs(dy) * SIDEWAYS_RATIO;
    }
}
